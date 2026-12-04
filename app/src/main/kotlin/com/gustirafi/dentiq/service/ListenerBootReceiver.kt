package com.gustirafi.dentiq.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gustirafi.dentiq.PaySoundApplication
import com.gustirafi.dentiq.data.AppMode

class ListenerBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val app = context.applicationContext as? PaySoundApplication ?: return
        val mode = app.prefsRepo.appMode.value
        ListenerGuard.syncForMode(context.applicationContext, mode)

        if (mode == AppMode.SPEAKER_ONLY && app.prefsRepo.relayConfig.value.isPaired) {
            runCatching { SpeakerRelayService.start(context.applicationContext) }
        } else if (mode != AppMode.SPEAKER_ONLY && ListenerGuard.isNotificationListenerGranted(context.applicationContext)) {
            runCatching { ListenerForegroundService.start(context.applicationContext) }
        }
    }
}
