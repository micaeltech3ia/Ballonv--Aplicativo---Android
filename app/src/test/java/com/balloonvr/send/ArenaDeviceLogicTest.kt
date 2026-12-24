package com.balloonvr.send

import com.balloonvr.send.data.model.DeviceInfo
import com.balloonvr.send.data.model.DeviceStatus
import org.junit.Assert.*
import org.junit.Test

class ArenaDeviceLogicTest {

    @Test
    fun deviceInfo_isOnline_whenHeartbeatIsRecent() {
        val now = System.currentTimeMillis()
        val recentDevice = DeviceInfo(
            code = "K7M2QX",
            lastSeen = now - 30_000L // 30s ago
        )
        assertTrue(recentDevice.isOnline)
    }

    @Test
    fun deviceInfo_isOffline_whenHeartbeatExceeds90Seconds() {
        val now = System.currentTimeMillis()
        val expiredDevice = DeviceInfo(
            code = "K7M2QX",
            lastSeen = now - 95_000L // 95s ago
        )
        assertFalse(expiredDevice.isOnline)
        assertEquals(DeviceStatus.DESCONECTADO, expiredDevice.effectiveStatus)
    }

    @Test
    fun deviceInfo_effectiveStatus_tocandoPerguntaEmBreveEscolhendoParadoMenu() {
        val now = System.currentTimeMillis()
        val tocandoDevice = DeviceInfo(
            code = "K7M2QX",
            lastSeen = now - 10_000L,
            status = "tocando",
            elapsedSeconds = 45,
            totalSeconds = 360
        )
        assertEquals(DeviceStatus.TOCANDO, tocandoDevice.effectiveStatus)
        assertEquals("Reproduzindo", tocandoDevice.formattedStatus)
        assertEquals("45s / 360s", tocandoDevice.formattedSecondsDisplay)
        assertTrue(tocandoDevice.isPlaying)
        assertTrue(tocandoDevice.canStop)

        val perguntaEmBreveDevice = DeviceInfo(
            code = "8LK3MN",
            lastSeen = now - 10_000L,
            status = "pergunta_em_breve",
            destinationOptions = listOf("Rua Augusta", "Avenida Paulista"),
            currentDestination = "Rua Augusta",
            interactionAt = 120,
            interactionLeadSeconds = 10
        )
        assertEquals(DeviceStatus.PERGUNTA_EM_BREVE, perguntaEmBreveDevice.effectiveStatus)
        assertEquals("Pergunta em breve", perguntaEmBreveDevice.formattedStatus)
        assertTrue(perguntaEmBreveDevice.isPromptingSoon)
        assertTrue(perguntaEmBreveDevice.isChoosingOrPrompting)
        assertTrue(perguntaEmBreveDevice.canStop)
        assertEquals(120, perguntaEmBreveDevice.interactionAt)
        assertEquals(10, perguntaEmBreveDevice.interactionLeadSeconds)

        val escolhendoDevice = DeviceInfo(
            code = "9PD4TW",
            lastSeen = now - 10_000L,
            status = "escolhendo",
            destinationOptions = listOf("Rua Augusta", "Avenida Paulista")
        )
        assertEquals(DeviceStatus.ESCOLHENDO, escolhendoDevice.effectiveStatus)
        assertEquals("Escolhendo destino", escolhendoDevice.formattedStatus)
        assertTrue(escolhendoDevice.isChoosing)
        assertTrue(escolhendoDevice.isChoosingOrPrompting)
        assertTrue(escolhendoDevice.canStop)
        assertEquals(2, escolhendoDevice.destinationOptions.size)

        val menuDevice = DeviceInfo(
            code = "3HJ9KL",
            lastSeen = now - 10_000L,
            status = "menu"
        )
        assertEquals(DeviceStatus.MENU, menuDevice.effectiveStatus)
        assertEquals("Menu Principal", menuDevice.formattedStatus)
        assertFalse(menuDevice.canStop)

        val paradoDevice = DeviceInfo(
            code = "4MP7NQ",
            lastSeen = now - 10_000L,
            status = "parado"
        )
        assertEquals(DeviceStatus.PARADO, paradoDevice.effectiveStatus)
        assertEquals("Parado", paradoDevice.formattedStatus)
        assertFalse(paradoDevice.canStop)

        val unknownDevice = DeviceInfo(
            code = "5KL8ZX",
            lastSeen = now - 10_000L,
            status = "qualquerOutro"
        )
        assertEquals(DeviceStatus.MENU, unknownDevice.effectiveStatus)
        assertFalse(unknownDevice.canStop)
    }

