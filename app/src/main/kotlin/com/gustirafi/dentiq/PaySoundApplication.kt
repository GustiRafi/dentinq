package com.gustirafi.dentiq

import android.app.Application
import com.gustirafi.dentiq.audio.PaymentAnnouncer
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.data.AppPreferencesRepository
import com.gustirafi.dentiq.data.TransactionHistoryStore
import com.gustirafi.dentiq.parser.PaymentNotificationParser
import com.gustirafi.dentiq.relay.MqttRelayManager
import com.gustirafi.dentiq.service.ListenerForegroundService
import com.gustirafi.dentiq.service.ListenerGuard
import com.gustirafi.dentiq.service.SpeakerRelayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class PaySoundApplication : Application() {

    lateinit var prefsRepo: AppPreferencesRepository
        private set
    lateinit var historyStore: TransactionHistoryStore
        private set
    lateinit var announcer: PaymentAnnouncer
        private set
    lateinit var parser: PaymentNotificationParser
        private set
    lateinit var relayManager: MqttRelayManager
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        prefsRepo = AppPreferencesRepository(this)
        historyStore = TransactionHistoryStore(this)
        announcer = PaymentAnnouncer(this, prefsRepo)
        parser = PaymentNotificationParser()
        relayManager = MqttRelayManager(this, prefsRepo, historyStore, announcer)

        observeModeChanges()
    }

    fun rotateListenerPairing() {
        val oldConfig = prefsRepo.relayConfig.value
        appScope.launch {
            relayManager.revokePairing(oldConfig)
            prefsRepo.generateNewPairing()
        }
    }

    private fun observeModeChanges() {
        appScope.launch {
            combine(prefsRepo.appMode, prefsRepo.relayConfig) { mode, relay ->
                mode to relay
            }.collect { (mode, relay) ->
                ListenerGuard.syncForMode(this@PaySoundApplication, mode)
                when (mode) {
                    AppMode.SINGLE_DEVICE -> {
                        if (SpeakerRelayService.isRunning.value) {
                            runCatching { SpeakerRelayService.stop(this@PaySoundApplication) }
                        }
                        relayManager.stop()
                        if (ListenerGuard.isNotificationListenerGranted(this@PaySoundApplication)) {
                            runCatching { ListenerForegroundService.start(this@PaySoundApplication) }
                        }
                    }
                    AppMode.LISTENER_ONLY -> {
                        if (SpeakerRelayService.isRunning.value) {
                            runCatching { SpeakerRelayService.stop(this@PaySoundApplication) }
                        }
                        if (relay.isPaired) {
                            relayManager.start(subscribeToPayments = false)
                        } else {
                            relayManager.stop()
                        }
                        if (ListenerGuard.isNotificationListenerGranted(this@PaySoundApplication)) {
                            runCatching { ListenerForegroundService.start(this@PaySoundApplication) }
                        }
                    }
                    AppMode.SPEAKER_ONLY -> {
                        if (ListenerForegroundService.isRunning.value) {
                            runCatching { ListenerForegroundService.stop(this@PaySoundApplication) }
                        }
                        if (relay.isPaired) {
                            runCatching { SpeakerRelayService.start(this@PaySoundApplication) }
                        } else {
                            if (SpeakerRelayService.isRunning.value) {
                                runCatching { SpeakerRelayService.stop(this@PaySoundApplication) }
                            }
                            relayManager.stop()
                        }
                    }
                }
            }
        }
    }
}
