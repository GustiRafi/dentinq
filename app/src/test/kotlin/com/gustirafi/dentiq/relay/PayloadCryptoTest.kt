package com.gustirafi.dentiq.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PayloadCryptoTest {

    @Test
    fun encryptsAndDecryptsWithMatchingRoomAndPin() {
        val plain = """{"eventId":"abc-123","amount":50000,"merchantName":"GoPay"}"""
        val encrypted = PayloadCrypto.encrypt(plain, "PS-8F3K9A", "48291045")
        val decrypted = PayloadCrypto.decrypt(encrypted, "ps-8f3k9a", "48291045")
        assertEquals(plain, decrypted)
    }

    @Test
    fun failsDecryptionWithWrongPin() {
        val plain = """{"eventId":"abc-123","amount":50000}"""
        val encrypted = PayloadCrypto.encrypt(plain, "PS-8F3K9A", "48291045")
        assertThrows(Exception::class.java) {
            PayloadCrypto.decrypt(encrypted, "PS-8F3K9A", "00000000")
        }
    }

    @Test
    fun rejectsCrossPurposeReplayViaAad() {
        val plain = """{"deviceName":"Pixel","ts":12345}"""
        val encryptedPresence = PayloadCrypto.encrypt(
            plainJson = plain,
            roomId = "PS-8F3K9A",
            pin = "48291045",
            purpose = PayloadCrypto.PURPOSE_PRESENCE
        )
        assertEquals(
            plain,
            PayloadCrypto.decrypt(encryptedPresence, "PS-8F3K9A", "48291045", PayloadCrypto.PURPOSE_PRESENCE)
        )
        assertThrows(Exception::class.java) {
            PayloadCrypto.decrypt(encryptedPresence, "PS-8F3K9A", "48291045", PayloadCrypto.PURPOSE_PAYMENTS)
        }
        assertThrows(Exception::class.java) {
            PayloadCrypto.decrypt(encryptedPresence, "PS-8F3K9A", "48291045", PayloadCrypto.PURPOSE_CONTROL)
        }
    }

    @Test
    fun derivesDeterministicOpaqueTopicToken() {
        val tokenA = PayloadCrypto.deriveTopicToken("PS-8F3K9A", "48291045")
        val tokenB = PayloadCrypto.deriveTopicToken("ps-8f3k9a", "48291045")
        val tokenDifferentPin = PayloadCrypto.deriveTopicToken("PS-8F3K9A", "99999999")
        assertEquals(32, tokenA.length)
        assertEquals(tokenA, tokenB)
        assertNotEquals(tokenA, tokenDifferentPin)
    }
}
