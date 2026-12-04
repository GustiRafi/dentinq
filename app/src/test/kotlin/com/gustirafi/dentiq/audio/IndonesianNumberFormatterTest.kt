package com.gustirafi.dentiq.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class IndonesianNumberFormatterTest {

    @Test
    fun formatsIndonesianNumbersCorrectly() {
        assertEquals("nol", IndonesianNumberFormatter.toWords(0))
        assertEquals("sebelas", IndonesianNumberFormatter.toWords(11))
        assertEquals("dua puluh lima ribu", IndonesianNumberFormatter.toWords(25_000))
        assertEquals("seratus ribu", IndonesianNumberFormatter.toWords(100_000))
        assertEquals("seribu lima ratus", IndonesianNumberFormatter.toWords(1_500))
        assertEquals(
            "satu juta dua ratus lima puluh ribu rupiah",
            IndonesianNumberFormatter.formatCurrencySpeech(1_250_000)
        )
    }

    @Test
    fun buildsAnnouncementFromTemplate() {
        val speech = IndonesianNumberFormatter.buildAnnouncementText(
            template = "Pembayaran {merchant} sebesar {amount} telah diterima",
            merchantName = "GoPay Merchant",
            amount = 50_000L
        )
        assertEquals("Pembayaran GoPay sebesar lima puluh ribu rupiah telah diterima", speech)

        val bankJago = IndonesianNumberFormatter.buildAnnouncementText(
            template = "Pembayaran {merchant} sebesar {amount} telah diterima",
            merchantName = "Bank Jago",
            amount = 25_000L
        )
        assertEquals("Pembayaran Bank Jago sebesar dua puluh lima ribu rupiah telah diterima", bankJago)

        assertEquals("GoPay", IndonesianNumberFormatter.formatSpokenMerchant("GoPay Merchant / GoFood"))
        assertEquals("GoPay", IndonesianNumberFormatter.formatSpokenMerchant("GoPay / Gojek"))
        assertEquals("OVO", IndonesianNumberFormatter.formatSpokenMerchant("OVO Merchant / GrabMerchant"))
        assertEquals("DANA", IndonesianNumberFormatter.formatSpokenMerchant("DANA Kasir / Bisnis"))
        assertEquals("Bank Jago", IndonesianNumberFormatter.formatSpokenMerchant("Bank Jago"))

        val withSender = IndonesianNumberFormatter.buildAnnouncementText(
            template = "Pembayaran {merchant} sebesar {amount} dari {sender} telah diterima",
            merchantName = "DANA",
            amount = 25_000L,
            senderName = "Budi"
        )
        assertEquals("Pembayaran DANA sebesar dua puluh lima ribu rupiah dari Budi telah diterima", withSender)

        val withoutSender = IndonesianNumberFormatter.buildAnnouncementText(
            template = "Pembayaran {merchant} sebesar {amount} dari {sender} telah diterima",
            merchantName = "DANA",
            amount = 25_000L,
            senderName = ""
        )
        assertEquals("Pembayaran DANA sebesar dua puluh lima ribu rupiah telah diterima", withoutSender)
    }
}
