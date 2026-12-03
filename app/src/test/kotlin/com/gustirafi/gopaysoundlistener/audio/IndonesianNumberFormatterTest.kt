package com.gustirafi.gopaysoundlistener.audio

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
        assertEquals("Pembayaran GoPay Merchant sebesar lima puluh ribu rupiah telah diterima", speech)
    }
}
