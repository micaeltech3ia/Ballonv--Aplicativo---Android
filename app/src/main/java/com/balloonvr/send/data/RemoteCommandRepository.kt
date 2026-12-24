package com.balloonvr.send.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

interface RemoteCommandRepository {
    suspend fun sendPlayCommand(targetDeviceId: String = CommandContract.DOCUMENT_GLOBAL, videoId: String? = null): Result<Long>
    suspend fun sendStopCommand(targetDeviceId: String = CommandContract.DOCUMENT_GLOBAL): Result<Long>
    suspend fun sendChooseCommand(targetDeviceId: String = CommandContract.DOCUMENT_GLOBAL, destination: String): Result<Long>
    suspend fun sendPlayCollective(targetDeviceIds: List<String>, videoId: String? = null): Result<Int>
    suspend fun sendStopCollective(targetDeviceIds: List<String>): Result<Int>
    suspend fun sendChooseCollective(targetDeviceIds: List<String>, destination: String): Result<Int>
    suspend fun sendPlay(targetCode: String, videoId: String? = null): Result<Long> = sendPlayCommand(targetCode, videoId)
}

class FirestoreRemoteCommandRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : RemoteCommandRepository {

    override suspend fun sendPlayCommand(targetDeviceId: String, videoId: String?): Result<Long> {
        val deviceId = targetDeviceId.trim()
        return try {
            val docRef = firestore
                .collection(CommandContract.COLLECTION_NAME)
                .document(deviceId)

            val nextRequestId = firestore.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentId = snapshot.getLong(CommandContract.FIELD_REQUEST_ID)
                val nextId = CommandContract.calculateNextRequestId(currentId)
                val payload = CommandContract.createPlayPayload(nextId, videoId)
                
                transaction.set(docRef, payload)
                nextId
            }.await()

            Result.success(nextRequestId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendStopCommand(targetDeviceId: String): Result<Long> {
        val deviceId = targetDeviceId.trim()
        return try {
            val docRef = firestore
                .collection(CommandContract.COLLECTION_NAME)
                .document(deviceId)

            val nextRequestId = firestore.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentId = snapshot.getLong(CommandContract.FIELD_REQUEST_ID)
                val nextId = CommandContract.calculateNextRequestId(currentId)
                val payload = CommandContract.createStopPayload(nextId)
                
                transaction.set(docRef, payload)
                nextId
            }.await()

            Result.success(nextRequestId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendChooseCommand(targetDeviceId: String, destination: String): Result<Long> {
        val deviceId = targetDeviceId.trim()
        return try {
            val docRef = firestore
                .collection(CommandContract.COLLECTION_NAME)
                .document(deviceId)

            val nextRequestId = firestore.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentId = snapshot.getLong(CommandContract.FIELD_REQUEST_ID)
                val nextId = CommandContract.calculateNextRequestId(currentId)
                val payload = CommandContract.createChoosePayload(nextId, destination)
                
                transaction.set(docRef, payload)
                nextId
            }.await()

            Result.success(nextRequestId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPlayCollective(targetDeviceIds: List<String>, videoId: String?): Result<Int> = coroutineScope {
        val targets = targetDeviceIds
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
        if (targets.isEmpty()) return@coroutineScope Result.success(0)

        try {
            val jobs = targets.map { deviceId ->
                async {
                    try {
                        val docRef = firestore.collection(CommandContract.COLLECTION_NAME).document(deviceId)
                        firestore.runTransaction { transaction ->
                            val snapshot = transaction.get(docRef)
                            val currentId = snapshot.getLong(CommandContract.FIELD_REQUEST_ID)
                            val nextId = CommandContract.calculateNextRequestId(currentId)
                            val payload = CommandContract.createPlayPayload(nextId, videoId)
                            transaction.set(docRef, payload)
                        }.await()
                        1
                    } catch (e: Exception) {
                        Log.e("RemoteCommand", "Falha ao enviar comando 'play' para $deviceId: ${e.message}", e)
                        0
                    }
                }
            }
            val count = jobs.awaitAll().sum()
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendStopCollective(targetDeviceIds: List<String>): Result<Int> = coroutineScope {
        val targets = targetDeviceIds
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
        if (targets.isEmpty()) return@coroutineScope Result.success(0)

        try {
            val jobs = targets.map { deviceId ->
                async {
                    try {
                        val docRef = firestore.collection(CommandContract.COLLECTION_NAME).document(deviceId)
                        firestore.runTransaction { transaction ->
                            val snapshot = transaction.get(docRef)
                            val currentId = snapshot.getLong(CommandContract.FIELD_REQUEST_ID)
                            val nextId = CommandContract.calculateNextRequestId(currentId)
                            val payload = CommandContract.createStopPayload(nextId)
                            transaction.set(docRef, payload)
                        }.await()
                        1
                    } catch (e: Exception) {
                        Log.e("RemoteCommand", "Falha ao enviar comando 'stop' para $deviceId: ${e.message}", e)
                        0
                    }
                }
            }
            val count = jobs.awaitAll().sum()
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendChooseCollective(targetDeviceIds: List<String>, destination: String): Result<Int> = coroutineScope {
        val targets = targetDeviceIds
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
        if (targets.isEmpty()) return@coroutineScope Result.success(0)

        try {
            val jobs = targets.map { deviceId ->
                async {
                    try {
                        val docRef = firestore.collection(CommandContract.COLLECTION_NAME).document(deviceId)
                        firestore.runTransaction { transaction ->
                            val snapshot = transaction.get(docRef)
                            val currentId = snapshot.getLong(CommandContract.FIELD_REQUEST_ID)
                            val nextId = CommandContract.calculateNextRequestId(currentId)
                            val payload = CommandContract.createChoosePayload(nextId, destination)
                            transaction.set(docRef, payload)
                        }.await()
                        1
                    } catch (e: Exception) {
                        Log.e("RemoteCommand", "Falha ao enviar comando 'choose' para $deviceId: ${e.message}", e)
                        0
                    }
                }
            }
            val count = jobs.awaitAll().sum()
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
