package com.gustirafi.dentiq.parser

import com.gustirafi.dentiq.data.FilterConfig
import com.gustirafi.dentiq.data.FilterMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNotificationParserTest {

    private val rules = MerchantCatalog.defaultRules().map {
        if (it.packageNames.isNotEmpty()) it.copy(enabled = true) else it
    }

    @Test
    fun defaultRulesStartDisabledOnFreshInstall() {
        assertTrue(MerchantCatalog.defaultRules().none { it.enabled })
    }

    @Test
    fun parsesGoPayMerchantAndDanaAndBcaNotifications() {
        val parser = PaymentNotificationParser()

        val gopay = parser.parse(
            packageName = "com.gobiz.app",
            title = "Pembayaran GoPay Diterima",
            text = "Anda menerima pembayaran QRIS sebesar Rp 45.000",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 1_000_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(gopay is ParseResult.Matched)
        gopay as ParseResult.Matched
        assertEquals("GoPay Merchant / GoFood", gopay.event.merchantName)
        assertEquals(45_000L, gopay.event.amount)

        val dana = parser.parse(
            packageName = "id.dana",
            title = "DANA",
            text = "Kamu menerima Rp125.500,00 dari Budi",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 1_010_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(dana is ParseResult.Matched)
        assertEquals(125_500L, (dana as ParseResult.Matched).event.amount)

        val bca = parser.parse(
            packageName = "com.bca",
            title = "BCA mobile",
            text = "Dana masuk QRIS sebesar IDR 75,000.00",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 1_020_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(bca is ParseResult.Matched)
        assertEquals(75_000L, (bca as ParseResult.Matched).event.amount)
    }

    @Test
    fun rejectsPromoOutgoingAndOngoingNotifications() {
        val parser = PaymentNotificationParser()

        val promo = parser.parse(
            packageName = "id.dana",
            title = "Promo Spesial!",
            text = "Dapatkan cashback Rp 20.000 hari ini!",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 2_000_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(promo is ParseResult.Ignored)

        val outgoing = parser.parse(
            packageName = "ovo.id",
            title = "Transfer Berhasil",
            text = "Transfer ke Andi sebesar Rp 50.000 berhasil dikirim",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 2_010_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(outgoing is ParseResult.Ignored)

        val ongoing = parser.parse(
            packageName = "com.gojek.app",
            title = "Pesanan GoPay",
            text = "Pembayaran diterima Rp 10.000",
            bigText = null,
            subText = null,
            isOngoing = true,
            timestamp = 2_020_000L,
            rules = rules,
            filterConfig = FilterConfig(ignoreOngoingNotifications = true)
        )
        assertTrue(ongoing is ParseResult.Ignored)
    }

    @Test
    fun deduplicatesRepeatedNotificationsWithinWindow() {
        val parser = PaymentNotificationParser()
        val filter = FilterConfig(dedupWindowSeconds = 5)

        val first = parser.parse(
            packageName = "com.shopee.id",
            title = "ShopeePay",
            text = "Uang masuk Rp 30.000",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 5_000_000L,
            rules = rules,
            filterConfig = filter
        )
        assertTrue(first is ParseResult.Matched)

        val duplicate = parser.parse(
            packageName = "com.shopee.id",
            title = "ShopeePay",
            text = "Uang masuk Rp 30.000",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 5_003_000L,
            rules = rules,
            filterConfig = filter
        )
        assertTrue(duplicate is ParseResult.Ignored)

        val afterWindow = parser.parse(
            packageName = "com.shopee.id",
            title = "ShopeePay",
            text = "Uang masuk Rp 30.000",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 5_007_000L,
            rules = rules,
            filterConfig = filter
        )
        assertTrue(afterWindow is ParseResult.Matched)
    }

    @Test
    fun supportsAmountOnlyAndAllNotificationsFilterModes() {
        val parser = PaymentNotificationParser()
        val customRule = rules.first { it.id == "qris_custom_template" }.copy(
            packageNames = listOf("com.pos.custom"),
            enabled = true,
            filterMode = FilterMode.AMOUNT_ONLY
        )

        val amountOnlyMatch = parser.parse(
            packageName = "com.pos.custom",
            title = "Kasir",
            text = "Order #12 Rp 18.000",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 6_000_000L,
            rules = listOf(customRule),
            filterConfig = FilterConfig()
        )
        assertTrue(amountOnlyMatch is ParseResult.Matched)
        assertEquals(18_000L, (amountOnlyMatch as ParseResult.Matched).event.amount)
    }

    @Test
    fun parsesShorthandAmountsAndExtractsSender() {
        val parser = PaymentNotificationParser()

        val rbResult = parser.parse(
            packageName = "id.dana",
            title = "DANA",
            text = "Kamu menerima 50rb dari Budi Santoso via QRIS",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 7_000_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(rbResult is ParseResult.Matched)
        rbResult as ParseResult.Matched
        assertEquals(50_000L, rbResult.event.amount)
        assertEquals("Budi Santoso", rbResult.event.senderName)

        val jtResult = parser.parse(
            packageName = "com.bca",
            title = "BCA mobile",
            text = "Dana masuk 1,2jt dari Andi Pratama berhasil",
            bigText = null,
            subText = null,
            isOngoing = false,
            timestamp = 7_010_000L,
            rules = rules,
            filterConfig = FilterConfig()
        )
        assertTrue(jtResult is ParseResult.Matched)
        jtResult as ParseResult.Matched
        assertEquals(1_200_000L, jtResult.event.amount)
        assertEquals("Andi Pratama", jtResult.event.senderName)
    }
}
