package com.gustirafi.dentiq.service

import android.app.job.JobParameters
import android.app.job.JobService
import com.gustirafi.dentiq.PaySoundApplication
import com.gustirafi.dentiq.data.AppMode

class ListenerGuardJob : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = application as? PaySoundApplication
        val mode = app?.prefsRepo?.appMode?.value ?: AppMode.SINGLE_DEVICE
        if (mode != AppMode.SPEAKER_ONLY) {
            ListenerGuard.requestRebindIfNeeded(this)
            if (ListenerGuard.isNotificationListenerGranted(this) && !ListenerForegroundService.isRunning.value) {
                runCatching { ListenerForegroundService.start(this) }
            }
        } else {
            ListenerGuard.cancel(this)
        }
        jobFinished(params, false)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
