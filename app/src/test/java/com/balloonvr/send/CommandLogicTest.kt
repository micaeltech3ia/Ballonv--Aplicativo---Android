package com.balloonvr.send

import com.balloonvr.send.data.AuthValidator
import com.balloonvr.send.data.CommandContract
import com.balloonvr.send.data.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandLogicTest {

    @Test
    fun calculateNextRequestId_withNullCurrentId_returnsOne() {
        val nextId = CommandContract.calculateNextRequestId(null)
        assertEquals(1L, nextId)
    }

    @Test
    fun calculateNextRequestId_withZeroOrNegativeCurrentId_returnsOne() {
        assertEquals(1L, CommandContract.calculateNextRequestId(0L))
        assertEquals(1L, CommandContract.calculateNextRequestId(-5L))
    }

    @Test
    fun calculateNextRequestId_withPositiveCurrentId_incrementsByOne() {
        assertEquals(2L, CommandContract.calculateNextRequestId(1L))
        assertEquals(43L, CommandContract.calculateNextRequestId(42L))
        assertEquals(1001L, CommandContract.calculateNextRequestId(1000L))
    }

    @Test
    fun createPlayPayload_containsOnlyAllowedFirestoreFields_andNoDestination() {
        val payload = CommandContract.createPlayPayload(15L)

        // Strict validation: exactly 2 keys
        assertEquals(2, payload.size)
        assertEquals("play", payload[CommandContract.FIELD_COMMAND])
        assertEquals(15L, payload[CommandContract.FIELD_REQUEST_ID])

        // Must NOT contain destination or any Quest state keys
        assertFalse(payload.containsKey(CommandContract.FIELD_DESTINATION))
        assertFalse(payload.containsKey("status"))
        assertFalse(payload.containsKey("destinationOptions"))
        assertFalse(payload.containsKey("currentDestination"))
        assertFalse(payload.containsKey("elapsedSeconds"))
        assertFalse(payload.containsKey("totalSeconds"))
        assertFalse(payload.containsKey("batteryLevel"))
    }

    @Test
    fun createStopPayload_containsOnlyAllowedFirestoreFields_andNoDestination() {
        val payload = CommandContract.createStopPayload(7L)

        // Strict validation: exactly 2 keys
        assertEquals(2, payload.size)
        assertEquals("stop", payload[CommandContract.FIELD_COMMAND])
        assertEquals(7L, payload[CommandContract.FIELD_REQUEST_ID])

        // Must NOT contain destination or any Quest state keys
        assertFalse(payload.containsKey(CommandContract.FIELD_DESTINATION))
        assertFalse(payload.containsKey("status"))
        assertFalse(payload.containsKey("destinationOptions"))
        assertFalse(payload.containsKey("currentDestination"))
    }

    @Test
    fun createChoosePayload_containsDestination_andOnlyAllowedFirestoreFields() {
        val destination = "Rua Augusta"
        val payload = CommandContract.createChoosePayload(8L, destination)

        // Strict validation: exactly 3 keys
        assertEquals(3, payload.size)
        assertEquals("choose", payload[CommandContract.FIELD_COMMAND])
        assertEquals(8L, payload[CommandContract.FIELD_REQUEST_ID])
        assertEquals("Rua Augusta", payload[CommandContract.FIELD_DESTINATION])

        // Destination size validation: 1 to 60 characters
        assertTrue(CommandContract.isValidDestination(payload[CommandContract.FIELD_DESTINATION] as String))
        assertFalse(payload.containsKey("status"))
        assertFalse(payload.containsKey("batteryLevel"))
    }

    @Test
    fun destinationValidation_enforcesOneToSixtyChars() {
        assertFalse(CommandContract.isValidDestination(""))
        assertFalse(CommandContract.isValidDestination("   "))
        assertTrue(CommandContract.isValidDestination("A"))
        assertTrue(CommandContract.isValidDestination("Rua Augusta"))
        assertTrue(CommandContract.isValidDestination("A".repeat(60)))
        assertFalse(CommandContract.isValidDestination("A".repeat(61)))
    }

    @Test
    fun authValidator_validatesCorrectly() {
        assertTrue(AuthValidator.isValidEmailSimple("operator@balloonvr.com"))
        assertTrue(AuthValidator.isValidEmailSimple("user.test@domain.co"))
        assertFalse(AuthValidator.isValidEmailSimple("invalid-email"))
        assertFalse(AuthValidator.isValidEmailSimple("@missinguser.com"))

        val emptyEmail = AuthValidator.validateCredentials("", "123456")
        assertTrue(emptyEmail is ValidationResult.Invalid)

        val invalidEmail = AuthValidator.validateCredentials("notanemail", "123456")
        assertTrue(invalidEmail is ValidationResult.Invalid)

        val shortPassword = AuthValidator.validateCredentials("valid@test.com", "123")
        assertTrue(shortPassword is ValidationResult.Invalid)

        val valid = AuthValidator.validateCredentials("valid@test.com", "password123")
        assertTrue(valid is ValidationResult.Valid)
    }
}
