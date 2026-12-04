package com.gustirafi.dentiq.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BranchRouterTest {

    private fun sampleEvent(
        merchantId: String = "gopay_merchant",
        title: String = "Pembayaran Diterima",
        text: String = "Rp 45.000 di Outlet Sudirman"
    ) = PaymentEvent(
        eventId = "ev-1",
        merchantId = merchantId,
        merchantName = "GoPay Merchant",
        packageName = "com.gojek.gopaymerchant",
        amount = 45_000L,
        formattedAmount = "Rp 45.000",
        rawTitle = title,
        rawText = text,
        timestamp = 1_764_800_000_000L
    )

    @Test
    fun routesByKeywordAndAppRuleIndependently() {
        val sudirman = BranchChannel(
            id = "b1",
            name = "Cabang Sudirman",
            roomId = "PS-AAA111",
            pin = "11112222",
            keywords = listOf("Sudirman", "Outlet 1")
        )
        val kemang = BranchChannel(
            id = "b2",
            name = "Cabang Kemang",
            roomId = "PS-BBB222",
            pin = "33334444",
            keywords = listOf("Kemang"),
            merchantRuleIds = listOf("bca_mobile")
        )

        val matchedKeyword = BranchRouter.resolveTargetBranches(
            sampleEvent(text = "Rp 45.000 di Outlet Sudirman"),
            listOf(sudirman, kemang)
        )
        assertEquals(listOf("b1"), matchedKeyword.map { it.id })

        val matchedApp = BranchRouter.resolveTargetBranches(
            sampleEvent(merchantId = "bca_mobile", text = "Transfer masuk Rp 50.000"),
            listOf(sudirman, kemang)
        )
        assertEquals(listOf("b2"), matchedApp.map { it.id })

        val unmatched = BranchRouter.resolveTargetBranches(
            sampleEvent(merchantId = "dana", text = "Pembayaran masuk Rp 20.000"),
            listOf(sudirman, kemang)
        )
        assertTrue(unmatched.isEmpty())
    }

    @Test
    fun ignoresDisabledOrUnpairedBranches() {
        val disabled = BranchChannel(
            id = "b1",
            name = "Cabang Tutup",
            roomId = "PS-AAA111",
            pin = "11112222",
            keywords = listOf("Sudirman"),
            enabled = false
        )
        val matched = BranchRouter.resolveTargetBranches(
            sampleEvent(text = "Outlet Sudirman"),
            listOf(disabled)
        )
        assertTrue(matched.isEmpty())
    }
}
