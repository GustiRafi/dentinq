package com.gustirafi.dentiq.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val appMode: AppMode,
    val themeMode: ThemeMode,
    val appLanguage: AppLanguage,
    val onboardingCompleted: Boolean,
    val merchantRules: List<MerchantRule>,
    val relayConfig: RelayConfig,
    val audioConfig: AudioConfig,
    val filterConfig: FilterConfig,
    val historyEvents: List<PaymentEvent>,
    val branchChannels: List<BranchChannel> = emptyList()
)

data class RestoreResult(
    val merchantCount: Int,
    val addedHistoryCount: Int,
    val totalBackupHistoryCount: Int
)

object AppBackupManager {

    const val SCHEMA_VERSION = 1

    fun createBackupBytes(
        prefs: AppPreferencesRepository,
        history: TransactionHistoryStore
    ): ByteArray {
        val payload = BackupPayload(
            schemaVersion = SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            appMode = prefs.appMode.value,
            themeMode = prefs.themeMode.value,
            appLanguage = prefs.appLanguage.value,
            onboardingCompleted = prefs.onboardingCompleted.value,
            merchantRules = prefs.merchantRules.value,
            relayConfig = prefs.relayConfig.value,
            audioConfig = prefs.audioConfig.value,
            filterConfig = prefs.filterConfig.value,
            historyEvents = history.events.value,
            branchChannels = prefs.branchChannels.value
        )
        return encodeBackupBytes(payload)
    }

    fun encodeBackupBytes(payload: BackupPayload): ByteArray {
        val root = JSONObject().apply {
            put("schemaVersion", payload.schemaVersion)
            put("exportedAt", payload.exportedAt)
            put("appMode", payload.appMode.name)
            put("themeMode", payload.themeMode.name)
            put("appLanguage", payload.appLanguage.tag)
            put("onboardingCompleted", payload.onboardingCompleted)
            put("merchantRules", JSONArray().apply { payload.merchantRules.forEach { put(it.toJson()) } })
            put("relayConfig", relayConfigToJson(payload.relayConfig))
            put("audioConfig", audioConfigToJson(payload.audioConfig))
            put("filterConfig", filterConfigToJson(payload.filterConfig))
            put("historyEvents", JSONArray().apply { payload.historyEvents.forEach { put(it.toJson()) } })
            put("branchChannels", JSONArray().apply { payload.branchChannels.forEach { put(it.toJson()) } })
        }
        val rawBytes = root.toString().toByteArray(StandardCharsets.UTF_8)
        return ByteArrayOutputStream().use { bos ->
            GZIPOutputStream(bos).use { gos -> gos.write(rawBytes) }
            bos.toByteArray()
        }
    }

    fun parseBackupBytes(bytes: ByteArray): Result<BackupPayload> = runCatching {
        require(bytes.isNotEmpty()) { "Empty backup file" }
        val jsonText = if (isGzip(bytes)) {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { gis ->
                gis.readBytes().toString(StandardCharsets.UTF_8)
            }
        } else {
            bytes.toString(StandardCharsets.UTF_8)
        }
        val root = JSONObject(jsonText)
        val version = root.optInt("schemaVersion", -1)
        require(version == SCHEMA_VERSION) { "Unsupported backup version: $version" }

        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())
        val appMode = AppMode.entries.find { it.name == root.optString("appMode") }
            ?: AppMode.SINGLE_DEVICE
        val themeMode = ThemeMode.entries.find { it.name == root.optString("themeMode") }
            ?: ThemeMode.SYSTEM
        val langTag = root.optString("appLanguage", AppLanguage.SYSTEM.tag)
        val appLanguage = AppLanguage.entries.find { it.tag == langTag } ?: AppLanguage.SYSTEM
        val onboardingCompleted = root.optBoolean("onboardingCompleted", true)

        val rulesArr = root.optJSONArray("merchantRules") ?: JSONArray()
        val merchantRules = buildList(rulesArr.length()) {
            for (i in 0 until rulesArr.length()) {
                add(MerchantRule.fromJson(rulesArr.getJSONObject(i)))
            }
        }

