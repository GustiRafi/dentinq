package com.gustirafi.dentiq

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.data.DeliveryStatus
import com.gustirafi.dentiq.parser.ParseResult
import com.gustirafi.dentiq.service.ListenerForegroundService
import com.gustirafi.dentiq.service.ListenerGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PaymentNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        Log.i(TAG, "NotificationListener connected")
        val app = application as? PaySoundApplication ?: return
        val mode = app.prefsRepo.appMode.value
        if (mode != AppMode.SPEAKER_ONLY && !ListenerForegroundService.isRunning.value) {
            runCatching { ListenerForegroundService.start(this) }
                .onFailure { Log.w(TAG, "Failed to start ListenerForegroundService on connect", it) }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        Log.w(TAG, "NotificationListener disconnected, requesting rebind")
        val app = application as? PaySoundApplication
        if (app?.prefsRepo?.appMode?.value != AppMode.SPEAKER_ONLY) {
            ListenerGuard.requestRebindIfNeeded(this)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val app = application as? PaySoundApplication ?: return
        val mode = app.prefsRepo.appMode.value
        if (mode == AppMode.SPEAKER_ONLY) return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val rawBigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            ?.joinToString(" ")
            ?.takeIf { it.isNotEmpty() }
        val bigText = rawBigText?.takeIf { it.isNotBlank() } ?: textLines
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

        val rules = app.prefsRepo.merchantRules.value
        val filterConfig = app.prefsRepo.filterConfig.value
        val relayConfig = app.prefsRepo.relayConfig.value

        val result = app.parser.parse(
            packageName = sbn.packageName,
            title = title,
            text = text,
            bigText = bigText,
            subText = subText,
            isOngoing = isOngoing,
            timestamp = sbn.postTime,
            rules = rules,
            filterConfig = filterConfig,
            sourceDeviceName = relayConfig.deviceName
        )

        val isEnabledPkg = rules.any { rule ->
            rule.enabled && rule.packageNames.any { it.equals(sbn.packageName, ignoreCase = true) }
        }
        val nextCount = _diagnostic.value.receivedCount + 1
        when (result) {
            is ParseResult.Matched -> {
                _diagnostic.value = ListenerDiagnostic(
                    receivedCount = nextCount,
                    lastPackage = sbn.packageName,
                    lastOutcome = "OK: ${result.event.merchantName} ${result.event.formattedAmount}".trim()
                )
                handleMatchedPayment(app, mode, result)
            }
            is ParseResult.Ignored -> {
                Log.v(TAG, "Ignored ${sbn.packageName}: ${result.reason}")
                if (isEnabledPkg) {
                    _diagnostic.value = ListenerDiagnostic(
                        receivedCount = nextCount,
                        lastPackage = sbn.packageName,
                        lastOutcome = "Diabaikan (${sbn.packageName}): ${result.reason}"
                    )
                } else {
                    _diagnostic.value = _diagnostic.value.copy(receivedCount = nextCount)
                }
            }
        }
    }

    private fun handleMatchedPayment(
        app: PaySoundApplication,
        mode: AppMode,
        matched: ParseResult.Matched
    ) {
        when (mode) {
            AppMode.SINGLE_DEVICE -> {
                val event = matched.event.copy(deliveryStatus = DeliveryStatus.LOCAL_ONLY)
                app.historyStore.add(event)
                app.announcer.enqueuePayment(event, matched.rule.customSpeechTemplate)
            }
            AppMode.LISTENER_ONLY -> {
                val matchedBranches = com.gustirafi.dentiq.data.BranchRouter.resolveTargetBranches(
                    matched.event,
                    app.prefsRepo.branchChannels.value
                )
                val branchLabel = matchedBranches.joinToString(", ") { it.name }
                val event = matched.event.copy(
                    deliveryStatus = DeliveryStatus.PENDING,
                    branchName = branchLabel
                )
                app.historyStore.add(event)
                app.relayManager.publishPayment(event)
                if (app.prefsRepo.relayConfig.value.playLocalSoundInListenerMode) {
                    app.announcer.enqueuePayment(event, matched.rule.customSpeechTemplate)
                }
            }
            AppMode.SPEAKER_ONLY -> Unit
        }
    }

    data class ListenerDiagnostic(
        val receivedCount: Int = 0,
        val lastPackage: String = "",
        val lastOutcome: String = ""
    )

    companion object {
        private const val TAG = "PaySoundListener"

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _diagnostic = MutableStateFlow(ListenerDiagnostic())
        val diagnostic: StateFlow<ListenerDiagnostic> = _diagnostic.asStateFlow()
    }
}
