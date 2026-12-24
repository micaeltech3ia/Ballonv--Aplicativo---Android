package com.balloonvr.send.data

object CommandContract {
    const val COLLECTION_NAME = "remoteCommands"
    const val DOCUMENT_GLOBAL = "balloonQuest"

    const val COMMAND_PLAY = "play"
    const val COMMAND_STOP = "stop"
    const val COMMAND_CHOOSE = "choose"
    const val COMMAND_SELECT_VIDEO = "select_video"

    const val FIELD_COMMAND = "command"
    const val FIELD_REQUEST_ID = "requestId"
    const val FIELD_DESTINATION = "destination"
    const val FIELD_VIDEO_ID = "videoId"

    /**
     * Calculates the next positive requestId based on the current document value.
     * Starts at 1 if the document does not exist or current value is null / <= 0.
     */
    fun calculateNextRequestId(currentId: Long?): Long {
        return if (currentId == null || currentId < 1L) {
            1L
        } else {
            currentId + 1L
        }
    }

    /**
     * Builds the exact payload for 'play' allowed by the Firestore security rules.
     * Contains 'command', 'requestId' and optional 'videoId'.
     */
    fun createPlayPayload(requestId: Long, videoId: String? = null): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            FIELD_COMMAND to COMMAND_PLAY,
            FIELD_REQUEST_ID to requestId
        )
        if (!videoId.isNullOrBlank()) {
            map[FIELD_VIDEO_ID] = videoId.trim()
        }
        return map
    }

    /**
     * Builds payload for 'select_video' command.
     */
    fun createSelectVideoPayload(requestId: Long, videoId: String): Map<String, Any> {
        return mapOf(
            FIELD_COMMAND to COMMAND_SELECT_VIDEO,
            FIELD_REQUEST_ID to requestId,
            FIELD_VIDEO_ID to videoId.trim()
        )
    }

    /**
     * Builds the exact payload for 'stop' allowed by the Firestore security rules.
     * Strictly contains ONLY 'command' and 'requestId'. MUST NOT contain 'destination'.
     */
    fun createStopPayload(requestId: Long): Map<String, Any> {
        return mapOf(
            FIELD_COMMAND to COMMAND_STOP,
            FIELD_REQUEST_ID to requestId
        )
    }

    /**
     * Builds the exact payload for 'choose' allowed by the Firestore security rules.
     * Strictly contains 'command', 'requestId', and 'destination' (1..60 chars).
     */
    fun createChoosePayload(requestId: Long, destination: String): Map<String, Any> {
        val sanitized = destination.trim().take(60).ifEmpty { "Destino" }
        return mapOf(
            FIELD_COMMAND to COMMAND_CHOOSE,
            FIELD_REQUEST_ID to requestId,
            FIELD_DESTINATION to sanitized
        )
    }

    fun isValidDestination(destination: String?): Boolean {
        if (destination.isNullOrBlank()) return false
        val trimmed = destination.trim()
        return trimmed.length in 1..60
    }

    /**
     * Backward compatibility helper for play payload.
     */
    fun createPayload(requestId: Long): Map<String, Any> = createPlayPayload(requestId)
}
