package com.gustirafi.dentiq.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gustirafi.dentiq.MainActivity
import com.gustirafi.dentiq.PaySoundApplication
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.ui.i18n.withAppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Foreground service that keeps the app process alive in SINGLE_DEVICE and LISTENER_ONLY modes
 * so NotificationListenerService and audio/TTS playback continue working reliably while the
 * phone is locked or in sleep mode.
 */
class ListenerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val app = application as PaySoundApplication
        val mode = app.prefsRepo.appMode.value
        if (mode == AppMode.SPEAKER_ONLY || !ListenerGuard.isNotificationListenerGranted(this)) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val notification = buildNotification(mode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        _isRunning.value = true
        ListenerGuard.requestRebindIfNeeded(this)

        stateJob?.cancel()
        stateJob = serviceScope.launch {
            combine(
                app.prefsRepo.appMode,
                app.prefsRepo.appLanguage
            ) { currentMode, _ -> currentMode }.collect { currentMode ->
                if (currentMode == AppMode.SPEAKER_ONLY) {
                    stopSelfCleanly()
                } else {
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, buildNotification(currentMode))
                }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        stateJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopSelfCleanly() {
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val app = application as PaySoundApplication
        val localized = withAppLanguage(app.prefsRepo.appLanguage.value)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.listener_service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = localized.getString(R.string.listener_service_channel_desc)
            setShowBadge(false)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(mode: AppMode): Notification {
        val app = application as PaySoundApplication
        val localized = withAppLanguage(app.prefsRepo.appLanguage.value)

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = when (mode) {
            AppMode.SINGLE_DEVICE -> localized.getString(R.string.listener_service_notif_single)
            AppMode.LISTENER_ONLY -> localized.getString(R.string.listener_service_notif_relay)
            AppMode.SPEAKER_ONLY -> localized.getString(R.string.listener_service_notif_single)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(localized.getString(R.string.listener_service_notif_title))
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "paysound_listener_channel"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_STOP = "com.gustirafi.dentiq.STOP_LISTENER_SERVICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, ListenerForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ListenerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
