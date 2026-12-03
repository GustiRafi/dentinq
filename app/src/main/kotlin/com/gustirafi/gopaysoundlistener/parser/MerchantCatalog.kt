package com.gustirafi.gopaysoundlistener.parser

import com.gustirafi.gopaysoundlistener.data.FilterMode
import com.gustirafi.gopaysoundlistener.data.MerchantCategory
import com.gustirafi.gopaysoundlistener.data.MerchantRule

object MerchantCatalog {

    val commonPositiveKeywords = listOf(
        "pembayaran diterima",
        "pembayaran berhasil",
        "uang masuk",
        "dana masuk",
        "saldo masuk",
        "transfer masuk",
        "berhasil diterima",
        "telah diterima",
        "kamu menerima",
        "anda menerima",
        "terima uang",
        "menerima dana",
        "payment received",
        "qris"
    )

    val commonNegativeKeywords = listOf(
        "promo",
        "diskon",
        "cashback",
        "voucher",
        "kode otp",
        "verifikasi",
        "transfer ke",
        "kirim ke",
        "pembayaran ke",
        "berhasil dikirim",
        "berhasil membayar",
        "bayar tagihan",
        "tagihan",
        "top up gagal",
        "gagal",
        "kadaluarsa",
        "kedaluwarsa",
        "hadiah"
    )

    fun defaultRules(): List<MerchantRule> = listOf(
        MerchantRule(
            id = "gopay_merchant",
            displayName = "GoPay Merchant / GoFood",
            category = MerchantCategory.EWALLET,
            packageNames = listOf(
                "com.gojek.gopaymerchant",
                "com.gojek.resto",
                "com.gobiz.app",
                "com.gojek.merchant"
            ),
            positiveKeywords = commonPositiveKeywords + listOf("transaksi gopay", "pembayaran qris", "gopay"),
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "gopay",
            displayName = "GoPay / Gojek",
            category = MerchantCategory.EWALLET,
            packageNames = listOf(
                "com.gojek.gopay",
                "com.gojek.app",
                "com.gopay.app"
            ),
            positiveKeywords = commonPositiveKeywords + listOf("terima saldo", "masuk ke gopay"),
            negativeKeywords = commonNegativeKeywords + listOf("driver", "pesanan makanan", "goride", "gocar"),
            enabled = false
        ),
        MerchantRule(
            id = "dana_bisnis",
            displayName = "DANA Kasir / Bisnis",
            category = MerchantCategory.EWALLET,
            packageNames = listOf("id.dana.kasir", "id.dana.merchant"),
            positiveKeywords = commonPositiveKeywords + listOf("transaksi masuk", "dana bisnis", "dana kasir"),
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "dana",
            displayName = "DANA",
            category = MerchantCategory.EWALLET,
            packageNames = listOf("id.dana"),
            positiveKeywords = commonPositiveKeywords + listOf("kirim dana", "saldo dana bertambah", "menerima rp"),
            negativeKeywords = commonNegativeKeywords + listOf("dana kaget"),
            enabled = false
        ),
        MerchantRule(
            id = "ovo_merchant",
            displayName = "OVO Merchant / GrabMerchant",
            category = MerchantCategory.EWALLET,
            packageNames = listOf("com.grab.merchant", "id.ovo.merchant"),
            positiveKeywords = commonPositiveKeywords,
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "ovo",
            displayName = "OVO",
            category = MerchantCategory.EWALLET,
            packageNames = listOf("ovo.id"),
            positiveKeywords = commonPositiveKeywords + listOf("ovo cash", "masuk sebesar"),
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "shopee_partner",
            displayName = "Shopee Partner",
            category = MerchantCategory.EWALLET,
            packageNames = listOf("com.shopeepay.merchant.id", "com.shopee.merchant.id"),
            positiveKeywords = commonPositiveKeywords + listOf("shopeepay", "pembayaran"),
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "shopeepay",
            displayName = "ShopeePay / Shopee",
            category = MerchantCategory.EWALLET,
            packageNames = listOf("com.shopeepay.id", "com.shopee.pay.id", "com.shopee.id"),
            positiveKeywords = commonPositiveKeywords + listOf("menerima shopeepay", "uang masuk"),
            negativeKeywords = commonNegativeKeywords + listOf("pesanan sedang", "paket", "shopee live", "gratis ongkir"),
            enabled = false
        ),
        MerchantRule(
            id = "bca_mobile",
            displayName = "BCA mobile",
            category = MerchantCategory.BANK,
            packageNames = listOf("com.bca"),
            positiveKeywords = commonPositiveKeywords + listOf("kredit", "dana masuk", "qr", "transfer dari"),
            negativeKeywords = commonNegativeKeywords + listOf("debet", "debit"),
            enabled = false
        ),
        MerchantRule(
            id = "mybca",
            displayName = "myBCA",
            category = MerchantCategory.BANK,
            packageNames = listOf("com.bca.mybca.omni.android"),
            positiveKeywords = commonPositiveKeywords + listOf("kredit", "dana masuk", "qr"),
            negativeKeywords = commonNegativeKeywords + listOf("debet", "debit"),
            enabled = false
        ),
        MerchantRule(
            id = "brimo",
            displayName = "BRImo / BRI",
            category = MerchantCategory.BANK,
            packageNames = listOf("id.co.bri.brimo", "id.co.bri.merchant"),
            positiveKeywords = commonPositiveKeywords + listOf("transaksi masuk", "kredit", "qris bri"),
            negativeKeywords = commonNegativeKeywords + listOf("debet", "debit"),
            enabled = false
        ),
        MerchantRule(
            id = "livin_mandiri",
            displayName = "Livin' by Mandiri",
            category = MerchantCategory.BANK,
            packageNames = listOf("id.bmri.livin", "id.bmri.livinmerchant"),
            positiveKeywords = commonPositiveKeywords + listOf("dana masuk", "uang masuk", "livin' merchant"),
            negativeKeywords = commonNegativeKeywords + listOf("transaksi keluar"),
            enabled = false
        ),
        MerchantRule(
            id = "bni",
            displayName = "wondr / BNI Mobile",
            category = MerchantCategory.BANK,
            packageNames = listOf("id.co.bni.wondr", "id.bni.wondr", "src.com.bni", "com.bni"),
            positiveKeywords = commonPositiveKeywords + listOf("dana masuk", "kredit"),
            negativeKeywords = commonNegativeKeywords + listOf("debet", "debit"),
            enabled = false
        ),
        MerchantRule(
            id = "seabank",
            displayName = "SeaBank",
            category = MerchantCategory.BANK,
            packageNames = listOf("id.co.bankbkemobile.digitalbank"),
            positiveKeywords = commonPositiveKeywords + listOf("menerima transfer", "dana masuk"),
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "jago",
            displayName = "Bank Jago",
            category = MerchantCategory.BANK,
            packageNames = listOf("com.jago.digitalBanking"),
            positiveKeywords = commonPositiveKeywords + listOf("uang masuk", "kantong"),
            negativeKeywords = commonNegativeKeywords,
            enabled = false
        ),
        MerchantRule(
            id = "qris_custom_template",
            displayName = "QRIS / App Kasir Umum",
            category = MerchantCategory.BANK,
            packageNames = emptyList(),
            positiveKeywords = commonPositiveKeywords,
            negativeKeywords = commonNegativeKeywords,
            filterMode = FilterMode.STRICT_INCOMING,
            enabled = false
        )
    )
}
