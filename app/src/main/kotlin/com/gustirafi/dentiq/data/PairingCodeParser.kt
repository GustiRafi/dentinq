package com.gustirafi.dentiq.data

sealed interface PairingCodeParseResult {
    data class Valid(val roomId: String, val pin: String) : PairingCodeParseResult {
        val normalized: String get() = "$roomId:$pin"
    }

    data object InvalidFormat : PairingCodeParseResult
    data object TooShort : PairingCodeParseResult
}

object PairingCodeParser {
    private const val MIN_PART_LENGTH = 4

    fun parse(rawCode: String): PairingCodeParseResult {
        val cleaned = rawCode.trim()
        val parts = cleaned.split(":")
        if (parts.size != 2) {
            return PairingCodeParseResult.InvalidFormat
        }
        val room = parts[0].trim().uppercase()
        val pin = parts[1].trim()
        if (room.length < MIN_PART_LENGTH || pin.length < MIN_PART_LENGTH) {
            return PairingCodeParseResult.TooShort
        }
        return PairingCodeParseResult.Valid(roomId = room, pin = pin)
    }
}
