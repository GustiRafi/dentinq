package com.gustirafi.dentiq.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PairingCodeParserTest {

    @Test
    fun `parse valid standard pairing code`() {
        val result = PairingCodeParser.parse("PS-8F3K9A:48291012")
        assertEquals(PairingCodeParseResult.Valid("PS-8F3K9A", "48291012"), result)
        assertEquals("PS-8F3K9A:48291012", (result as PairingCodeParseResult.Valid).normalized)
    }

    @Test
    fun `parse normalizes whitespace and lowercase room id`() {
        val result = PairingCodeParser.parse("  ps-8f3k9a : 482910  ")
        assertEquals(PairingCodeParseResult.Valid("PS-8F3K9A", "482910"), result)
    }

    @Test
    fun `parse valid branch channel pairing code`() {
        val branch = BranchChannel(
            name = "Cabang 1",
            roomId = "PS-BR1234",
            pin = "98765432"
        )
        val result = PairingCodeParser.parse(branch.pairingCode)
        assertEquals(PairingCodeParseResult.Valid("PS-BR1234", "98765432"), result)
    }

    @Test
    fun `parse rejects blank string`() {
        assertEquals(PairingCodeParseResult.InvalidFormat, PairingCodeParser.parse("   "))
    }

    @Test
    fun `parse rejects QRIS payload`() {
        val qrisPayload = "00020101021126610014COM.GO-JEK.WWW01189360091431234567890210G1234567890303UMI5204581253033605802ID5910TOKO CONTOH6007JAKARTA6304ABCD"
        assertEquals(PairingCodeParseResult.InvalidFormat, PairingCodeParser.parse(qrisPayload))
    }

    @Test
    fun `parse rejects URL with colon`() {
        assertEquals(PairingCodeParseResult.InvalidFormat, PairingCodeParser.parse("https://example.com:8080/test"))
    }

    @Test
    fun `parse rejects short room id or pin`() {
        assertEquals(PairingCodeParseResult.TooShort, PairingCodeParser.parse("PS1:123456"))
        assertEquals(PairingCodeParseResult.TooShort, PairingCodeParser.parse("PS-8F3K9A:123"))
    }
}
