package com.balloonvr.send.data.model

enum class HeightMode(val id: String, val label: String) {
    CRIANCA("crianca", "Criança"),
    JOVEM("adolescente", "Jovem"),
    ADULTO("adulto", "Adulto");

    companion object {
        fun fromId(id: String?): HeightMode =
            when (id?.lowercase()?.trim()) {
                "crianca" -> CRIANCA
                "jovem", "adolescente" -> JOVEM
                "adulto" -> ADULTO
                else -> ADULTO
            }
    }
}

data class AvailableVideoItem(
    val id: String,
    val name: String
)

data class DeviceInfo(
    val code: String = "",
    val displayName: String = "",
    val deviceModel: String = "Meta Quest",
    val appVersion: String = "1.0",
    val lastSeen: Long = 0L,
    val arenaId: String? = null,
    val arenaName: String? = null,
    val heightMode: String = "adulto",
    val heightFineCm: Int = 0,
    val status: String = "menu", // "menu", "tocando", "pergunta_em_breve", "escolhendo", "parado"
    val destinationOptions: List<String> = emptyList(),
    val currentDestination: String = "",
    val elapsedSeconds: Int = 0,
    val totalSeconds: Int = 360,
    val interactionAt: Int = 0,
    val interactionLeadSeconds: Int = 0,
    val batteryLevel: Int = 100,
    // NOVOS CAMPOS DE VÍDEO
    val currentVideoId: String = "",
    val availableVideosJson: String = "[]",
    val availableVideos: List<String> = emptyList()
) {
    val parsedAvailableVideos: List<AvailableVideoItem>
        get() {
            if (availableVideosJson.isNotBlank() && availableVideosJson != "[]") {
                try {
                    val array = org.json.JSONArray(availableVideosJson)
                    val list = mutableListOf<AvailableVideoItem>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val id = obj.optString("id", "")
                        val name = obj.optString("name", id)
                        if (id.isNotBlank()) {
                            list.add(AvailableVideoItem(id = id, name = name))
                        }
                    }
                    if (list.isNotEmpty()) return list
                } catch (_: Exception) {}
            }
            return availableVideos.map { AvailableVideoItem(id = it, name = it) }
        }

    val currentHeightMode: HeightMode
        get() = HeightMode.fromId(heightMode)

    val formattedHeightFine: String
        get() = if (heightFineCm > 0) "+$heightFineCm cm" else "$heightFineCm cm"

    val isOnline: Boolean
        get() {
            if (lastSeen <= 0L) return false
            val now = System.currentTimeMillis()
            return (now - lastSeen) < 90_000L // online if heartbeat within 90 seconds (1.5 min)
        }

    val isPlaying: Boolean
        get() = isOnline && (status.equals("tocando", ignoreCase = true) || status.equals("playing", ignoreCase = true))

    val isPromptingSoon: Boolean
        get() = isOnline && status.equals("pergunta_em_breve", ignoreCase = true)

    val isChoosing: Boolean
        get() = isOnline && status.equals("escolhendo", ignoreCase = true)

    val isChoosingOrPrompting: Boolean
        get() = isPromptingSoon || isChoosing

    val isStopped: Boolean
        get() = status.equals("parado", ignoreCase = true)

    val isMenu: Boolean
        get() = !isPlaying && !isPromptingSoon && !isChoosing && !isStopped

    /**
     * Botão PARAR: habilitado quando estiver tocando, com pergunta em breve ou escolhendo.
     * Desabilitado se status == "menu" ou "parado" ou offline.
     */
    val canStop: Boolean
        get() = isOnline && (isPlaying || isPromptingSoon || isChoosing)

    val effectiveStatus: DeviceStatus
        get() = when {
            !isOnline -> DeviceStatus.DESCONECTADO
            isPromptingSoon -> DeviceStatus.PERGUNTA_EM_BREVE
            isChoosing -> DeviceStatus.ESCOLHENDO
            isPlaying -> DeviceStatus.TOCANDO
            isStopped -> DeviceStatus.PARADO
            else -> DeviceStatus.MENU
        }

    val formattedStatus: String
        get() = when (effectiveStatus) {
            DeviceStatus.DESCONECTADO -> "Desconectado"
            DeviceStatus.PERGUNTA_EM_BREVE -> "Pergunta em breve"
            DeviceStatus.ESCOLHENDO -> "Escolhendo destino"
            DeviceStatus.TOCANDO -> "Reproduzindo"
            DeviceStatus.PARADO -> "Parado"
            DeviceStatus.MENU -> "Menu Principal"
            else -> "Menu Principal"
        }

    val formattedLastSeen: String
        get() {
            if (lastSeen <= 0L) return "Nunca visto"
            val diffMinutes = (System.currentTimeMillis() - lastSeen) / 60_000L
            return when {
                diffMinutes < 1 -> "Há poucos segundos"
                diffMinutes == 1L -> "Há 1 minuto"
                diffMinutes < 60 -> "Há $diffMinutes minutos"
                else -> "Há mais de 1 hora"
            }
        }

    val formattedTime: String
        get() {
            val elMin = elapsedSeconds / 60
            val elSec = elapsedSeconds % 60
            val totMin = totalSeconds / 60
            val totSec = totalSeconds % 60
            return "%02d:%02d / %02d:%02d".format(elMin, elSec, totMin, totSec)
        }

    val formattedSecondsDisplay: String
        get() = "${elapsedSeconds}s / ${totalSeconds}s"

    val progressFraction: Float
        get() = if (totalSeconds > 0) (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class DeviceStatus(val label: String) {
    TODOS("Todos"),
    CONECTADOS("Conectados"),
    TOCANDO("Reproduzindo"),
    PERGUNTA_EM_BREVE("Pergunta em breve"),
    ESCOLHENDO("Escolhendo destino"),
    MENU("Menu Principal"),
    PARADO("Parado"),
    DESCONECTADO("Desconectado")
}

data class ArenaInfo(
    val id: String = "",
    val name: String = "",
    val googleMapsUrl: String = "",
    val maxDevices: Int = 10,
    val deviceCodes: List<String> = emptyList(),
    val operatorUsername: String = "",
    val operatorPassword: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val fixedVideoId: String = "",
    val fixedBalloonIndex: Int = 0
) {
    val locationSubtitle: String
        get() = if (name.isNotBlank()) "Gramado Experience • $name" else "Gramado Experience"
}

data class DestinationInfo(
    val id: String,
    val name: String,
    val duration: String,
    val totalSeconds: Int,
    val description: String,
    val tag: String = "360° VR",
    val gradientColors: List<Long> = listOf(0xFF1E3A8A, 0xFF0284C7)
)