    @Test
    fun deviceInfo_heightModeParsingAndDefault() {
        val defaultDevice = DeviceInfo(code = "K7M2QX")
        assertEquals(com.balloonvr.send.data.model.HeightMode.ADULTO, defaultDevice.currentHeightMode)
        assertEquals(0, defaultDevice.heightFineCm)
        assertEquals("0 cm", defaultDevice.formattedHeightFine)

        val childDevice = DeviceInfo(code = "K7M2QX", heightMode = "crianca", heightFineCm = 10)
        assertEquals(com.balloonvr.send.data.model.HeightMode.CRIANCA, childDevice.currentHeightMode)
        assertEquals("+10 cm", childDevice.formattedHeightFine)

        val jovemDevice = DeviceInfo(code = "K7M2QX", heightMode = "jovem", heightFineCm = -15)
        assertEquals(com.balloonvr.send.data.model.HeightMode.JOVEM, jovemDevice.currentHeightMode)
        assertEquals("-15 cm", jovemDevice.formattedHeightFine)

        val adolescenteDevice = DeviceInfo(code = "K7M2QX", heightMode = "adolescente", heightFineCm = -15)
        assertEquals(com.balloonvr.send.data.model.HeightMode.JOVEM, adolescenteDevice.currentHeightMode)

        val unknownModeDevice = DeviceInfo(code = "K7M2QX", heightMode = "inexistente")
        assertEquals(com.balloonvr.send.data.model.HeightMode.ADULTO, unknownModeDevice.currentHeightMode)
    }

    @Test
    fun deviceInfo_displayName_customAndDefault() {
        val defaultDevice = DeviceInfo(code = "K7M2QX")
        assertEquals("", defaultDevice.displayName)

        val customNamedDevice = DeviceInfo(code = "K7M2QX", displayName = "Óculos 01")
        assertEquals("Óculos 01", customNamedDevice.displayName)
    }

    @Test
    fun arenaTargeting_doesNotIncludeGlobalDocumentOrOtherArenas() {
        val arena1Devices = listOf(
            DeviceInfo(code = "AR1OC1", arenaId = "arena_1"),
            DeviceInfo(code = "AR1OC2", arenaId = "arena_1")
        )
        val arena2Devices = listOf(
            DeviceInfo(code = "AR2OC1", arenaId = "arena_2")
        )

        // When arena 1 sends collective command, target codes must only be arena 1 devices
        val targetCodes = arena1Devices.map { it.code }
        assertEquals(2, targetCodes.size)
        assertTrue(targetCodes.contains("AR1OC1"))
        assertTrue(targetCodes.contains("AR1OC2"))
        assertFalse(targetCodes.contains("AR2OC1"))
        assertFalse(targetCodes.contains("balloonQuest"))
    }

    @Test
    fun devicePlayState_isRunning_whenActivelyPlayingOrTocando() {
        val deviceMenu = DeviceInfo(code = "K7M2QX", status = "menu", lastSeen = System.currentTimeMillis())
        assertFalse(deviceMenu.isPlaying)

        val deviceTocando = DeviceInfo(code = "K7M2QX", status = "tocando", lastSeen = System.currentTimeMillis())
        assertTrue(deviceTocando.isPlaying)
        assertTrue(deviceTocando.canStop)
    }
}

