package com.gustirafi.gopaysoundlistener.service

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
import com.gustirafi.gopaysoundlistener.MainActivity
import com.gustirafi.gopaysoundlistener.PaySoundApplication
import com.gustirafi.gopaysoundlistener.R
import com.gustirafi.gopaysoundlistener.data.RelayConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

        _isRunning.value = true
        app.relayManager.start(subscribeToPayments = true)

        stateJob?.cancel()
        stateJob = serviceScope.launch {
            app.relayManager.connectionState.collect { state ->
                val roomId = app.prefsRepo.relayConfig.value.roomId
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(state, roomId))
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
        val app = application as PaySoundApplication
        app.relayManager.stop()
        _isRunning.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Mode Speaker Aktif",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Menjaga koneksi internet agar suara pembayaran dapat diterima saat layar mati"
            setShowBadge(false)
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(state: RelayConnectionState, roomId: String): Notification {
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
            RelayConnectionState.Connected -> "Terhubung • Room $roomId siap menerima suara"
            RelayConnectionState.Connecting -> "Menghubungkan ke relay ($roomId)..."
            RelayConnectionState.Disconnected -> "Terputus • Menunggu jaringan"
            is RelayConnectionState.Error -> "Gangguan relay: ${state.message}"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("PaySound Speaker Aktif")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Hentikan", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "paysound_speaker_channel"
        private const val NOTIFICATION_ID = 4101
        private const val ACTION_STOP = "com.gustirafi.gopaysoundlistener.STOP_SPEAKER_SERVICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, SpeakerRelayService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SpeakerRelayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
