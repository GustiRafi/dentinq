package com.gustirafi.gopaysoundlistener

import android.app.Notification
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.DeliveryStatus
import com.gustirafi.gopaysoundlistener.parser.ParseResult

class PaymentNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

        val app = application as? PaySoundApplication ?: return
        val mode = app.prefsRepo.appMode.value

        var matchedMerchant: String? = null
        if (mode != AppMode.SPEAKER_ONLY) {
            val rules = app.prefsRepo.merchantRules.value
            val filterConfig = app.prefsRepo.filterConfig.value
            val relayConfig = app.prefsRepo.relayConfig.value

            when (val result = app.parser.parse(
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
            )) {
                is ParseResult.Matched -> {
                    matchedMerchant = result.rule.displayName
                    handleMatchedPayment(app, mode, result)
                }
                is ParseResult.Ignored -> {
                    Log.v(TAG, "Ignored ${sbn.packageName}: ${result.reason}")
                }
            }
        }

        val entry = NotificationLog.Entry(
            pkg = sbn.packageName,
            title = title,
            text = text,
            bigText = bigText,
            subText = subText,
            extras = bundleToString(extras),
            timestamp = sbn.postTime,
            matchedMerchant = matchedMerchant
        )
        NotificationLog.add(entry)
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
                val event = matched.event.copy(deliveryStatus = DeliveryStatus.PENDING)
                app.historyStore.add(event)
                app.relayManager.publishPayment(event)
                if (app.prefsRepo.relayConfig.value.playLocalSoundInListenerMode) {
                    app.announcer.enqueuePayment(event, matched.rule.customSpeechTemplate)
                }
            }
            AppMode.SPEAKER_ONLY -> Unit
        }
    }

    @Suppress("DEPRECATION")
    private fun bundleToString(bundle: Bundle): String {
        return bundle.keySet()
            .sorted()
            .joinToString("\n") { key ->
                val display = when (val v = bundle.get(key)) {
                    is android.graphics.Bitmap -> "[Bitmap ${v.width}x${v.height}]"
                    is Array<*> -> v.contentToString()
                    else -> v.toString()
                }
                "$key = $display"
            }
    }

    companion object {
        private const val TAG = "PaySoundListener"
    }
}
