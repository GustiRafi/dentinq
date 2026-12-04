package com.gustirafi.dentiq.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val tag: String) {
    SYSTEM("system"),
    INDONESIAN("id"),
    ENGLISH("en")
}

enum class AppMode(
    val title: String,
    val shortTitle: String,
    val description: String
) {
    SINGLE_DEVICE(
        title = "1 HP (Listener + Speaker)",
        shortTitle = "Mode 1 HP",
        description = "Mendeteksi notifikasi pembayaran dan langsung membunyikan suara di HP ini."
    ),
    LISTENER_ONLY(
        title = "HP Listener (Kasir)",
        shortTitle = "Listener",
        description = "Mendeteksi notifikasi pembayaran di HP ini lalu mengirim sinyal terenkripsi ke HP Speaker."
    ),
    SPEAKER_ONLY(
        title = "HP Speaker (Penerima)",
        shortTitle = "Speaker",
        description = "Menerima sinyal pembayaran dari HP Listener via internet dan membunyikan suara tanpa perlu baca notifikasi."
    )
}

enum class MerchantCategory(val label: String) {
    EWALLET("E-Wallet"),
    BANK("Bank & QRIS"),
    CUSTOM("Aplikasi Kustom")
}

enum class FilterMode(val label: String, val description: String) {
    STRICT_INCOMING(
        label = "Pembayaran Masuk Ketat",
        description = "Harus cocok kata kunci pembayaran masuk, tidak mengandung kata promo/keluar, dan ada nominal."
    ),
    AMOUNT_ONLY(
        label = "Semua Nominal (Abaikan Promo)",
        description = "Membaca notifikasi apa pun yang memiliki nominal uang dan tidak mengandung kata negatif."
    ),
    ALL_NOTIFICATIONS(
        label = "Semua Notifikasi App",
        description = "Membaca seluruh notifikasi dari aplikasi ini (cocok untuk app kasir khusus)."
    )
}

data class MerchantRule(
    val id: String,
    val displayName: String,
    val category: MerchantCategory,
    val packageNames: List<String>,
    val positiveKeywords: List<String>,
    val negativeKeywords: List<String>,
    val amountRegexPatterns: List<String> = DEFAULT_AMOUNT_PATTERNS,
    val filterMode: FilterMode = FilterMode.STRICT_INCOMING,
    val enabled: Boolean = false,
    val isCustom: Boolean = false,
    val customSpeechTemplate: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("displayName", displayName)
        put("category", category.name)
        put("packageNames", JSONArray(packageNames))
        put("positiveKeywords", JSONArray(positiveKeywords))
        put("negativeKeywords", JSONArray(negativeKeywords))
        put("amountRegexPatterns", JSONArray(amountRegexPatterns))
        put("filterMode", filterMode.name)
        put("enabled", enabled)
        put("isCustom", isCustom)
        put("customSpeechTemplate", customSpeechTemplate ?: JSONObject.NULL)
    }

    companion object {
        val DEFAULT_AMOUNT_PATTERNS = listOf(
            """(?i)(?:rp|idr)\.?\s*([0-9][0-9.,]*)""",
            """(?i)sebesar\s+(?:rp\.?\s*)?([0-9][0-9.,]*)"""
        )

        fun fromJson(obj: JSONObject): MerchantRule = MerchantRule(
            id = obj.getString("id"),
            displayName = obj.getString("displayName"),
            category = MerchantCategory.entries.find { it.name == obj.optString("category") }
                ?: MerchantCategory.CUSTOM,
            packageNames = obj.optJSONArray("packageNames").toStringList(),
            positiveKeywords = obj.optJSONArray("positiveKeywords").toStringList(),
            negativeKeywords = obj.optJSONArray("negativeKeywords").toStringList(),
            amountRegexPatterns = obj.optJSONArray("amountRegexPatterns")
                .toStringList()
                .ifEmpty { DEFAULT_AMOUNT_PATTERNS },
            filterMode = FilterMode.entries.find { it.name == obj.optString("filterMode") }
                ?: FilterMode.STRICT_INCOMING,
            enabled = obj.optBoolean("enabled", false),
            isCustom = obj.optBoolean("isCustom", false),
            customSpeechTemplate = obj.optString("customSpeechTemplate", "")
                .takeIf { it.isNotBlank() && it != "null" }
        )
    }
}