        val relayConfig = root.optJSONObject("relayConfig")?.let(::relayConfigFromJson) ?: RelayConfig()
        val audioConfig = root.optJSONObject("audioConfig")?.let(::audioConfigFromJson) ?: AudioConfig()
        val filterConfig = root.optJSONObject("filterConfig")?.let(::filterConfigFromJson) ?: FilterConfig()

        val eventsArr = root.optJSONArray("historyEvents") ?: JSONArray()
        val historyEvents = buildList(eventsArr.length()) {
            for (i in 0 until eventsArr.length()) {
                add(PaymentEvent.fromJson(eventsArr.getJSONObject(i)))
            }
        }

        val branchesArr = root.optJSONArray("branchChannels") ?: JSONArray()
        val branchChannels = buildList(branchesArr.length()) {
            for (i in 0 until branchesArr.length()) {
                add(BranchChannel.fromJson(branchesArr.getJSONObject(i)))
            }
        }

        BackupPayload(
            schemaVersion = version,
            exportedAt = exportedAt,
            appMode = appMode,
            themeMode = themeMode,
            appLanguage = appLanguage,
            onboardingCompleted = onboardingCompleted,
            merchantRules = merchantRules,
            relayConfig = relayConfig,
            audioConfig = audioConfig,
            filterConfig = filterConfig,
            historyEvents = historyEvents,
            branchChannels = branchChannels
        )
    }

    fun restoreBackup(
        payload: BackupPayload,
        prefs: AppPreferencesRepository,
        history: TransactionHistoryStore
    ): RestoreResult {
        val merchantCount = prefs.restoreSnapshot(
            appMode = payload.appMode,
            themeMode = payload.themeMode,
            appLanguage = payload.appLanguage,
            onboardingCompleted = payload.onboardingCompleted,
            merchantRules = payload.merchantRules,
            relayConfig = payload.relayConfig,
            audioConfig = payload.audioConfig,
            filterConfig = payload.filterConfig,
            branchChannels = payload.branchChannels
        )
        val addedHistoryCount = history.mergeEvents(payload.historyEvents)
        return RestoreResult(
            merchantCount = merchantCount,
            addedHistoryCount = addedHistoryCount,
            totalBackupHistoryCount = payload.historyEvents.size
        )
    }

    private fun isGzip(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()

    private fun relayConfigToJson(c: RelayConfig): JSONObject = JSONObject().apply {
        put("roomId", c.roomId)
        put("pin", c.pin)
        put("deviceName", c.deviceName)
        put("useCustomBroker", c.useCustomBroker)
        put("brokerHost", c.brokerHost)
        put("brokerPort", c.brokerPort)
        put("useTls", c.useTls)
        put("username", c.username)
        put("password", c.password)
        put("playLocalSoundInListenerMode", c.playLocalSoundInListenerMode)
    }

    private fun relayConfigFromJson(obj: JSONObject): RelayConfig = RelayConfig(
        roomId = obj.optString("roomId", ""),
        pin = obj.optString("pin", ""),
        deviceName = obj.optString("deviceName", "Android").ifBlank { "Android" },
        useCustomBroker = obj.optBoolean("useCustomBroker", false),
        brokerHost = obj.optString("brokerHost", RelayConfig.DEFAULT_BROKER_HOST)
            .ifBlank { RelayConfig.DEFAULT_BROKER_HOST },
        brokerPort = obj.optInt("brokerPort", RelayConfig.DEFAULT_BROKER_PORT),
        useTls = obj.optBoolean("useTls", true),
        username = obj.optString("username", ""),
        password = obj.optString("password", ""),
        playLocalSoundInListenerMode = obj.optBoolean("playLocalSoundInListenerMode", false)
    )

    private fun audioConfigToJson(c: AudioConfig): JSONObject = JSONObject().apply {
        put("chimeEnabled", c.chimeEnabled)
        put("chimeSound", c.chimeSound.id)
        if (c.customChimeUri != null) put("customChimeUri", c.customChimeUri)
        put("ttsEnabled", c.ttsEnabled)
        if (c.selectedVoiceName != null) put("selectedVoiceName", c.selectedVoiceName)
        put("speechTemplate", c.speechTemplate)
        put("speechRate", c.speechRate.toDouble())
        put("pitch", c.pitch.toDouble())
        put("overrideVolume", c.overrideVolume)
        put("targetVolumePercent", c.targetVolumePercent)
        put("pauseOtherMedia", c.pauseOtherMedia)
        put("repeatCount", c.repeatCount)
        put("quietHoursEnabled", c.quietHoursEnabled)
        put("quietStartHour", c.quietStartHour)
        put("quietStartMinute", c.quietStartMinute)
        put("quietEndHour", c.quietEndHour)
        put("quietEndMinute", c.quietEndMinute)
        put("quietDaysOfWeek", JSONArray().apply { c.quietDaysOfWeek.sorted().forEach { put(it) } })
    }

    private fun audioConfigFromJson(obj: JSONObject): AudioConfig {
        val chimeId = obj.optString("chimeSound", ChimeSoundOption.CLASSIC.id)
        val chime = ChimeSoundOption.entries.find { it.id == chimeId } ?: ChimeSoundOption.CLASSIC
        return AudioConfig(
            chimeEnabled = obj.optBoolean("chimeEnabled", true),
            chimeSound = chime,
            customChimeUri = obj.optString("customChimeUri", "").takeIf { it.isNotBlank() },
            ttsEnabled = obj.optBoolean("ttsEnabled", true),
            selectedVoiceName = obj.optString("selectedVoiceName", "").takeIf { it.isNotBlank() },
            speechTemplate = obj.optString("speechTemplate", AudioConfig.DEFAULT_TEMPLATE)
                .ifBlank { AudioConfig.DEFAULT_TEMPLATE },
            speechRate = obj.optDouble("speechRate", 1.0).toFloat(),
            pitch = obj.optDouble("pitch", 1.0).toFloat(),
            overrideVolume = obj.optBoolean("overrideVolume", false),
            targetVolumePercent = obj.optInt("targetVolumePercent", 85).coerceIn(0, 100),
            pauseOtherMedia = obj.optBoolean("pauseOtherMedia", true),
            repeatCount = obj.optInt("repeatCount", 1).coerceIn(1, 2),
            quietHoursEnabled = obj.optBoolean("quietHoursEnabled", false),
            quietStartHour = obj.optInt("quietStartHour", 22).coerceIn(0, 23),
            quietStartMinute = obj.optInt("quietStartMinute", 0).coerceIn(0, 59),
            quietEndHour = obj.optInt("quietEndHour", 6).coerceIn(0, 23),
            quietEndMinute = obj.optInt("quietEndMinute", 0).coerceIn(0, 59),
            quietDaysOfWeek = obj.optJSONArray("quietDaysOfWeek")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) {
                        val day = arr.optInt(i, -1)
                        if (day in 1..7) add(day)
                    }
                }
            } ?: emptySet()
        )
    }

    private fun filterConfigToJson(c: FilterConfig): JSONObject = JSONObject().apply {
        put("minAmountRupiah", c.minAmountRupiah)
        put("dedupWindowSeconds", c.dedupWindowSeconds)
        put("ignoreOngoingNotifications", c.ignoreOngoingNotifications)
    }

    private fun filterConfigFromJson(obj: JSONObject): FilterConfig = FilterConfig(
        minAmountRupiah = obj.optLong("minAmountRupiah", 0L).coerceAtLeast(0L),
        dedupWindowSeconds = obj.optInt("dedupWindowSeconds", 5).coerceAtLeast(0),
        ignoreOngoingNotifications = obj.optBoolean("ignoreOngoingNotifications", true)
    )
}
