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
import com.gustirafi.dentiq.data.RelayConnectionState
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

class SpeakerRelayService : Service() {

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
        val notification = buildNotification(app.relayManager.connectionState.value, app.prefsRepo.relayConfig.value.roomId)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!app.prefsRepo.relayConfig.value.isPaired ||
            app.prefsRepo.appMode.value != com.gustirafi.dentiq.data.AppMode.SPEAKER_ONLY
        ) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        _isRunning.value = true
        app.relayManager.start(subscribeToPayments = true)

        stateJob?.cancel()
        stateJob = serviceScope.launch {
            combine(
                app.relayManager.connectionState,
                app.prefsRepo.appLanguage
            ) { state, _ -> state }.collect { state ->
                val roomId = app.prefsRepo.relayConfig.value.roomId
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(state, roomId))
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        val app = application as? PaySoundApplication
        if (app != null && app.prefsRepo.appMode.value == com.gustirafi.dentiq.data.AppMode.SPEAKER_ONLY) {
            app.relayManager.stop()
        }
        _isRunning.value = false
        stateJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopSelfCleanly() {
        val app = application as PaySoundApplication
        app.relayManager.stop()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val app = application as PaySoundApplication
        val localized = withAppLanguage(app.prefsRepo.appLanguage.value)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = localized.getString(R.string.service_channel_desc)
            setShowBadge(false)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(state: RelayConnectionState, roomId: String): Notification {
        val app = application as PaySoundApplication
        val localized = withAppLanguage(app.prefsRepo.appLanguage.value)

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SpeakerRelayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = when (state) {
            RelayConnectionState.Connected -> localized.getString(R.string.service_notif_connected, roomId)
            RelayConnectionState.Connecting -> localized.getString(R.string.service_notif_connecting, roomId)
            RelayConnectionState.Disconnected -> localized.getString(R.string.service_notif_disconnected)
            is RelayConnectionState.Error -> localized.getString(R.string.service_notif_error, state.message)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(localized.getString(R.string.service_notif_title))
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, localized.getString(R.string.action_stop), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "paysound_speaker_channel"
        private const val NOTIFICATION_ID = 4101
        private const val ACTION_STOP = "com.gustirafi.dentiq.STOP_SPEAKER_SERVICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, SpeakerRelayService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SpeakerRelayService::class.java)
            context.stopService(intent)
        }
    }
}
