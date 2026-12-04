package com.gustirafi.dentiq.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.data.AppPreferencesRepository
import com.gustirafi.dentiq.data.AudioConfig
import com.gustirafi.dentiq.data.ChimeSoundOption
import com.gustirafi.dentiq.data.PaymentEvent
import com.gustirafi.dentiq.data.TtsVoiceOption
import com.gustirafi.dentiq.ui.i18n.withAppLanguage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

sealed interface TtsStatus {
    data object Initializing : TtsStatus
    data object Ready : TtsStatus
    data object IndonesianNotInstalled : TtsStatus
    data class Error(val message: String) : TtsStatus
}

sealed interface PlaybackState {
    data object Idle : PlaybackState
    data class Playing(
        val label: String,
        val chimeOption: ChimeSoundOption? = null,
        val voiceName: String? = null,
        val isVoicePreview: Boolean = false,
        val eventId: String? = null,
        val isTest: Boolean = false
    ) : PlaybackState
}

class PaymentAnnouncer(
    private val context: Context,
    private val prefsRepo: AppPreferencesRepository
) {
    private data class AnnouncementRequest(
        val text: String,
        val overrideChime: ChimeSoundOption? = null,
        val overrideCustomUri: String? = null,
        val overrideVoiceName: String? = null,
        val chimeOnly: Boolean = false,
        val voiceOnly: Boolean = false,
        val isPreview: Boolean = false,
        val previewGen: Int = 0,
        val eventId: String? = null,
        val playingLabel: String = "Memutar suara..."
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queue = Channel<AnnouncementRequest>(Channel.UNLIMITED)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val playbackWakeLock: PowerManager.WakeLock by lazy {
        powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dentinq:PlaybackWakeLock").apply {
            setReferenceCounted(false)
        }
    }

    private val _ttsStatus = MutableStateFlow<TtsStatus>(TtsStatus.Initializing)
    val ttsStatus: StateFlow<TtsStatus> = _ttsStatus.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var tts: TextToSpeech? = null
    private var initDeferred = CompletableDeferred<Boolean>()
    private val pendingUtterances = mutableMapOf<String, CompletableDeferred<Unit>>()

    private val previewGeneration = AtomicInteger(0)
    private val pendingWakeItems = AtomicInteger(0)
    private var activePlayer: MediaPlayer? = null
    private var activeContinuation: (() -> Unit)? = null

    init {
        initTts()
        scope.launch {
            prefsRepo.appLanguage.collect {
                tts?.let { refreshAvailableVoices(it) }
            }
        }
        scope.launch {
            for (request in queue) {
                if (request.isPreview && request.previewGen != previewGeneration.get()) {
                    continue
                }
                playSequential(request)
            }
        }
    }

    fun stopPlayback() {
        previewGeneration.incrementAndGet()
        interruptActivePlayback()
    }

    fun enqueuePayment(event: PaymentEvent, customTemplate: String? = null) {
        val config = prefsRepo.audioConfig.value
        if (!event.isSimulation && isWithinQuietHoursNow(config)) {
            Log.d(TAG, "Skipped sound for ${event.eventId} during quiet hours")
            return
        }
        val template = customTemplate?.takeIf { it.isNotBlank() } ?: config.speechTemplate
        val text = IndonesianNumberFormatter.buildAnnouncementText(
            template = template,
            merchantName = event.merchantName,
            amount = event.amount,
            fallbackBody = event.rawText,
            senderName = event.senderName
        )
        acquireWakeLock()
        pendingWakeItems.incrementAndGet()
        if (!queue.trySend(
                AnnouncementRequest(
                    text = text,
                    eventId = event.eventId,
                    playingLabel = "${event.merchantName} ${event.formattedAmount}".trim()
                )
            ).isSuccess
        ) {
            pendingWakeItems.decrementAndGet()
        }
    }

    private fun acquireWakeLock(timeoutMs: Long = 35_000L) {
        runCatching {
            playbackWakeLock.acquire(timeoutMs)
        }.onFailure { err ->
            Log.w(TAG, "Failed to acquire playback wake lock", err)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (playbackWakeLock.isHeld) {
                playbackWakeLock.release()
            }
        }
    }

    fun toggleReplayPayment(event: PaymentEvent, customTemplate: String? = null) {
        val current = _playbackState.value as? PlaybackState.Playing
        if (current != null && current.eventId == event.eventId) {
            stopPlayback()
            return
        }
        val config = prefsRepo.audioConfig.value
        val template = customTemplate?.takeIf { it.isNotBlank() } ?: config.speechTemplate
        val text = IndonesianNumberFormatter.buildAnnouncementText(
            template = template,
            merchantName = event.merchantName,
            amount = event.amount,
            fallbackBody = event.rawText,
            senderName = event.senderName
        )
        val gen = previewGeneration.incrementAndGet()
        interruptActivePlayback()
        queue.trySend(
            AnnouncementRequest(
                text = text,
                isPreview = true,
                previewGen = gen,
                eventId = event.eventId,
                playingLabel = "${event.merchantName} ${event.formattedAmount}".trim()
            )
        )
    }

    fun toggleTest(merchantName: String = "GoPay", amount: Long = 25000L) {
        val current = _playbackState.value as? PlaybackState.Playing
        if (current != null && current.isTest) {
            stopPlayback()
            return
        }
        enqueueTest(merchantName, amount)
    }

    fun enqueueTest(merchantName: String = "GoPay", amount: Long = 25000L) {
        val config = prefsRepo.audioConfig.value
        val text = IndonesianNumberFormatter.buildAnnouncementText(
            template = config.speechTemplate,
            merchantName = merchantName,
            amount = amount,
            senderName = "Budi"
        )
        val gen = previewGeneration.incrementAndGet()
        interruptActivePlayback()
        queue.trySend(
            AnnouncementRequest(
                text = text,
                overrideChime = config.chimeSound,
                overrideVoiceName = config.selectedVoiceName,
                isPreview = true,
                previewGen = gen,
                playingLabel = "Test Suara"
            )
        )
    }

    fun togglePreviewChime(option: ChimeSoundOption, customUri: String? = null) {
        val current = _playbackState.value as? PlaybackState.Playing
        if (current != null && current.chimeOption == option) {
            stopPlayback()
            return
        }
        previewChime(option, customUri)
    }

    fun previewChime(option: ChimeSoundOption, customUri: String? = null) {
        val gen = previewGeneration.incrementAndGet()
        interruptActivePlayback()
        queue.trySend(
            AnnouncementRequest(
                text = "",
                overrideChime = option,
                overrideCustomUri = customUri,
                chimeOnly = true,
                isPreview = true,
                previewGen = gen,
                playingLabel = option.label
            )
        )
    }

    fun togglePreviewVoice(voiceName: String?) {
        val current = _playbackState.value as? PlaybackState.Playing
        if (current != null && current.isVoicePreview && current.voiceName == voiceName) {
            stopPlayback()
            return
        }
        previewVoice(voiceName)
    }

    fun previewVoice(voiceName: String?) {
        val config = prefsRepo.audioConfig.value
        val text = IndonesianNumberFormatter.buildAnnouncementText(
            template = config.speechTemplate,
            merchantName = "GoPay",
            amount = 25000L,
            senderName = "Budi"
        )
        val gen = previewGeneration.incrementAndGet()
        interruptActivePlayback()
        queue.trySend(
            AnnouncementRequest(
                text = text,
                overrideVoiceName = voiceName,
                voiceOnly = true,
                isPreview = true,
                previewGen = gen,
                playingLabel = "Preview Suara TTS"
            )
        )
    }

    private fun interruptActivePlayback() {
        runCatching {
            activePlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        activePlayer = null
        activeContinuation?.invoke()
        activeContinuation = null
        runCatching { tts?.stop() }
        pendingUtterances.values.forEach { it.complete(Unit) }
        pendingUtterances.clear()
        _playbackState.value = PlaybackState.Idle
    }

    fun reinitializeTts() {
        runCatching { tts?.shutdown() }
        tts = null
        initDeferred = CompletableDeferred()
        _ttsStatus.value = TtsStatus.Initializing
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts
                if (engine != null) {
                    val idLocale = Locale("id", "ID")
                    val langResult = engine.setLanguage(idLocale)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA ||
                        langResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        _ttsStatus.value = TtsStatus.IndonesianNotInstalled
                    } else {
                        _ttsStatus.value = TtsStatus.Ready
                    }
                    refreshAvailableVoices(engine)
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            utteranceId?.let { pendingUtterances.remove(it)?.complete(Unit) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            utteranceId?.let { pendingUtterances.remove(it)?.complete(Unit) }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            utteranceId?.let { pendingUtterances.remove(it)?.complete(Unit) }
                        }
                    })
                }
                if (!initDeferred.isCompleted) initDeferred.complete(true)
            } else {
                val localized = context.withAppLanguage(prefsRepo.appLanguage.value)
                _ttsStatus.value = TtsStatus.Error(localized.getString(R.string.tts_init_error, status))
                if (!initDeferred.isCompleted) initDeferred.complete(false)
            }
        }
    }

    private fun refreshAvailableVoices(engine: TextToSpeech) {
        val rawVoices = runCatching { engine.voices.orEmpty() }.getOrElse { emptySet() }
        val indonesian = rawVoices.filter { voice ->
            val lang = voice.locale?.language?.lowercase(Locale.ROOT).orEmpty()
            lang == "id" || lang == "in" || lang == "ind"
        }
        val source = indonesian.ifEmpty { rawVoices.take(6) }
        val options = source
            .sortedWith(compareBy<Voice> { it.isNetworkConnectionRequired }.thenBy { it.name })
            .mapIndexed { idx, voice ->
                val friendly = buildFriendlyVoiceName(voice, idx + 1)
                TtsVoiceOption(
                    name = voice.name,
                    displayName = friendly,
                    localeLabel = voice.locale?.displayName ?: "Indonesia",
                    requiresNetwork = voice.isNetworkConnectionRequired
                )
            }
        _availableVoices.value = options
    }

    private fun buildFriendlyVoiceName(voice: Voice, index: Int): String {
        val localized = context.withAppLanguage(prefsRepo.appLanguage.value)
        val lower = voice.name.lowercase(Locale.ROOT)
        val tag = when {
            lower.contains("idc") || lower.contains("female") -> localized.getString(R.string.tts_voice_soft, index)
            lower.contains("idd") || lower.contains("male") -> localized.getString(R.string.tts_voice_firm, index)
            lower.contains("network") -> localized.getString(R.string.tts_voice_hd, index)
            else -> localized.getString(R.string.tts_voice_default, index)
        }
        val suffix = if (voice.isNetworkConnectionRequired) {
            localized.getString(R.string.tts_voice_online)
        } else {
            localized.getString(R.string.tts_voice_offline)
        }
        return "$tag$suffix"
    }

    private suspend fun playSequential(request: AnnouncementRequest) {
        val config = prefsRepo.audioConfig.value
        val shouldPlayChime = request.chimeOnly || (!request.voiceOnly && config.chimeEnabled)
        val shouldSpeak = !request.chimeOnly && (request.voiceOnly || config.ttsEnabled)
        if (!shouldPlayChime && !shouldSpeak) return

        _playbackState.value = PlaybackState.Playing(
            label = request.playingLabel,
            chimeOption = if (request.chimeOnly) request.overrideChime else null,
            voiceName = if (request.voiceOnly) request.overrideVoiceName else null,
            isVoicePreview = request.voiceOnly,
            eventId = request.eventId,
            isTest = request.isPreview && !request.chimeOnly && !request.voiceOnly && request.eventId == null
        )

        acquireWakeLock()
        val wasMediaPlaying = config.pauseOtherMedia && runCatching { audioManager.isMusicActive }.getOrDefault(false)
        val focusRequest = requestAudioFocus(config.pauseOtherMedia)
        val previousVolume = maybeBoostVolume(config)

        try {
            if (wasMediaPlaying) {
                delay(150L)
            }
            if (shouldPlayChime) {
                if (request.isPreview && request.previewGen != previewGeneration.get()) return
                val chime = request.overrideChime ?: config.chimeSound
                val customUri = request.overrideCustomUri ?: config.customChimeUri
                playChimeSuspending(chime, customUri)
            }
            if (shouldSpeak && request.text.isNotBlank()) {
                val repeats = if (request.voiceOnly) 1 else config.repeatCount.coerceIn(1, 2)
                val voiceName = if (request.voiceOnly) request.overrideVoiceName else config.selectedVoiceName
                for (i in 0 until repeats) {
                    if (request.isPreview && request.previewGen != previewGeneration.get()) return
                    if (i > 0) delay(450L)
                    if (request.isPreview && request.previewGen != previewGeneration.get()) return
                    speakSuspending(request.text, config, voiceName)
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Audio playback error", t)
        } finally {
            activePlayer = null
            activeContinuation = null
            abandonAudioFocus(focusRequest)
            restoreVolume(previousVolume)
            _playbackState.value = PlaybackState.Idle
            if (request.eventId != null && !request.isPreview) {
                if (pendingWakeItems.decrementAndGet() <= 0) {
                    pendingWakeItems.set(0)
                    releaseWakeLock()
                }
            } else if (pendingWakeItems.get() <= 0) {
                releaseWakeLock()
            }
        }
    }

    private fun maybeBoostVolume(config: AudioConfig): Int? {
        if (!config.overrideVolume) return null
        return runCatching {
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = ((max * config.targetVolumePercent.coerceIn(10, 100)) / 100).coerceIn(1, max)
            if (current < target) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                current
            } else {
                null
            }
        }.getOrNull()
    }

    private fun restoreVolume(previousVolume: Int?) {
        if (previousVolume == null) return
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, previousVolume, 0)
        }
    }

    private fun requestAudioFocus(pauseOtherMedia: Boolean): AudioFocusRequest {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val focusGain = if (pauseOtherMedia) {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        } else {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        }
        val req = AudioFocusRequest.Builder(focusGain)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(false)
            .build()
        audioManager.requestAudioFocus(req)
        return req
    }

    private fun abandonAudioFocus(req: AudioFocusRequest) {
        audioManager.abandonAudioFocusRequest(req)
    }

    private suspend fun playChimeSuspending(
        option: ChimeSoundOption,
        customUri: String?
    ) = withTimeoutOrNull(4000L) {
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Unit> { cont ->
                val player = createChimePlayer(option, customUri)
                if (player == null) {
                    if (cont.isActive) cont.resume(Unit)
                    return@suspendCancellableCoroutine
                }
                activePlayer = player
                activeContinuation = {
                    if (cont.isActive) cont.resume(Unit)
                }
                player.setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                    if (cont.isActive) cont.resume(Unit)
                }
                player.setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                    if (cont.isActive) cont.resume(Unit)
                    true
                }
                cont.invokeOnCancellation {
                    runCatching {
                        if (player.isPlaying) player.stop()
                        player.release()
                    }
                }
                runCatching { player.start() }.onFailure {
                    runCatching { player.release() }
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
    }

    private fun createChimePlayer(option: ChimeSoundOption, customUri: String?): MediaPlayer? {
        val chimeAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        if (option == ChimeSoundOption.CUSTOM && !customUri.isNullOrBlank()) {
            val customPlayer = runCatching {
                MediaPlayer().apply {
                    setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(chimeAttrs)
                    setDataSource(context, Uri.parse(customUri))
                    prepare()
                }
            }.getOrNull()
            if (customPlayer != null) return customPlayer
        }

        val resId = when (option) {
            ChimeSoundOption.CLASSIC, ChimeSoundOption.CUSTOM -> R.raw.sound_chime_classic
            ChimeSoundOption.MODERN -> R.raw.sound_chime_modern
            ChimeSoundOption.COIN -> R.raw.sound_chime_coin
            ChimeSoundOption.SOFT -> R.raw.sound_chime_soft
            ChimeSoundOption.ALERT -> R.raw.sound_chime_alert
        }
        return runCatching {
            val afd = context.resources.openRawResourceFd(resId) ?: return@runCatching null
            afd.use { fd ->
                MediaPlayer().apply {
                    setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                    setAudioAttributes(chimeAttrs)
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    prepare()
                }
            }
        }.getOrNull()
    }

    private suspend fun speakSuspending(text: String, config: AudioConfig, voiceName: String?) {
        var ready = withTimeoutOrNull(3000L) { initDeferred.await() } ?: false
        if (!ready || tts == null) {
            reinitializeTts()
            ready = withTimeoutOrNull(4000L) { initDeferred.await() } ?: false
        }
        var engine = tts ?: return
        if (!ready) return

        val utteranceId = UUID.randomUUID().toString()
        if (!trySpeak(engine, text, config, voiceName, utteranceId)) {
            Log.w(TAG, "TTS speak failed, reinitializing engine and retrying")
            reinitializeTts()
            val retryReady = withTimeoutOrNull(4000L) { initDeferred.await() } ?: false
            engine = tts ?: return
            if (!retryReady) return
            val retryId = UUID.randomUUID().toString()
            trySpeak(engine, text, config, voiceName, retryId)
        }
    }

    private suspend fun trySpeak(
        engine: TextToSpeech,
        text: String,
        config: AudioConfig,
        voiceName: String?,
        utteranceId: String
    ): Boolean {
        if (!voiceName.isNullOrBlank()) {
            val targetVoice = runCatching {
                engine.voices?.firstOrNull { it.name == voiceName }
            }.getOrNull()
            if (targetVoice != null) {
                engine.voice = targetVoice
            }
        } else {
            engine.language = Locale("id", "ID")
        }

        val done = CompletableDeferred<Unit>()
        pendingUtterances[utteranceId] = done

        engine.setSpeechRate(config.speechRate.coerceIn(0.6f, 1.8f))
        engine.setPitch(config.pitch.coerceIn(0.6f, 1.6f))

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (result != TextToSpeech.SUCCESS) {
            pendingUtterances.remove(utteranceId)
            return false
        }
        withTimeoutOrNull(12000L) {
            done.await()
        }
        pendingUtterances.remove(utteranceId)
        return true
    }

    companion object {
        private const val TAG = "PaymentAnnouncer"

        fun isWithinQuietHoursNow(config: AudioConfig): Boolean {
            if (!config.quietHoursEnabled && config.quietDaysOfWeek.isEmpty()) return false
            val cal = Calendar.getInstance()
            return isWithinQuietHours(
                config = config,
                hour = cal.get(Calendar.HOUR_OF_DAY),
                minute = cal.get(Calendar.MINUTE),
                dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            )
        }

        fun isWithinQuietHours(
            config: AudioConfig,
            hour: Int,
            minute: Int,
            dayOfWeek: Int? = null
        ): Boolean {
            if (dayOfWeek != null && dayOfWeek in config.quietDaysOfWeek) return true
            if (!config.quietHoursEnabled) return false
            val nowMins = hour * 60 + minute
            val startMins = config.quietStartHour * 60 + config.quietStartMinute
            val endMins = config.quietEndHour * 60 + config.quietEndMinute
            if (startMins == endMins) return true
            return if (startMins < endMins) {
                nowMins in startMins until endMins
            } else {
                nowMins >= startMins || nowMins < endMins
            }
        }
    }
}
