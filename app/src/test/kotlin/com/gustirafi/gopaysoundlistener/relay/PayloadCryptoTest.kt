package com.gustirafi.gopaysoundlistener.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PayloadCryptoTest {

    @Test
    fun encryptsAndDecryptsWithMatchingRoomAndPin() {
        val plain = """{"eventId":"abc-123","amount":50000,"merchantName":"GoPay"}"""
        val encrypted = PayloadCrypto.encrypt(plain, "PS-8F3K9A", "482910")
        val decrypted = PayloadCrypto.decrypt(encrypted, "ps-8f3k9a", "482910")
        assertEquals(plain, decrypted)
    }

    @Test
    fun failsDecryptionWithWrongPin() {
        val plain = """{"eventId":"abc-123","amount":50000}"""
        val encrypted = PayloadCrypto.encrypt(plain, "PS-8F3K9A", "482910")
        assertThrows(Exception::class.java) {
            PayloadCrypto.decrypt(encrypted, "PS-8F3K9A", "000000")
        }
    }
}
