package com.gustirafi.dentiq.parser

import com.gustirafi.dentiq.data.FilterConfig
import com.gustirafi.dentiq.data.FilterMode
import com.gustirafi.dentiq.data.MerchantRule
import com.gustirafi.dentiq.data.PaymentEvent
import java.text.NumberFormat
import java.util.Locale

sealed interface ParseResult {
    data class Matched(val event: PaymentEvent, val rule: MerchantRule) : ParseResult
    data class Ignored(val reason: String) : ParseResult
}

class PaymentNotificationParser {

    private val recentKeys = LinkedHashMap<String, Long>()
    private val dedupLock = Any()

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String?,
        subText: String?,
        isOngoing: Boolean,
        timestamp: Long,
        rules: List<MerchantRule>,
        filterConfig: FilterConfig,
        sourceDeviceName: String = ""
    ): ParseResult {
        val preview = parseInternal(
            packageName = packageName,
            title = title,
            text = text,
            bigText = bigText,
            subText = subText,
            isOngoing = isOngoing,
            timestamp = timestamp,
            rules = rules,
            filterConfig = filterConfig,
            sourceDeviceName = sourceDeviceName
        )

        if (preview is ParseResult.Matched && filterConfig.dedupWindowSeconds > 0) {
            val dedupKey = "${packageName.lowercase()}|${preview.event.amount}|${normalizeForDedup(preview.event.rawText)}"
            val windowMs = filterConfig.dedupWindowSeconds * 1000L
            synchronized(dedupLock) {
                val iterator = recentKeys.entries.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    if (timestamp - entry.value > windowMs) {
                        iterator.remove()
                    }
                }
                val lastSeen = recentKeys[dedupKey]
                if (lastSeen != null && (timestamp - lastSeen) in 0..windowMs) {
                    return ParseResult.Ignored("Duplikat dalam ${filterConfig.dedupWindowSeconds} detik")
                }
                recentKeys[dedupKey] = timestamp
            }
        }
        return preview
    }

    fun previewParse(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String? = null,
        subText: String? = null,
        isOngoing: Boolean = false,
        timestamp: Long = System.currentTimeMillis(),
        rules: List<MerchantRule>,
        filterConfig: FilterConfig = FilterConfig()
    ): ParseResult = parseInternal(
        packageName = packageName,
        title = title,
        text = text,
        bigText = bigText,
        subText = subText,
        isOngoing = isOngoing,
        timestamp = timestamp,
        rules = rules,
        filterConfig = filterConfig,
        sourceDeviceName = ""
    )

    private fun parseInternal(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String?,
        subText: String?,
        isOngoing: Boolean,
        timestamp: Long,
        rules: List<MerchantRule>,
        filterConfig: FilterConfig,
        sourceDeviceName: String
    ): ParseResult {
        if (filterConfig.ignoreOngoingNotifications && isOngoing) {
            return ParseResult.Ignored("Notifikasi ongoing diabaikan")
        }

        val matchingRule = rules.firstOrNull { rule ->
            rule.enabled && rule.packageNames.any { it.equals(packageName, ignoreCase = true) }
        } ?: return ParseResult.Ignored("Aplikasi $packageName tidak dipantau")

        val bodyParts = listOfNotNull(
            title?.trim()?.takeIf { it.isNotEmpty() },
            bigText?.trim()?.takeIf { it.isNotEmpty() },
            text?.trim()?.takeIf { it.isNotEmpty() && it != bigText?.trim() },
            subText?.trim()?.takeIf { it.isNotEmpty() }
        )
        if (bodyParts.isEmpty()) {
            return ParseResult.Ignored("Isi notifikasi kosong")
        }

        val combined = bodyParts.joinToString(" ")
        val lower = combined.lowercase(Locale.ROOT)

        if (matchingRule.filterMode != FilterMode.ALL_NOTIFICATIONS) {
            val matchedNegative = matchingRule.negativeKeywords.firstOrNull { kw ->
                kw.isNotBlank() && lower.contains(kw.lowercase(Locale.ROOT))
            }
            if (matchedNegative != null) {
                return ParseResult.Ignored("Mengandung kata negatif: '$matchedNegative'")
            }
        }

        if (matchingRule.filterMode == FilterMode.STRICT_INCOMING) {
            val hasPositive = matchingRule.positiveKeywords.any { kw ->
                kw.isNotBlank() && lower.contains(kw.lowercase(Locale.ROOT))
            }
            if (!hasPositive) {
                return ParseResult.Ignored("Tidak cocok kata kunci pembayaran masuk")
            }
        }

        val amount = extractAmount(combined, matchingRule.amountRegexPatterns)
        if (matchingRule.filterMode != FilterMode.ALL_NOTIFICATIONS && amount == null) {
            return ParseResult.Ignored("Nominal pembayaran tidak ditemukan")
        }

        if (amount != null && amount < filterConfig.minAmountRupiah) {
            return ParseResult.Ignored("Nominal di bawah batas minimum (Rp ${filterConfig.minAmountRupiah})")
        }

        val formattedAmount = amount?.let { formatRupiah(it) } ?: ""
        val displayTitle = title?.trim().orEmpty()
        val displayBody = (bigText?.trim()?.takeIf { it.isNotEmpty() } ?: text?.trim()).orEmpty()
        val senderName = extractSender(combined)

        return ParseResult.Matched(
            event = PaymentEvent(
                merchantId = matchingRule.id,
                merchantName = matchingRule.displayName,
                packageName = packageName,
                amount = amount,
                formattedAmount = formattedAmount,
                rawTitle = displayTitle,
                rawText = displayBody,
                timestamp = timestamp,
                sourceDeviceName = sourceDeviceName,
                senderName = senderName
            ),
            rule = matchingRule
        )
    }

    private fun extractAmount(text: String, patterns: List<String>): Long? {
        for (pattern in patterns) {
            val regex = runCatching { Regex(pattern) }.getOrNull() ?: continue
            val match = regex.find(text) ?: continue
            val rawGroup = match.groupValues.getOrNull(1) ?: continue
            val parsed = parseIndonesianAmount(rawGroup)
            if (parsed != null && parsed > 0L) {
                return parsed
            }
        }
        return extractShorthandAmount(text)
    }

    private fun normalizeForDedup(text: String): String =
        text.lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ").trim()

    companion object {
        private val SHORTHAND_AMOUNT_REGEX = Regex(
            """(?i)(?:rp\.?\s*|idr\.?\s*)?([0-9]+(?:[.,][0-9]{1,2})?)\s*(rb|ribu|k|jt|juta)\b"""
        )

        private val SENDER_REGEX = Regex(
            """(?i)\b(?:dari|from|oleh)\s+([A-Za-z][A-Za-z0-9 .'-]{1,40})"""
        )

        private val SENDER_STOP_REGEX = Regex(
            """(?i)\s+(?:sebesar|senilai|via|melalui|ke|pada|berhasil|telah|rp\.?|idr|qris|dengan|untuk|di|sudah)\b.*$"""
        )

        fun extractShorthandAmount(text: String): Long? {
            val match = SHORTHAND_AMOUNT_REGEX.find(text) ?: return null
            val numStr = match.groupValues.getOrNull(1)?.replace(',', '.') ?: return null
            val unit = match.groupValues.getOrNull(2)?.lowercase(Locale.ROOT) ?: return null
            val base = numStr.toDoubleOrNull() ?: return null
            val multiplier = when (unit) {
                "rb", "ribu", "k" -> 1_000.0
                "jt", "juta" -> 1_000_000.0
                else -> return null
            }
            val result = (base * multiplier).toLong()
            return result.takeIf { it > 0L }
        }

        fun extractSender(text: String): String {
            val match = SENDER_REGEX.find(text) ?: return ""
            val raw = match.groupValues.getOrNull(1)?.trim() ?: return ""
            val cleaned = raw
                .replace(SENDER_STOP_REGEX, "")
                .trim(' ', '.', ',', '-', ':', ';', '!', '?')
                .take(35)
                .trim()
            return if (cleaned.length >= 2) cleaned else ""
        }

        fun parseIndonesianAmount(raw: String): Long? {
            var s = raw.trim().trimEnd('.', ',')
            if (s.isEmpty()) return null

            // Strip trailing 2-digit decimal fraction such as ",00" or ".00"
            s = when {
                s.matches(Regex(""".*,[0-9]{2}$""")) -> s.dropLast(3)
                s.matches(Regex(""".*\.[0-9]{2}$""")) && s.contains(',') -> s.dropLast(3)
                else -> s
            }

            val digitsOnly = s.replace(".", "").replace(",", "").trim()
            return digitsOnly.toLongOrNull()
        }

        fun formatRupiah(amount: Long): String {
            val nf = NumberFormat.getNumberInstance(Locale("id", "ID"))
            return "Rp ${nf.format(amount)}"
        }
    }
}
