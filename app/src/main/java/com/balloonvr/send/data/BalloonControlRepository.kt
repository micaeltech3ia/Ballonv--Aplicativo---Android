package com.balloonvr.send.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface BalloonControlRepository {
    fun observeBalloonIndex(targetId: String = "balloon"): Flow<Result<Int>>
    suspend fun setBalloonIndex(
        newIndex: Int,
        arenaId: String? = null,
        deviceCodes: List<String> = emptyList()
    ): Result<Unit>
    suspend fun setArenaFixedConfig(
        arenaName: String,
        balloonIndex: Int,
        videoId: String
    ): Result<Unit>
}

class FirestoreBalloonControlRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : BalloonControlRepository {

    companion object {
        const val COLLECTION_CONTROL = "control"
        const val DOCUMENT_BALLOON = "balloon"
        const val FIELD_INDEX = "index"

        const val INDEX_AIR_BALLOON = 0
        const val INDEX_CRIA_AMIGOS = 1
    }

    override fun observeBalloonIndex(targetId: String): Flow<Result<Int>> = callbackFlow {
        val docId = targetId.ifBlank { DOCUMENT_BALLOON }
        val docRef = firestore.collection(COLLECTION_CONTROL).document(docId)
        val registration: ListenerRegistration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Result.failure(error))
                return@addSnapshotListener
            }

            if (snapshot != null && snapshot.exists()) {
                val index = snapshot.getLong(FIELD_INDEX)?.toInt() ?: INDEX_AIR_BALLOON
                trySend(Result.success(index))
            } else if (snapshot != null && !snapshot.exists()) {
                // Se o documento não existir, inicializa com 0
                docRef.set(mapOf(FIELD_INDEX to INDEX_AIR_BALLOON))
                    .addOnSuccessListener {
                        trySend(Result.success(INDEX_AIR_BALLOON))
                    }
                    .addOnFailureListener { e ->
                        trySend(Result.failure(e))
                    }
            }
        }

        awaitClose { registration.remove() }
    }

    override suspend fun setBalloonIndex(
        newIndex: Int,
        arenaId: String?,
        deviceCodes: List<String>
    ): Result<Unit> {
        return try {
            val targets = mutableListOf<String>()
            if (!arenaId.isNullOrBlank()) {
                targets.add(arenaId.trim())
            }
            targets.addAll(deviceCodes.map { it.trim().uppercase() }.filter { it.isNotBlank() })
            if (targets.isEmpty()) {
                targets.add(DOCUMENT_BALLOON)
            } else {
                targets.add(DOCUMENT_BALLOON)
            }

            val uniqueTargets = targets.distinct()
            for (id in uniqueTargets) {
                try {
                    firestore.collection(COLLECTION_CONTROL)
                        .document(id)
                        .set(mapOf(FIELD_INDEX to newIndex))
                        .await()
                } catch (_: Exception) { }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setArenaFixedConfig(
        arenaName: String,
        balloonIndex: Int,
        videoId: String
    ): Result<Unit> {
        if (arenaName.isBlank()) return Result.failure(IllegalArgumentException("Nome da arena inválido"))
        return try {
            val payload = mapOf(
                "index" to balloonIndex,
                "videoId" to videoId.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection(COLLECTION_CONTROL)
                .document(arenaName)
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
