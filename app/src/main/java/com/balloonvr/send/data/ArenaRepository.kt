package com.balloonvr.send.data

import com.balloonvr.send.data.model.ArenaInfo
import com.balloonvr.send.data.model.DeviceInfo
import com.balloonvr.send.data.model.DestinationInfo
import com.balloonvr.send.data.model.HeightMode
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface ArenaRepository {
    fun observeArenas(): Flow<List<ArenaInfo>>
    fun observeArena(arenaId: String): Flow<ArenaInfo?>
    fun observeAllDevices(): Flow<List<DeviceInfo>>
    fun observeDevicesForArena(arenaId: String = "", deviceCodes: List<String>): Flow<List<DeviceInfo>>
    suspend fun createArena(
        name: String,
        googleMapsUrl: String,
        maxDevices: Int,
        initialCodes: List<String>,
        operatorUsername: String = "",
        operatorPassword: String = ""
    ): Result<ArenaInfo>
    suspend fun updateArenaOperator(
        arenaId: String,
        operatorUsername: String,
        operatorPassword: String
    ): Result<Unit>
    suspend fun deleteArena(arenaId: String): Result<Unit>
    suspend fun linkDeviceToArena(code: String, arenaId: String, arenaName: String, displayName: String = ""): Result<Unit>
    suspend fun unlinkDeviceFromArena(code: String, arenaId: String): Result<Unit>
    suspend fun deleteDevice(code: String, arenaId: String? = null): Result<Unit>
    suspend fun updateDeviceHeight(code: String, heightMode: String, heightFineCm: Int): Result<Unit>
    suspend fun updateArenaDevicesHeight(deviceCodes: List<String>, heightMode: String, heightFineCm: Int): Result<Int>
    suspend fun playDevice(deviceCode: String, videoId: String? = null): Result<Unit>
    suspend fun stopDevice(deviceCode: String): Result<Unit>
    suspend fun chooseDestination(deviceCode: String, destination: String): Result<Unit>
    suspend fun playCollective(arenaId: String, deviceCodes: List<String>, videoId: String? = null): Result<Int>
    suspend fun stopCollective(arenaId: String, deviceCodes: List<String>): Result<Int>
    suspend fun chooseCollective(arenaId: String, deviceCodes: List<String>, destination: String): Result<Int>
    fun getAvailableDestinations(): List<DestinationInfo>
}

class HybridArenaRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(),
    private val remoteCommandRepository: RemoteCommandRepository = FirestoreRemoteCommandRepository(firestore)
) : ArenaRepository {

    override fun observeArenas(): Flow<List<ArenaInfo>> = callbackFlow {
        val arenasRef = firestore.collection("arenas")
        val registration = arenasRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            if (snapshot == null || snapshot.isEmpty) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            val arenas = snapshot.documents.mapNotNull { doc ->
                val name = doc.getString("name") ?: return@mapNotNull null
                val googleMapsUrl = doc.getString("googleMapsUrl") ?: ""
                val maxDevices = (doc.getLong("maxDevices") ?: 10L).toInt()
                @Suppress("UNCHECKED_CAST")
                val codes = (doc.get("deviceCodes") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                val operatorUsername = doc.getString("operatorUsername") ?: ""
                val operatorPassword = doc.getString("operatorPassword") ?: ""
                val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
                val fixedVideoId = doc.getString("fixedVideoId") ?: ""
                val fixedBalloonIndex = (doc.getLong("fixedBalloonIndex") ?: 0L).toInt()

                ArenaInfo(
                    id = doc.id,
                    name = name,
                    googleMapsUrl = googleMapsUrl,
                    maxDevices = maxDevices,
                    deviceCodes = codes,
                    operatorUsername = operatorUsername,
                    operatorPassword = operatorPassword,
                    createdAt = createdAt,
                    fixedVideoId = fixedVideoId,
                    fixedBalloonIndex = fixedBalloonIndex
                )
            }
            trySend(arenas)
        }
        awaitClose { registration.remove() }
    }

    override fun observeArena(arenaId: String): Flow<ArenaInfo?> = callbackFlow {
        if (arenaId.isBlank()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }

        val docRef = firestore.collection("arenas").document(arenaId)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null || !snapshot.exists()) {
                trySend(null)
                return@addSnapshotListener
            }

            val name = snapshot.getString("name") ?: "Arena"
            val googleMapsUrl = snapshot.getString("googleMapsUrl") ?: ""
            val maxDevices = (snapshot.getLong("maxDevices") ?: 10L).toInt()
            @Suppress("UNCHECKED_CAST")
            val codes = (snapshot.get("deviceCodes") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val operatorUsername = snapshot.getString("operatorUsername") ?: ""
            val operatorPassword = snapshot.getString("operatorPassword") ?: ""
            val createdAt = snapshot.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
            val fixedVideoId = snapshot.getString("fixedVideoId") ?: ""
            val fixedBalloonIndex = (snapshot.getLong("fixedBalloonIndex") ?: 0L).toInt()

            trySend(
                ArenaInfo(
                    id = snapshot.id,
                    name = name,
                    googleMapsUrl = googleMapsUrl,
                    maxDevices = maxDevices,
                    deviceCodes = codes,
                    operatorUsername = operatorUsername,
                    operatorPassword = operatorPassword,
                    createdAt = createdAt,
                    fixedVideoId = fixedVideoId,
                    fixedBalloonIndex = fixedBalloonIndex
                )
            )
        }
        awaitClose { registration.remove() }
    }

    override fun observeAllDevices(): Flow<List<DeviceInfo>> = callbackFlow {
        val firestoreRef = firestore.collection("devices")
        val rtdbRef = rtdb.getReference("devices")

        val firestoreDevicesMap = mutableMapOf<String, DeviceInfo>()
        val rtdbDevicesMap = mutableMapOf<String, DeviceInfo>()

        fun emitCombined() {
            val allCodes = (firestoreDevicesMap.keys + rtdbDevicesMap.keys).toSet()
            val combined = allCodes.mapNotNull { code ->
                val f = firestoreDevicesMap[code]
                val r = rtdbDevicesMap[code]
                when {
                    f != null && r != null -> f.copy(
                        lastSeen = maxOf(f.lastSeen, r.lastSeen),
                        status = if (f.status != "menu") f.status else (if (r.status.isNotBlank()) r.status else f.status),
                        destinationOptions = if (f.destinationOptions.isNotEmpty()) f.destinationOptions else r.destinationOptions,
                        currentDestination = if (f.currentDestination.isNotBlank()) f.currentDestination else r.currentDestination,
                        elapsedSeconds = if (f.elapsedSeconds > 0) f.elapsedSeconds else r.elapsedSeconds,
                        totalSeconds = if (f.totalSeconds > 0) f.totalSeconds else r.totalSeconds,
                        interactionAt = if (f.interactionAt > 0) f.interactionAt else r.interactionAt,
                        interactionLeadSeconds = if (f.interactionLeadSeconds > 0) f.interactionLeadSeconds else r.interactionLeadSeconds,
                        batteryLevel = if (f.batteryLevel > 0) f.batteryLevel else r.batteryLevel
                    )
                    f != null -> f
                    r != null -> r
                    else -> null
                }
            }
            trySend(combined)
        }

        val firestoreReg = firestoreRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            firestoreDevicesMap.clear()
            for (doc in snapshot.documents) {
                val rawCode = doc.getString("code") ?: doc.id
                val code = rawCode.trim().uppercase()
                val deviceModel = doc.getString("deviceModel") ?: "Meta Quest"
                val appVersion = doc.getString("appVersion") ?: "1.0"
                val arenaId = doc.getString("arenaId")
                val arenaName = doc.getString("arenaName")
                val heightMode = doc.getString("heightMode") ?: HeightMode.ADULTO.id
                val heightFineCm = (doc.getLong("heightFineCm") ?: 0L).toInt().coerceIn(-30, 30)

                val rawStatus = doc.getString("status")?.trim()?.lowercase() ?: "menu"
                val status = normalizeStatus(rawStatus)

                @Suppress("UNCHECKED_CAST")
                val destinationOptions = (doc.get("destinationOptions") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                val currentDest = doc.getString("currentDestination") ?: ""
                val elapsed = (doc.getLong("elapsedSeconds") ?: 0L).toInt()
                val total = (doc.getLong("totalSeconds") ?: 360L).toInt()
                val interactionAt = (doc.getLong("interactionAt") ?: 0L).toInt()
                val leadSec = (doc.getLong("interactionLeadSeconds") ?: 0L).toInt()
                val battery = (doc.getLong("batteryLevel") ?: 100L).toInt()

                val lastSeenVal = doc.get("lastSeen")
                val lastSeenMillis = when (lastSeenVal) {
                    is com.google.firebase.Timestamp -> lastSeenVal.toDate().time
                    is Number -> lastSeenVal.toLong()
                    else -> 0L
                }

                val customName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Quest $code"
                val currentVideoId = doc.getString("currentVideoId") ?: ""
                val availableVideosJson = doc.getString("availableVideosJson") ?: "[]"
                @Suppress("UNCHECKED_CAST")
                val availableVideos = (doc.get("availableVideos") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                firestoreDevicesMap[code] = DeviceInfo(
                    code = code,
                    displayName = customName,
                    deviceModel = deviceModel,
                    appVersion = appVersion,
                    lastSeen = lastSeenMillis,
                    arenaId = arenaId,
                    arenaName = arenaName,
                    heightMode = heightMode,
                    heightFineCm = heightFineCm,
                    status = status,
                    destinationOptions = destinationOptions,
                    currentDestination = currentDest,
                    elapsedSeconds = elapsed,
                    totalSeconds = total,
                    interactionAt = interactionAt,
                    interactionLeadSeconds = leadSec,
                    batteryLevel = battery,
                    currentVideoId = currentVideoId,
                    availableVideosJson = availableVideosJson,
                    availableVideos = availableVideos
                )
            }
            emitCombined()
        }

        val rtdbListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                rtdbDevicesMap.clear()
                for (child in snapshot.children) {
                    val rawCode = child.child("code").getValue(String::class.java) ?: child.key ?: continue
                    val code = rawCode.trim().uppercase()
                    val displayName = child.child("displayName").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: "Quest $code"
                    val deviceModel = child.child("deviceModel").getValue(String::class.java) ?: "Meta Quest"
                    val appVersion = child.child("appVersion").getValue(String::class.java) ?: "1.0"
                    val arenaId = child.child("arenaId").getValue(String::class.java)
                    val arenaName = child.child("arenaName").getValue(String::class.java)
                    val heightMode = child.child("heightMode").getValue(String::class.java) ?: HeightMode.ADULTO.id
                    val heightFineCm = (child.child("heightFineCm").getValue(Long::class.java) ?: 0L).toInt().coerceIn(-30, 30)

                    val rawStatus = child.child("status").getValue(String::class.java)?.trim()?.lowercase() ?: "menu"
                    val status = normalizeStatus(rawStatus)

                    val currentDest = child.child("currentDestination").getValue(String::class.java) ?: ""
                    val elapsed = (child.child("elapsedSeconds").getValue(Long::class.java) ?: 0L).toInt()
                    val total = (child.child("totalSeconds").getValue(Long::class.java) ?: 360L).toInt()
                    val interactionAt = (child.child("interactionAt").getValue(Long::class.java) ?: 0L).toInt()
                    val leadSec = (child.child("interactionLeadSeconds").getValue(Long::class.java) ?: 0L).toInt()
                    val battery = (child.child("batteryLevel").getValue(Long::class.java) ?: 100L).toInt()
                    val lastSeenRaw = child.child("lastSeen").value
                    val lastSeen = when (lastSeenRaw) {
                        is Number -> lastSeenRaw.toLong()
                        else -> 0L
                    }

                    val currentVideoId = child.child("currentVideoId").getValue(String::class.java) ?: ""
                    val availableVideosJson = child.child("availableVideosJson").getValue(String::class.java) ?: "[]"
                    val availableVideos = (child.child("availableVideos").value as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                    rtdbDevicesMap[code] = DeviceInfo(
                        code = code,
                        displayName = displayName,
                        deviceModel = deviceModel,
                        appVersion = appVersion,
                        lastSeen = lastSeen,
                        arenaId = arenaId,
                        arenaName = arenaName,
                        heightMode = heightMode,
                        heightFineCm = heightFineCm,
                        status = status,
                        destinationOptions = emptyList(),
                        currentDestination = currentDest,
                        elapsedSeconds = elapsed,
                        totalSeconds = total,
                        interactionAt = interactionAt,
                        interactionLeadSeconds = leadSec,
                        batteryLevel = battery,
                        currentVideoId = currentVideoId,
                        availableVideosJson = availableVideosJson,
                        availableVideos = availableVideos
                    )
                }
                emitCombined()
            }

            override fun onCancelled(error: DatabaseError) { }
        }
        rtdbRef.addValueEventListener(rtdbListener)

        awaitClose {
            firestoreReg.remove()
            rtdbRef.removeEventListener(rtdbListener)
        }
    }

    override fun observeDevicesForArena(arenaId: String, deviceCodes: List<String>): Flow<List<DeviceInfo>> = callbackFlow {
        val targetCodesSet = deviceCodes.map { it.trim().uppercase() }.filter { it.isNotBlank() }.toSet()
        val targetArenaId = arenaId.trim()

        val firestoreRef = firestore.collection("devices")
        val rtdbRef = rtdb.getReference("devices")

        val firestoreMap = mutableMapOf<String, DeviceInfo>()
        val rtdbMap = mutableMapOf<String, DeviceInfo>()

        fun emitArenaDevices() {
            val allCodes = (firestoreMap.keys + rtdbMap.keys + targetCodesSet).toSet()
            val result = allCodes.mapNotNull { codeUpper ->
                val f = firestoreMap[codeUpper]
                val r = rtdbMap[codeUpper]
                val devArenaId = f?.arenaId ?: r?.arenaId ?: ""
                val isTarget = targetCodesSet.contains(codeUpper) || (targetArenaId.isNotBlank() && devArenaId == targetArenaId)
                if (!isTarget) return@mapNotNull null

                when {
                    f != null && r != null -> f.copy(
                        lastSeen = maxOf(f.lastSeen, r.lastSeen),
                        status = if (f.status != "menu") f.status else (if (r.status.isNotBlank()) r.status else f.status),
                        destinationOptions = if (f.destinationOptions.isNotEmpty()) f.destinationOptions else r.destinationOptions,
                        currentDestination = if (f.currentDestination.isNotBlank()) f.currentDestination else r.currentDestination,
                        elapsedSeconds = if (f.elapsedSeconds > 0) f.elapsedSeconds else r.elapsedSeconds,
                        totalSeconds = if (f.totalSeconds > 0) f.totalSeconds else r.totalSeconds,
                        batteryLevel = if (f.batteryLevel > 0) f.batteryLevel else r.batteryLevel
                    )
                    f != null -> f
                    r != null -> r
                    else -> null
                }
            }
            trySend(result)
        }

        val firestoreReg = firestoreRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            firestoreMap.clear()
            for (doc in snapshot.documents) {
                val rawCode = doc.getString("code") ?: doc.id
                val code = rawCode.trim().uppercase()
                val devArenaId = doc.getString("arenaId") ?: ""
                val isBelonging = targetCodesSet.contains(code) || (targetArenaId.isNotBlank() && devArenaId == targetArenaId)
                if (!isBelonging && targetCodesSet.isNotEmpty()) continue

                val deviceModel = doc.getString("deviceModel") ?: "Meta Quest"
                val appVersion = doc.getString("appVersion") ?: "1.0"
                val arenaName = doc.getString("arenaName")
                val heightMode = doc.getString("heightMode") ?: HeightMode.ADULTO.id
                val heightFineCm = (doc.getLong("heightFineCm") ?: 0L).toInt().coerceIn(-30, 30)

                val rawStatus = doc.getString("status")?.trim()?.lowercase() ?: "menu"
                val status = normalizeStatus(rawStatus)

                @Suppress("UNCHECKED_CAST")
                val destinationOptions = (doc.get("destinationOptions") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                val currentDest = doc.getString("currentDestination") ?: ""
                val elapsed = (doc.getLong("elapsedSeconds") ?: 0L).toInt()
                val total = (doc.getLong("totalSeconds") ?: 360L).toInt()
                val battery = (doc.getLong("batteryLevel") ?: 100L).toInt()

                val lastSeenVal = doc.get("lastSeen")
                val lastSeenMillis = when (lastSeenVal) {
                    is com.google.firebase.Timestamp -> lastSeenVal.toDate().time
                    is Number -> lastSeenVal.toLong()
                    else -> 0L
                }

                val customName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Quest $code"
                val interactionAt = (doc.getLong("interactionAt") ?: 0L).toInt()
                val leadSec = (doc.getLong("interactionLeadSeconds") ?: 0L).toInt()
                val currentVideoId = doc.getString("currentVideoId") ?: ""
                val availableVideosJson = doc.getString("availableVideosJson") ?: "[]"
                @Suppress("UNCHECKED_CAST")
                val availableVideos = (doc.get("availableVideos") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                firestoreMap[code] = DeviceInfo(
                    code = code,
                    displayName = customName,
                    deviceModel = deviceModel,
                    appVersion = appVersion,
                    lastSeen = lastSeenMillis,
                    arenaId = devArenaId.ifBlank { null },
                    arenaName = arenaName,
                    heightMode = heightMode,
                    heightFineCm = heightFineCm,
                    status = status,
                    destinationOptions = destinationOptions,
                    currentDestination = currentDest,
                    elapsedSeconds = elapsed,
                    totalSeconds = total,
                    interactionAt = interactionAt,
                    interactionLeadSeconds = leadSec,
                    batteryLevel = battery,
                    currentVideoId = currentVideoId,
                    availableVideosJson = availableVideosJson,
                    availableVideos = availableVideos
                )
            }
            emitArenaDevices()
        }

        val rtdbListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                rtdbMap.clear()
                for (child in snapshot.children) {
                    val rawCode = child.child("code").getValue(String::class.java) ?: child.key ?: continue
                    val code = rawCode.trim().uppercase()
                    val devArenaId = child.child("arenaId").getValue(String::class.java) ?: ""
                    val isBelonging = targetCodesSet.contains(code) || (targetArenaId.isNotBlank() && devArenaId == targetArenaId)
                    if (!isBelonging && targetCodesSet.isNotEmpty()) continue

                    val displayName = child.child("displayName").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: "Quest $code"
                    val deviceModel = child.child("deviceModel").getValue(String::class.java) ?: "Meta Quest"
                    val appVersion = child.child("appVersion").getValue(String::class.java) ?: "1.0"
                    val arenaName = child.child("arenaName").getValue(String::class.java)
                    val heightMode = child.child("heightMode").getValue(String::class.java) ?: HeightMode.ADULTO.id
                    val heightFineCm = (child.child("heightFineCm").getValue(Long::class.java) ?: 0L).toInt().coerceIn(-30, 30)

                    val rawStatus = child.child("status").getValue(String::class.java)?.trim()?.lowercase() ?: "menu"
                    val status = normalizeStatus(rawStatus)

                    val currentDest = child.child("currentDestination").getValue(String::class.java) ?: ""
                    val elapsed = (child.child("elapsedSeconds").getValue(Long::class.java) ?: 0L).toInt()
                    val total = (child.child("totalSeconds").getValue(Long::class.java) ?: 360L).toInt()
                    val interactionAt = (child.child("interactionAt").getValue(Long::class.java) ?: 0L).toInt()
                    val leadSec = (child.child("interactionLeadSeconds").getValue(Long::class.java) ?: 0L).toInt()
                    val battery = (child.child("batteryLevel").getValue(Long::class.java) ?: 100L).toInt()
                    val lastSeenRaw = child.child("lastSeen").value
                    val lastSeen = when (lastSeenRaw) {
                        is Number -> lastSeenRaw.toLong()
                        else -> 0L
                    }

                    val currentVideoId = child.child("currentVideoId").getValue(String::class.java) ?: ""
                    val availableVideosJson = child.child("availableVideosJson").getValue(String::class.java) ?: "[]"
                    val availableVideos = (child.child("availableVideos").value as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

                    rtdbMap[code] = DeviceInfo(
                        code = code,
                        displayName = displayName,
                        deviceModel = deviceModel,
                        appVersion = appVersion,
                        lastSeen = lastSeen,
                        arenaId = devArenaId.ifBlank { null },
                        arenaName = arenaName,
                        heightMode = heightMode,
                        heightFineCm = heightFineCm,
                        status = status,
                        destinationOptions = emptyList(),
                        currentDestination = currentDest,
                        elapsedSeconds = elapsed,
                        totalSeconds = total,
                        interactionAt = interactionAt,
                        interactionLeadSeconds = leadSec,
                        batteryLevel = battery,
                        currentVideoId = currentVideoId,
                        availableVideosJson = availableVideosJson,
                        availableVideos = availableVideos
                    )
                }
                emitArenaDevices()
            }

            override fun onCancelled(error: DatabaseError) { }
        }
        rtdbRef.addValueEventListener(rtdbListener)

        awaitClose {
            firestoreReg.remove()
            rtdbRef.removeEventListener(rtdbListener)
        }
    }

    override suspend fun createArena(
        name: String,
        googleMapsUrl: String,
        maxDevices: Int,
        initialCodes: List<String>,
        operatorUsername: String,
        operatorPassword: String
    ): Result<ArenaInfo> {
        return try {
            val arenaId = "arena_" + System.currentTimeMillis()
            val arenaData = hashMapOf<String, Any>(
                "name" to name.trim(),
                "googleMapsUrl" to googleMapsUrl.trim(),
                "maxDevices" to maxDevices,
                "deviceCodes" to initialCodes,
                "operatorUsername" to operatorUsername.trim(),
                "operatorPassword" to operatorPassword.trim(),
                "createdAt" to FieldValue.serverTimestamp()
            )

            firestore.collection("arenas").document(arenaId).set(arenaData).await()

            // Save in Realtime Database as well for instant queries
            try {
                val rtdbData = hashMapOf<String, Any>(
                    "name" to name.trim(),
                    "googleMapsUrl" to googleMapsUrl.trim(),
                    "maxDevices" to maxDevices,
                    "deviceCodes" to initialCodes,
                    "operatorUsername" to operatorUsername.trim(),
                    "operatorPassword" to operatorPassword.trim(),
                    "createdAt" to ServerValue.TIMESTAMP
                )
                rtdb.getReference("arenas").child(arenaId).setValue(rtdbData).await()
            } catch (_: Exception) { }

            // Link initial codes to arena strictly modifying allowed fields
            for (code in initialCodes) {
                val sanitizedCode = code.trim().uppercase()
                try {
                    firestore.collection("devices").document(sanitizedCode).update(
                        mapOf("arenaId" to arenaId, "arenaName" to name.trim())
                    ).await()
                } catch (_: Exception) { }
                try {
                    rtdb.getReference("devices").child(sanitizedCode).updateChildren(
                        mapOf("arenaId" to arenaId, "arenaName" to name.trim())
                    ).await()
                } catch (_: Exception) { }
            }

            val newArena = ArenaInfo(
                id = arenaId,
                name = name.trim(),
                googleMapsUrl = googleMapsUrl.trim(),
                maxDevices = maxDevices,
                deviceCodes = initialCodes,
                operatorUsername = operatorUsername.trim(),
                operatorPassword = operatorPassword.trim()
            )
            Result.success(newArena)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateArenaOperator(
        arenaId: String,
        operatorUsername: String,
        operatorPassword: String
    ): Result<Unit> {
        return try {
            firestore.collection("arenas").document(arenaId).update(
                mapOf(
                    "operatorUsername" to operatorUsername.trim(),
                    "operatorPassword" to operatorPassword.trim()
                )
            ).await()
            try {
                rtdb.getReference("arenas").child(arenaId).updateChildren(
                    mapOf(
                        "operatorUsername" to operatorUsername.trim(),
                        "operatorPassword" to operatorPassword.trim()
                    )
                ).await()
            } catch (_: Exception) { }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteArena(arenaId: String): Result<Unit> {
        return try {
            val arenaDoc = firestore.collection("arenas").document(arenaId).get().await()
            @Suppress("UNCHECKED_CAST")
            val deviceCodes = (arenaDoc.get("deviceCodes") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

            // Disassociate all devices in Firestore and RTDB strictly on allowed fields
            for (code in deviceCodes) {
                val sanitizedCode = code.trim().uppercase()
                try {
                    firestore.collection("devices").document(sanitizedCode).update(
                        mapOf("arenaId" to "", "arenaName" to "")
                    ).await()
                } catch (_: Exception) { }
                try {
                    rtdb.getReference("devices").child(sanitizedCode).updateChildren(
                        mapOf("arenaId" to "", "arenaName" to "")
                    ).await()
                } catch (_: Exception) { }
            }

            // Also delete arena in RTDB
            try {
                rtdb.getReference("arenas").child(arenaId).removeValue().await()
            } catch (_: Exception) { }

            // Delete the arena document in Firestore
            firestore.collection("arenas").document(arenaId).delete().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun linkDeviceToArena(
        code: String,
        arenaId: String,
        arenaName: String,
        displayName: String
    ): Result<Unit> {
        val sanitizedCode = code.trim().uppercase()
        return try {
            // Strictly only allowed fields in Firestore devices/{code} update
            val updates = mutableMapOf<String, Any>(
                "arenaId" to arenaId,
                "arenaName" to arenaName
            )
            if (displayName.isNotBlank()) {
                updates["displayName"] = displayName.trim().take(60)
            }

            try {
                firestore.collection("devices").document(sanitizedCode).update(updates).await()
            } catch (_: Exception) {
                // If doc doesn't exist yet, create basic doc
                firestore.collection("devices").document(sanitizedCode).set(
                    mapOf(
                        "code" to sanitizedCode,
                        "displayName" to (displayName.trim().take(60).ifEmpty { "Quest $sanitizedCode" }),
                        "arenaId" to arenaId,
                        "arenaName" to arenaName,
                        "heightMode" to "adulto",
                        "heightFineCm" to 0
                    )
                ).await()
            }

            firestore.collection("arenas").document(arenaId).update(
                "deviceCodes", FieldValue.arrayUnion(sanitizedCode)
            ).await()

            // Sync to RTDB
            try {
                rtdb.getReference("devices").child(sanitizedCode).updateChildren(updates).await()
            } catch (_: Exception) { }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun unlinkDeviceFromArena(code: String, arenaId: String): Result<Unit> {
        val sanitizedCode = code.trim().uppercase()
        return try {
            try {
                firestore.collection("devices").document(sanitizedCode).update(
                    mapOf("arenaId" to "", "arenaName" to "")
                ).await()
                firestore.collection("arenas").document(arenaId).update(
                    "deviceCodes", FieldValue.arrayRemove(sanitizedCode)
                ).await()
            } catch (_: Exception) { }

            try {
                rtdb.getReference("devices").child(sanitizedCode).updateChildren(
                    mapOf("arenaId" to "", "arenaName" to "")
                ).await()
            } catch (_: Exception) { }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteDevice(code: String, arenaId: String?): Result<Unit> {
        val sanitizedCode = code.trim().uppercase()
        return try {
            // Se estiver vinculado a uma arena, remove do array deviceCodes da arena
            if (!arenaId.isNullOrBlank()) {
                try {
                    firestore.collection("arenas").document(arenaId).update(
                        "deviceCodes", FieldValue.arrayRemove(sanitizedCode)
                    ).await()
                } catch (_: Exception) { }
            }

            // Exclui o documento do óculos no Firestore
            firestore.collection("devices").document(sanitizedCode).delete().await()

            // Exclui o nó do óculos no Realtime Database
            try {
                rtdb.getReference("devices").child(sanitizedCode).removeValue().await()
            } catch (_: Exception) { }

            // Tenta limpar comandos remotos residuais, se existirem
            try {
                firestore.collection(CommandContract.COLLECTION_NAME).document(sanitizedCode).delete().await()
            } catch (_: Exception) { }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateDeviceHeight(
        code: String,
        heightMode: String,
        heightFineCm: Int
    ): Result<Unit> {
        val sanitizedCode = code.trim().uppercase()
        val clampedFine = heightFineCm.coerceIn(-30, 30)
        return try {
            // Write to Firestore strictly allowed fields
            firestore.collection("devices").document(sanitizedCode).update(
                mapOf(
                    "heightMode" to heightMode,
                    "heightFineCm" to clampedFine
                )
            ).await()

            try {
                rtdb.getReference("devices").child(sanitizedCode).updateChildren(
                    mapOf(
                        "heightMode" to heightMode,
                        "heightFineCm" to clampedFine
                    )
                ).await()
            } catch (_: Exception) { }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateArenaDevicesHeight(
        deviceCodes: List<String>,
        heightMode: String,
        heightFineCm: Int
    ): Result<Int> {
        if (deviceCodes.isEmpty()) return Result.success(0)
        val clampedFine = heightFineCm.coerceIn(-30, 30)
        return try {
            val batch = firestore.batch()
            for (code in deviceCodes) {
                val ref = firestore.collection("devices").document(code.trim().uppercase())
                batch.update(ref, mapOf("heightMode" to heightMode, "heightFineCm" to clampedFine))
            }
            batch.commit().await()

            for (code in deviceCodes) {
                try {
                    rtdb.getReference("devices").child(code.trim().uppercase()).updateChildren(
                        mapOf("heightMode" to heightMode, "heightFineCm" to clampedFine)
                    )
                } catch (_: Exception) { }
            }

            Result.success(deviceCodes.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun playDevice(deviceCode: String, videoId: String?): Result<Unit> {
        val sanitized = deviceCode.trim().uppercase()
        return try {
            remoteCommandRepository.sendPlayCommand(sanitized, videoId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun stopDevice(deviceCode: String): Result<Unit> {
        val sanitized = deviceCode.trim().uppercase()
        return try {
            remoteCommandRepository.sendStopCommand(sanitized)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun chooseDestination(deviceCode: String, destination: String): Result<Unit> {
        val sanitized = deviceCode.trim().uppercase()
        return try {
            remoteCommandRepository.sendChooseCommand(sanitized, destination)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun playCollective(
        arenaId: String,
        deviceCodes: List<String>,
        videoId: String?
    ): Result<Int> {
        return try {
            val count = remoteCommandRepository.sendPlayCollective(deviceCodes, videoId).getOrDefault(deviceCodes.size)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun stopCollective(
        arenaId: String,
        deviceCodes: List<String>
    ): Result<Int> {
        return try {
            val count = remoteCommandRepository.sendStopCollective(deviceCodes).getOrDefault(deviceCodes.size)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun chooseCollective(
        arenaId: String,
        deviceCodes: List<String>,
        destination: String
    ): Result<Int> {
        return try {
            val count = remoteCommandRepository.sendChooseCollective(deviceCodes, destination).getOrDefault(deviceCodes.size)
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeStatus(raw: String): String {
        return when (raw) {
            "tocando", "playing" -> "tocando"
            "pergunta_em_breve", "prompting_soon" -> "pergunta_em_breve"
            "escolhendo", "choosing" -> "escolhendo"
            "parado", "paused", "stopped" -> "parado"
            else -> "menu"
        }
    }

    override fun getAvailableDestinations(): List<DestinationInfo> {
        return emptyList()
    }
}