enum class DeliveryStatus(val label: String) {
    LOCAL_ONLY("Lokal"),
    PENDING("Mengirim..."),
    SENT("Terkirim ke Speaker"),
    FAILED("Gagal Kirim"),
    RECEIVED_REMOTE("Dari HP Listener")
}

data class PaymentEvent(
    val eventId: String = UUID.randomUUID().toString(),
    val merchantId: String,
    val merchantName: String,
    val packageName: String,
    val amount: Long?,
    val formattedAmount: String,
    val rawTitle: String,
    val rawText: String,
    val timestamp: Long,
    val sourceDeviceName: String = "",
    val senderName: String = "",
    val deliveryStatus: DeliveryStatus = DeliveryStatus.LOCAL_ONLY,
    val isSimulation: Boolean = false,
    val branchName: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("eventId", eventId)
        put("merchantId", merchantId)
        put("merchantName", merchantName)
        put("packageName", packageName)
        if (amount != null) put("amount", amount) else put("amount", JSONObject.NULL)
        put("formattedAmount", formattedAmount)
        put("rawTitle", rawTitle)
        put("rawText", rawText)
        put("timestamp", timestamp)
        put("sourceDeviceName", sourceDeviceName)
        put("senderName", senderName)
        put("deliveryStatus", deliveryStatus.name)
        put("isSimulation", isSimulation)
        if (branchName.isNotBlank()) put("branchName", branchName)
    }

    companion object {
        fun fromJson(obj: JSONObject): PaymentEvent = PaymentEvent(
            eventId = obj.optString("eventId", UUID.randomUUID().toString()),
            merchantId = obj.optString("merchantId", "unknown"),
            merchantName = obj.optString("merchantName", "Pembayaran"),
            packageName = obj.optString("packageName", ""),
            amount = if (obj.isNull("amount")) null else obj.optLong("amount"),
            formattedAmount = obj.optString("formattedAmount", ""),
            rawTitle = obj.optString("rawTitle", ""),
            rawText = obj.optString("rawText", ""),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            sourceDeviceName = obj.optString("sourceDeviceName", ""),
            senderName = obj.optString("senderName", ""),
            deliveryStatus = DeliveryStatus.entries.find { it.name == obj.optString("deliveryStatus") }
                ?: DeliveryStatus.LOCAL_ONLY,
            isSimulation = obj.optBoolean("isSimulation", false),
            branchName = obj.optString("branchName", "")
        )
    }
}

data class BranchChannel(
    val id: String = "br_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val roomId: String,
    val pin: String,
    val keywords: List<String> = emptyList(),
    val merchantRuleIds: List<String> = emptyList(),
    val enabled: Boolean = true
) {
    val isPaired: Boolean get() = roomId.isNotBlank() && pin.isNotBlank()
    val pairingCode: String get() = if (isPaired) "$roomId:$pin" else ""

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("roomId", roomId)
        put("pin", pin)
        put("keywords", JSONArray(keywords))
        put("merchantRuleIds", JSONArray(merchantRuleIds))
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(obj: JSONObject): BranchChannel = BranchChannel(
            id = obj.optString("id", "br_${UUID.randomUUID().toString().take(8)}"),
            name = obj.optString("name", "Cabang").ifBlank { "Cabang" },
            roomId = obj.optString("roomId", ""),
            pin = obj.optString("pin", ""),
            keywords = obj.optJSONArray("keywords").toStringList(),
            merchantRuleIds = obj.optJSONArray("merchantRuleIds").toStringList(),
            enabled = obj.optBoolean("enabled", true)
        )
    }
}

