package com.gustirafi.dentiq.service

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log
import com.gustirafi.dentiq.PaymentNotificationListener
import com.gustirafi.dentiq.data.AppMode

object ListenerGuard {

    private const val TAG = "ListenerGuard"
    private const val JOB_ID = 4201
    private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1000L

    fun syncForMode(context: Context, mode: AppMode) {
        if (mode == AppMode.SPEAKER_ONLY) {
            cancel(context)
        } else {
            ensureScheduled(context)
            requestRebindIfNeeded(context)
        }
    }

    fun ensureScheduled(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (scheduler.getPendingJob(JOB_ID) != null) return

        val component = ComponentName(context, ListenerGuardJob::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(PERIODIC_INTERVAL_MS)
            .setPersisted(true)
            .build()

        runCatching {
            val result = scheduler.schedule(jobInfo)
            Log.d(TAG, "Scheduled ListenerGuardJob: result=$result")
        }.onFailure { err ->
            Log.w(TAG, "Failed to schedule ListenerGuardJob", err)
        }
    }

    fun cancel(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        runCatching { scheduler.cancel(JOB_ID) }
    }

    fun requestRebindIfNeeded(context: Context) {
        if (!isNotificationListenerGranted(context)) return
        runCatching {
            val cn = ComponentName(context, PaymentNotificationListener::class.java)
            NotificationListenerService.requestRebind(cn)
        }.onFailure { err ->
            Log.w(TAG, "requestRebind failed", err)
        }
    }

    fun isNotificationListenerGranted(context: Context): Boolean {
        val cn = ComponentName(context, PaymentNotificationListener::class.java)
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
        return flat.contains(cn.flattenToString())
    }
}
