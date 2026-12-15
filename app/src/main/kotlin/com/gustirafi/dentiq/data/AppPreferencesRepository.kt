package com.gustirafi.dentiq.data

import android.content.Context
import android.os.Build
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.parser.MerchantCatalog
import com.gustirafi.dentiq.ui.i18n.withAppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.security.SecureRandom
import java.util.UUID

class AppPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    private val _appMode = MutableStateFlow(loadAppMode())
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _merchantRules = MutableStateFlow(loadMerchantRules())
    val merchantRules: StateFlow<List<MerchantRule>> = _merchantRules.asStateFlow()

    private val _relayConfig = MutableStateFlow(loadRelayConfig())
    val relayConfig: StateFlow<RelayConfig> = _relayConfig.asStateFlow()

    private val _audioConfig = MutableStateFlow(loadAudioConfig())
    val audioConfig: StateFlow<AudioConfig> = _audioConfig.asStateFlow()

    private val _filterConfig = MutableStateFlow(loadFilterConfig())
    val filterConfig: StateFlow<FilterConfig> = _filterConfig.asStateFlow()

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(loadAppLanguage())
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false))
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    private val _branchChannels = MutableStateFlow(loadBranchChannels())
    val branchChannels: StateFlow<List<BranchChannel>> = _branchChannels.asStateFlow()

    fun addBranchChannel(
        name: String,
        keywords: List<String>,
        merchantRuleIds: List<String>
    ): BranchChannel {
        val (roomId, pin) = createRandomPairing()
        val branch = BranchChannel(
            name = name.trim().ifBlank { "Cabang ${_branchChannels.value.size + 1}" },
            roomId = roomId,
            pin = pin,
            keywords = keywords.map { it.trim() }.filter { it.isNotBlank() },
            merchantRuleIds = merchantRuleIds.distinct(),
            enabled = true
        )
        saveBranchChannels(_branchChannels.value + branch)
        return branch
    }

    fun updateBranchChannel(updated: BranchChannel) {
        val next = _branchChannels.value.map { if (it.id == updated.id) updated else it }
        saveBranchChannels(next)
    }

    fun regenerateBranchPairing(branchId: String): Pair<BranchChannel, BranchChannel>? {
        val old = _branchChannels.value.find { it.id == branchId } ?: return null
        val (roomId, pin) = createRandomPairing()
        val updated = old.copy(roomId = roomId, pin = pin)
        saveBranchChannels(_branchChannels.value.map { if (it.id == branchId) updated else it })
        return old to updated
    }

    fun removeBranchChannel(branchId: String): BranchChannel? {
        val removed = _branchChannels.value.find { it.id == branchId } ?: return null
        saveBranchChannels(_branchChannels.value.filterNot { it.id == branchId })
        return removed
    }

    private fun saveBranchChannels(list: List<BranchChannel>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_BRANCH_CHANNELS, arr.toString()).apply()
        _branchChannels.value = list
    }

    private fun loadBranchChannels(): List<BranchChannel> {
        val raw = prefs.getString(KEY_BRANCH_CHANNELS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(BranchChannel.fromJson(arr.getJSONObject(i)))
                }
            }
        }.getOrElse { emptyList() }
    }

    fun setOnboardingCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
        _onboardingCompleted.value = completed
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setAppLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_APP_LANGUAGE, language.tag).apply()
        _appLanguage.value = language
    }

    fun setAppMode(mode: AppMode) {
        val previous = _appMode.value
        if (mode == AppMode.LISTENER_ONLY && !_relayConfig.value.isPaired) {
            generateNewPairing()
        } else if (mode == AppMode.SPEAKER_ONLY && previous != AppMode.SPEAKER_ONLY) {
            saveRelayConfig(_relayConfig.value.copy(roomId = "", pin = ""))
        }
        prefs.edit().putString(KEY_APP_MODE, mode.name).apply()
        _appMode.value = mode
    }

    fun toggleMerchant(ruleId: String, enabled: Boolean) {
        val updated = _merchantRules.value.map {
            if (it.id == ruleId) it.copy(enabled = enabled) else it
        }
        saveMerchantRules(updated)
    }

    fun updateMerchantRule(updatedRule: MerchantRule) {
        val exists = _merchantRules.value.any { it.id == updatedRule.id }
        val updated = if (exists) {
            _merchantRules.value.map { if (it.id == updatedRule.id) updatedRule else it }
        } else {
            _merchantRules.value + updatedRule
        }
        saveMerchantRules(updated)
    }

    fun addCustomAppRule(
        displayName: String,
        packageName: String,
        filterMode: FilterMode = FilterMode.STRICT_INCOMING
    ): MerchantRule {
        val existingByPkg = _merchantRules.value.find { packageName in it.packageNames }
        if (existingByPkg != null) {
            val enabledRule = existingByPkg.copy(enabled = true)
            updateMerchantRule(enabledRule)
            return enabledRule
        }

        val rule = MerchantRule(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            displayName = displayName,
            category = MerchantCategory.CUSTOM,
            packageNames = listOf(packageName),
            positiveKeywords = MerchantCatalog.commonPositiveKeywords,
            negativeKeywords = MerchantCatalog.commonNegativeKeywords,
            filterMode = filterMode,
            enabled = true,
            isCustom = true
        )
        saveMerchantRules(_merchantRules.value + rule)
        return rule
    }

    fun removeCustomRule(ruleId: String) {
        val updated = _merchantRules.value.filterNot { it.id == ruleId && it.isCustom }
        saveMerchantRules(updated)
    }

    fun updateRelayConfig(transform: (RelayConfig) -> RelayConfig) {
        val updated = transform(_relayConfig.value)
        saveRelayConfig(updated)
    }

    fun generateNewPairing(): RelayConfig {
        val (roomId, pin) = createRandomPairing()
        val updated = _relayConfig.value.copy(roomId = roomId, pin = pin)
        saveRelayConfig(updated)
        return updated
    }

    fun clearPairing() {
        if (!_relayConfig.value.isPaired) return
        saveRelayConfig(_relayConfig.value.copy(roomId = "", pin = ""))
    }

    private fun createRandomPairing(): Pair<String, String> {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val roomSuffix = buildString(6) {
            repeat(6) { append(chars[secureRandom.nextInt(chars.length)]) }
        }
        val pin = buildString(8) {
            repeat(8) { append(secureRandom.nextInt(10)) }
        }
        return "PS-$roomSuffix" to pin
    }

    fun applyPairingCode(rawCode: String): Result<RelayConfig> {
        val localized = appContext.withAppLanguage(_appLanguage.value)
        return when (val parsed = PairingCodeParser.parse(rawCode)) {
            PairingCodeParseResult.InvalidFormat ->
                Result.failure(IllegalArgumentException(localized.getString(R.string.pairing_error_format)))
            PairingCodeParseResult.TooShort ->
                Result.failure(IllegalArgumentException(localized.getString(R.string.pairing_error_short)))
            is PairingCodeParseResult.Valid -> {
                val updated = _relayConfig.value.copy(roomId = parsed.roomId, pin = parsed.pin)
                saveRelayConfig(updated)
                Result.success(updated)
            }
        }
    }

    fun updateAudioConfig(transform: (AudioConfig) -> AudioConfig) {
        val updated = transform(_audioConfig.value)
        prefs.edit()
            .putBoolean(KEY_CHIME_ENABLED, updated.chimeEnabled)
            .putString(KEY_CHIME_SOUND, updated.chimeSound.id)
            .putString(KEY_CUSTOM_CHIME_URI, updated.customChimeUri)
            .putBoolean(KEY_TTS_ENABLED, updated.ttsEnabled)
            .putString(KEY_SELECTED_VOICE, updated.selectedVoiceName)
            .putString(KEY_SPEECH_TEMPLATE, updated.speechTemplate)
            .putFloat(KEY_SPEECH_RATE, updated.speechRate)
            .putFloat(KEY_PITCH, updated.pitch)
            .putBoolean(KEY_OVERRIDE_VOLUME, updated.overrideVolume)
            .putInt(KEY_TARGET_VOLUME, updated.targetVolumePercent)
            .putBoolean(KEY_PAUSE_OTHER_MEDIA, updated.pauseOtherMedia)
            .putInt(KEY_REPEAT_COUNT, updated.repeatCount.coerceIn(1, 2))
            .putBoolean(KEY_QUIET_HOURS_ENABLED, updated.quietHoursEnabled)
            .putInt(KEY_QUIET_START_HOUR, updated.quietStartHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_START_MIN, updated.quietStartMinute.coerceIn(0, 59))
            .putInt(KEY_QUIET_END_HOUR, updated.quietEndHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_END_MIN, updated.quietEndMinute.coerceIn(0, 59))
            .putString(KEY_QUIET_DAYS, updated.quietDaysOfWeek.sorted().joinToString(","))
            .apply()
        _audioConfig.value = updated
    }

    fun updateFilterConfig(transform: (FilterConfig) -> FilterConfig) {
        val updated = transform(_filterConfig.value)
        prefs.edit()
            .putLong(KEY_MIN_AMOUNT, updated.minAmountRupiah)
            .putInt(KEY_DEDUP_SECONDS, updated.dedupWindowSeconds)
            .putBoolean(KEY_IGNORE_ONGOING, updated.ignoreOngoingNotifications)
            .apply()
        _filterConfig.value = updated
    }

    fun restoreSnapshot(
        appMode: AppMode,
        themeMode: ThemeMode,
        appLanguage: AppLanguage,
        onboardingCompleted: Boolean,
        merchantRules: List<MerchantRule>,
        relayConfig: RelayConfig,
        audioConfig: AudioConfig,
        filterConfig: FilterConfig,
        branchChannels: List<BranchChannel> = emptyList()
    ): Int {
        val defaults = MerchantCatalog.defaultRules()
        val restoredById = merchantRules.associateBy { it.id }
        val mergedDefaults = defaults.map { def -> restoredById[def.id] ?: def }
        val customRules = merchantRules.filter { it.isCustom && defaults.none { d -> d.id == it.id } }
        val finalRules = mergedDefaults + customRules

        val rulesArray = JSONArray().apply { finalRules.forEach { put(it.toJson()) } }
        val branchesArray = JSONArray().apply { branchChannels.forEach { put(it.toJson()) } }

        prefs.edit()
            .putString(KEY_APP_MODE, appMode.name)
            .putString(KEY_THEME_MODE, themeMode.name)
            .putString(KEY_APP_LANGUAGE, appLanguage.tag)
            .putBoolean(KEY_ONBOARDING_COMPLETED, onboardingCompleted)
            .putString(KEY_MERCHANT_RULES, rulesArray.toString())
            .putString(KEY_BRANCH_CHANNELS, branchesArray.toString())
            .putString(KEY_ROOM_ID, relayConfig.roomId)
            .putString(KEY_PIN, relayConfig.pin)
            .putString(KEY_DEVICE_NAME, relayConfig.deviceName)
            .putBoolean(KEY_USE_CUSTOM_BROKER, relayConfig.useCustomBroker)
            .putString(KEY_BROKER_HOST, relayConfig.brokerHost)
            .putInt(KEY_BROKER_PORT, relayConfig.brokerPort)
            .putBoolean(KEY_USE_TLS, relayConfig.useTls)
            .putString(KEY_BROKER_USER, relayConfig.username)
            .putString(KEY_BROKER_PASS, relayConfig.password)
            .putBoolean(KEY_LOCAL_SOUND_LISTENER, relayConfig.playLocalSoundInListenerMode)
            .putBoolean(KEY_CHIME_ENABLED, audioConfig.chimeEnabled)
            .putString(KEY_CHIME_SOUND, audioConfig.chimeSound.id)
            .putString(KEY_CUSTOM_CHIME_URI, audioConfig.customChimeUri)
            .putBoolean(KEY_TTS_ENABLED, audioConfig.ttsEnabled)
            .putString(KEY_SELECTED_VOICE, audioConfig.selectedVoiceName)
            .putString(KEY_SPEECH_TEMPLATE, audioConfig.speechTemplate)
            .putFloat(KEY_SPEECH_RATE, audioConfig.speechRate)
            .putFloat(KEY_PITCH, audioConfig.pitch)
            .putBoolean(KEY_OVERRIDE_VOLUME, audioConfig.overrideVolume)
            .putInt(KEY_TARGET_VOLUME, audioConfig.targetVolumePercent)
            .putBoolean(KEY_PAUSE_OTHER_MEDIA, audioConfig.pauseOtherMedia)
            .putInt(KEY_REPEAT_COUNT, audioConfig.repeatCount.coerceIn(1, 2))
            .putBoolean(KEY_QUIET_HOURS_ENABLED, audioConfig.quietHoursEnabled)
            .putInt(KEY_QUIET_START_HOUR, audioConfig.quietStartHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_START_MIN, audioConfig.quietStartMinute.coerceIn(0, 59))
            .putInt(KEY_QUIET_END_HOUR, audioConfig.quietEndHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_END_MIN, audioConfig.quietEndMinute.coerceIn(0, 59))
            .putString(KEY_QUIET_DAYS, audioConfig.quietDaysOfWeek.sorted().joinToString(","))
            .putLong(KEY_MIN_AMOUNT, filterConfig.minAmountRupiah)
            .putInt(KEY_DEDUP_SECONDS, filterConfig.dedupWindowSeconds)
            .putBoolean(KEY_IGNORE_ONGOING, filterConfig.ignoreOngoingNotifications)
            .apply()

        _appMode.value = appMode
        _themeMode.value = themeMode
        _appLanguage.value = appLanguage
        _onboardingCompleted.value = onboardingCompleted
        _merchantRules.value = finalRules
        _relayConfig.value = relayConfig
        _audioConfig.value = audioConfig
        _filterConfig.value = filterConfig
        _branchChannels.value = branchChannels
        return finalRules.size
    }

    private fun saveMerchantRules(rules: List<MerchantRule>) {
        val arr = JSONArray()
        rules.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_MERCHANT_RULES, arr.toString()).apply()
        _merchantRules.value = rules
    }

    private fun persistRelayConfig(config: RelayConfig) {
        prefs.edit()
            .putString(KEY_ROOM_ID, config.roomId)
            .putString(KEY_PIN, config.pin)
            .putString(KEY_DEVICE_NAME, config.deviceName)
            .putBoolean(KEY_USE_CUSTOM_BROKER, config.useCustomBroker)
            .putString(KEY_BROKER_HOST, config.brokerHost)
            .putInt(KEY_BROKER_PORT, config.brokerPort)
            .putBoolean(KEY_USE_TLS, config.useTls)
            .putString(KEY_BROKER_USER, config.username)
            .putString(KEY_BROKER_PASS, config.password)
            .putBoolean(KEY_LOCAL_SOUND_LISTENER, config.playLocalSoundInListenerMode)
            .apply()
    }

    private fun saveRelayConfig(config: RelayConfig) {
        persistRelayConfig(config)
        _relayConfig.value = config
    }

    private fun loadAppMode(): AppMode {
        val saved = prefs.getString(KEY_APP_MODE, null)
        return AppMode.entries.find { it.name == saved } ?: AppMode.SINGLE_DEVICE
    }

    private fun loadMerchantRules(): List<MerchantRule> {
        val defaults = MerchantCatalog.defaultRules()
        val raw = prefs.getString(KEY_MERCHANT_RULES, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val savedById = buildMap {
                for (i in 0 until arr.length()) {
                    val rule = MerchantRule.fromJson(arr.getJSONObject(i))
                    put(rule.id, rule)
                }
            }
            val mergedDefaults = defaults.map { def -> savedById[def.id] ?: def }
            val customRules = savedById.values.filter { it.isCustom && defaults.none { d -> d.id == it.id } }
            mergedDefaults + customRules
        }.getOrElse { defaults }
    }

    private fun loadRelayConfig(): RelayConfig {
        val defaultDevice = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" }
        val roomId = prefs.getString(KEY_ROOM_ID, "").orEmpty()
        val pin = prefs.getString(KEY_PIN, "").orEmpty()
        val config = RelayConfig(
            roomId = roomId,
            pin = pin,
            deviceName = prefs.getString(KEY_DEVICE_NAME, defaultDevice).orEmpty().ifBlank { defaultDevice },
            useCustomBroker = prefs.getBoolean(KEY_USE_CUSTOM_BROKER, false),
            brokerHost = prefs.getString(KEY_BROKER_HOST, RelayConfig.DEFAULT_BROKER_HOST)
                .orEmpty().ifBlank { RelayConfig.DEFAULT_BROKER_HOST },
            brokerPort = prefs.getInt(KEY_BROKER_PORT, RelayConfig.DEFAULT_BROKER_PORT),
            useTls = prefs.getBoolean(KEY_USE_TLS, true),
            username = prefs.getString(KEY_BROKER_USER, "").orEmpty(),
            password = prefs.getString(KEY_BROKER_PASS, "").orEmpty(),
            playLocalSoundInListenerMode = prefs.getBoolean(KEY_LOCAL_SOUND_LISTENER, false)
        )
        if (!config.isPaired && _appMode.value == AppMode.LISTENER_ONLY) {
            val (newRoomId, newPin) = createRandomPairing()
            val generated = config.copy(roomId = newRoomId, pin = newPin)
            persistRelayConfig(generated)
            return generated
        }
        return config
    }

    private fun loadAudioConfig(): AudioConfig {
        val savedSoundId = prefs.getString(KEY_CHIME_SOUND, ChimeSoundOption.CLASSIC.id)
        val chimeSound = ChimeSoundOption.entries.find { it.id == savedSoundId } ?: ChimeSoundOption.CLASSIC
        return AudioConfig(
            chimeEnabled = prefs.getBoolean(KEY_CHIME_ENABLED, true),
            chimeSound = chimeSound,
            customChimeUri = prefs.getString(KEY_CUSTOM_CHIME_URI, null)?.takeIf { it.isNotBlank() },
            ttsEnabled = prefs.getBoolean(KEY_TTS_ENABLED, true),
            selectedVoiceName = prefs.getString(KEY_SELECTED_VOICE, null)?.takeIf { it.isNotBlank() },
            speechTemplate = prefs.getString(KEY_SPEECH_TEMPLATE, AudioConfig.DEFAULT_TEMPLATE)
                .orEmpty().ifBlank { AudioConfig.DEFAULT_TEMPLATE },
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f),
            pitch = prefs.getFloat(KEY_PITCH, 1.0f),
            overrideVolume = prefs.getBoolean(KEY_OVERRIDE_VOLUME, false),
            targetVolumePercent = prefs.getInt(KEY_TARGET_VOLUME, 85),
            pauseOtherMedia = prefs.getBoolean(KEY_PAUSE_OTHER_MEDIA, true),
            repeatCount = prefs.getInt(KEY_REPEAT_COUNT, 1).coerceIn(1, 2),
            quietHoursEnabled = prefs.getBoolean(KEY_QUIET_HOURS_ENABLED, false),
            quietStartHour = prefs.getInt(KEY_QUIET_START_HOUR, 22).coerceIn(0, 23),
            quietStartMinute = prefs.getInt(KEY_QUIET_START_MIN, 0).coerceIn(0, 59),
            quietEndHour = prefs.getInt(KEY_QUIET_END_HOUR, 6).coerceIn(0, 23),
            quietEndMinute = prefs.getInt(KEY_QUIET_END_MIN, 0).coerceIn(0, 59),
            quietDaysOfWeek = prefs.getString(KEY_QUIET_DAYS, "")
                .orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
        )
    }

    private fun loadFilterConfig(): FilterConfig = FilterConfig(
        minAmountRupiah = prefs.getLong(KEY_MIN_AMOUNT, 0L),
        dedupWindowSeconds = prefs.getInt(KEY_DEDUP_SECONDS, 5),
        ignoreOngoingNotifications = prefs.getBoolean(KEY_IGNORE_ONGOING, true)
    )

    private fun loadThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, null)
        return ThemeMode.entries.find { it.name == saved } ?: ThemeMode.SYSTEM
    }

    private fun loadAppLanguage(): AppLanguage {
        val saved = prefs.getString(KEY_APP_LANGUAGE, null)
        return AppLanguage.entries.find { it.tag == saved } ?: AppLanguage.SYSTEM
    }

    companion object {
        private const val PREFS_NAME = "paysound_prefs"
        private const val KEY_APP_MODE = "app_mode"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_MERCHANT_RULES = "merchant_rules"
        private const val KEY_ROOM_ID = "relay_room_id"
        private const val KEY_PIN = "relay_pin"
        private const val KEY_DEVICE_NAME = "relay_device_name"
        private const val KEY_USE_CUSTOM_BROKER = "relay_use_custom_broker"
        private const val KEY_BROKER_HOST = "relay_broker_host"
        private const val KEY_BROKER_PORT = "relay_broker_port"
        private const val KEY_USE_TLS = "relay_use_tls"
        private const val KEY_BROKER_USER = "relay_broker_user"
        private const val KEY_BROKER_PASS = "relay_broker_pass"
        private const val KEY_LOCAL_SOUND_LISTENER = "relay_local_sound_listener"
        private const val KEY_CHIME_ENABLED = "audio_chime_enabled"
        private const val KEY_CHIME_SOUND = "audio_chime_sound"
        private const val KEY_CUSTOM_CHIME_URI = "audio_custom_chime_uri"
        private const val KEY_TTS_ENABLED = "audio_tts_enabled"
        private const val KEY_SELECTED_VOICE = "audio_selected_voice"
        private const val KEY_SPEECH_TEMPLATE = "audio_speech_template"
        private const val KEY_SPEECH_RATE = "audio_speech_rate"
        private const val KEY_PITCH = "audio_pitch"
        private const val KEY_OVERRIDE_VOLUME = "audio_override_volume"
        private const val KEY_TARGET_VOLUME = "audio_target_volume"
        private const val KEY_PAUSE_OTHER_MEDIA = "audio_pause_other_media"
        private const val KEY_REPEAT_COUNT = "audio_repeat_count"
        private const val KEY_QUIET_HOURS_ENABLED = "audio_quiet_hours_enabled"
        private const val KEY_QUIET_START_HOUR = "audio_quiet_start_hour"
        private const val KEY_QUIET_START_MIN = "audio_quiet_start_min"
        private const val KEY_QUIET_END_HOUR = "audio_quiet_end_hour"
        private const val KEY_QUIET_END_MIN = "audio_quiet_end_min"
        private const val KEY_QUIET_DAYS = "audio_quiet_days"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_MIN_AMOUNT = "filter_min_amount"
        private const val KEY_DEDUP_SECONDS = "filter_dedup_seconds"
        private const val KEY_IGNORE_ONGOING = "filter_ignore_ongoing"
        private const val KEY_BRANCH_CHANNELS = "branch_channels"
    }
}