object BranchRouter {
    fun resolveTargetBranches(
        event: PaymentEvent,
        branches: List<BranchChannel>
    ): List<BranchChannel> {
        val active = branches.filter { it.enabled && it.isPaired }
        if (active.isEmpty()) return emptyList()
        val haystack = "${event.rawTitle} ${event.rawText} ${event.merchantName} ${event.senderName}".lowercase()
        return active.filter { branch ->
            val kwMatch = branch.keywords.any { kw ->
                val clean = kw.trim().lowercase()
                clean.isNotBlank() && haystack.contains(clean)
            }
            val appMatch = event.merchantId in branch.merchantRuleIds
            kwMatch || appMatch
        }
    }
}

data class RelayConfig(
    val roomId: String = "",
    val pin: String = "",
    val deviceName: String = "",
    val useCustomBroker: Boolean = false,
    val brokerHost: String = DEFAULT_BROKER_HOST,
    val brokerPort: Int = DEFAULT_BROKER_PORT,
    val useTls: Boolean = true,
    val username: String = "",
    val password: String = "",
    val playLocalSoundInListenerMode: Boolean = false
) {
    val isPaired: Boolean get() = roomId.isNotBlank() && pin.isNotBlank()
    val pairingCode: String get() = if (isPaired) "$roomId:$pin" else ""

    fun brokerUri(): String {
        val scheme = if (useTls) "ssl" else "tcp"
        val host = if (useCustomBroker && brokerHost.isNotBlank()) brokerHost.trim() else DEFAULT_BROKER_HOST
        val port = if (useCustomBroker && brokerPort > 0) brokerPort else DEFAULT_BROKER_PORT
        return "$scheme://$host:$port"
    }

    companion object {
        const val DEFAULT_BROKER_HOST = "broker.emqx.io"
        const val DEFAULT_BROKER_PORT = 8883
    }
}

enum class ChimeSoundOption(
    val id: String,
    val label: String,
    val description: String
) {
    CLASSIC("classic", "Bel Klasik", "Dua nada kasir jernih"),
    MODERN("modern", "Fintech Modern", "Arpeggio tiga nada halus"),
    COIN("coin", "Koin Masuk", "Ting koin renyah"),
    SOFT("soft", "Minimalis Lembut", "Satu nada hangat"),
    ALERT("alert", "Toko Ramai", "Nada ganda lebih tegas"),
    CUSTOM("custom", "Audio Kustom", "Pilih file MP3/WAV sendiri")
}

data class TtsVoiceOption(
    val name: String,
    val displayName: String,
    val localeLabel: String,
    val requiresNetwork: Boolean
)

data class AudioConfig(
    val chimeEnabled: Boolean = true,
    val chimeSound: ChimeSoundOption = ChimeSoundOption.CLASSIC,
    val customChimeUri: String? = null,
    val ttsEnabled: Boolean = true,
    val selectedVoiceName: String? = null,
    val speechTemplate: String = DEFAULT_TEMPLATE,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val overrideVolume: Boolean = false,
    val targetVolumePercent: Int = 85,
    val pauseOtherMedia: Boolean = true,
    val repeatCount: Int = 1,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 0,
    val quietEndHour: Int = 6,
    val quietEndMinute: Int = 0,
    val quietDaysOfWeek: Set<Int> = emptySet()
) {
    companion object {
        const val DEFAULT_TEMPLATE = "Pembayaran {merchant} sebesar {amount} telah diterima"

        val SPEECH_PRESETS = listOf(
            "Formal" to "Pembayaran {merchant} sebesar {amount} telah diterima",
            "Singkat" to "{merchant}, {amount}",
            "Ramah" to "Terima kasih, pembayaran {merchant} {amount} masuk",
            "Nominal Saja" to "Uang masuk {amount}",
            "Dengan Pengirim" to "Pembayaran {merchant} sebesar {amount} dari {sender} telah diterima"
        )
    }
}

data class FilterConfig(
    val minAmountRupiah: Long = 0L,
    val dedupWindowSeconds: Int = 5,
    val ignoreOngoingNotifications: Boolean = true
)

sealed interface RelayConnectionState {
    data object Disconnected : RelayConnectionState
    data object Connecting : RelayConnectionState
    data object Connected : RelayConnectionState
    data class Error(val message: String) : RelayConnectionState
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList(length()) {
        for (i in 0 until length()) {
            val s = optString(i)
            if (s.isNotBlank()) add(s)
        }
    }
}
