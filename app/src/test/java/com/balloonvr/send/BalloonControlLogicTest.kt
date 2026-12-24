package com.balloonvr.send

import com.balloonvr.send.data.BalloonControlRepository
import com.balloonvr.send.data.FirestoreBalloonControlRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BalloonControlLogicTest {

    @Test
    fun constants_matchVRContract() {
        assertEquals("control", FirestoreBalloonControlRepository.COLLECTION_CONTROL)
        assertEquals("balloon", FirestoreBalloonControlRepository.DOCUMENT_BALLOON)
        assertEquals("index", FirestoreBalloonControlRepository.FIELD_INDEX)
        assertEquals(0, FirestoreBalloonControlRepository.INDEX_AIR_BALLOON)
        assertEquals(1, FirestoreBalloonControlRepository.INDEX_CRIA_AMIGOS)
    }

    @Test
    fun toggleIndex_alternatesBetween0and1() {
        var currentIndex = 0
        var nextIndex = if (currentIndex == 0) 1 else 0
        assertEquals(1, nextIndex)

        currentIndex = nextIndex
        nextIndex = if (currentIndex == 0) 1 else 0
        assertEquals(0, nextIndex)
    }

    @Test
    fun fakeRepository_observesAndTogglesSuccessfully() = runBlocking {
        var storedIndex = 0
        val fakeRepo = object : BalloonControlRepository {
            override fun observeBalloonIndex(targetId: String) = flowOf(Result.success(storedIndex))
            override suspend fun setBalloonIndex(newIndex: Int, arenaId: String?, deviceCodes: List<String>): Result<Unit> {
                storedIndex = newIndex
                return Result.success(Unit)
            }
        }

        // Initial index
        assertEquals(0, storedIndex)

        // Toggle to 1
        val toggleResult1 = fakeRepo.setBalloonIndex(if (storedIndex == 0) 1 else 0)
        assertTrue(toggleResult1.isSuccess)
        assertEquals(1, storedIndex)

        // Toggle back to 0
        val toggleResult2 = fakeRepo.setBalloonIndex(if (storedIndex == 0) 1 else 0)
        assertTrue(toggleResult2.isSuccess)
        assertEquals(0, storedIndex)
    }

    @Test
    fun fakeRepository_handlesNetworkError() = runBlocking {
        val fakeRepo = object : BalloonControlRepository {
            override fun observeBalloonIndex(targetId: String) = flowOf(Result.failure<Int>(Exception("Network timeout")))
            override suspend fun setBalloonIndex(newIndex: Int, arenaId: String?, deviceCodes: List<String>): Result<Unit> {
                return Result.failure(Exception("Permission denied"))
            }
        }

        val result = fakeRepo.setBalloonIndex(1)
        assertFalse(result.isSuccess)
        assertEquals("Permission denied", result.exceptionOrNull()?.message)
    }
}
