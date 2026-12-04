package com.gustirafi.dentiq.audio

object IndonesianNumberFormatter {

    private val basic = arrayOf(
        "", "satu", "dua", "tiga", "empat", "lima",
        "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"
    )

    fun toWords(number: Long): String {
        if (number == 0L) return "nol"
        if (number < 0L) return "minus ${toWords(-number)}"
        return convertPositive(number).trim().replace(Regex("""\s+"""), " ")
    }

    fun formatCurrencySpeech(amount: Long): String = "${toWords(amount)} rupiah"

    fun formatSpokenMerchant(merchantName: String): String {
        val beforeSlash = merchantName.substringBefore("/").trim()
        val stripped = beforeSlash
            .replace(Regex("""(?i)\s+(?:merchant|kasir|bisnis|business|partner|mobile)\b"""), "")
            .trim()
        return stripped.ifBlank { beforeSlash.ifBlank { "QRIS" } }
    }

    fun buildAnnouncementText(
        template: String,
        merchantName: String,
        amount: Long?,
        fallbackBody: String = "",
        senderName: String = ""
    ): String {
        val cleanMerchant = formatSpokenMerchant(merchantName)
        val cleanSender = senderName.trim()
        return if (amount != null && amount > 0L) {
            var text = template
                .replace("{merchant}", cleanMerchant)
                .replace("{amount}", formatCurrencySpeech(amount))
            text = if (cleanSender.isNotEmpty()) {
                text.replace("{sender}", cleanSender)
            } else {
                text
                    .replace(Regex("""(?i)\b(?:dari|from|oleh)\s*\{sender\}"""), "")
                    .replace("{sender}", "")
            }
            text.replace(Regex("""\s+"""), " ").trim()
        } else {
            val detail = fallbackBody.trim().take(120)
            if (detail.isNotEmpty()) {
                "Notifikasi $cleanMerchant. $detail"
            } else {
                "Pembayaran $cleanMerchant telah diterima"
            }
        }
    }

    private fun convertPositive(n: Long): String = when {
        n < 12 -> basic[n.toInt()]
        n < 20 -> "${convertPositive(n - 10)} belas"
        n < 100 -> "${convertPositive(n / 10)} puluh ${convertPositive(n % 10)}"
        n < 200 -> "seratus ${convertPositive(n - 100)}"
        n < 1000 -> "${convertPositive(n / 100)} ratus ${convertPositive(n % 100)}"
        n < 2000 -> "seribu ${convertPositive(n - 1000)}"
        n < 1_000_000 -> "${convertPositive(n / 1000)} ribu ${convertPositive(n % 1000)}"
        n < 1_000_000_000 -> "${convertPositive(n / 1_000_000)} juta ${convertPositive(n % 1_000_000)}"
        n < 1_000_000_000_000 -> "${convertPositive(n / 1_000_000_000)} miliar ${convertPositive(n % 1_000_000_000)}"
        else -> "${convertPositive(n / 1_000_000_000_000)} triliun ${convertPositive(n % 1_000_000_000_000)}"
    }
}
