package com.gustirafi.gopaysoundlistener

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.DeliveryStatus
import com.gustirafi.gopaysoundlistener.data.MerchantRule
import com.gustirafi.gopaysoundlistener.data.PaymentEvent
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.service.SpeakerRelayService
import com.gustirafi.gopaysoundlistener.ui.screens.AppsScreen
import com.gustirafi.gopaysoundlistener.ui.screens.HistoryScreen
import com.gustirafi.gopaysoundlistener.ui.screens.HomeScreen
import com.gustirafi.gopaysoundlistener.ui.screens.SettingsScreen
import com.gustirafi.gopaysoundlistener.ui.screens.SystemHealthState
import com.gustirafi.gopaysoundlistener.ui.theme.PaySoundTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as PaySoundApplication

        setContent {
            val darkTheme = isSystemInDarkTheme()
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
            }
            PaySoundTheme(darkTheme = darkTheme) {
                PaySoundRootScreen(
                    app = app,
                    checkNotificationAccess = ::isNotificationListenerEnabled,
                    checkPostNotificationPermission = ::hasPostNotificationsPermission,
                    checkBatteryOptimizationIgnored = ::isIgnoringBatteryOptimizations,
                    openNotificationListenerSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    openBatterySettings = { openBatteryOptimizationSettings() },
                    openTtsSettings = { openAndroidTtsSettings() }
                )
            }
        }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val cn = ComponentName(this, PaymentNotificationListener::class.java)
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: ""
        return flat.contains(cn.flattenToString())
    }

    private fun hasPostNotificationsPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun openBatteryOptimizationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }.onFailure {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun openAndroidTtsSettings() {
        runCatching {
            startActivity(Intent("com.android.settings.TTS_SETTINGS"))
        }.onFailure {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}

private enum class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    APPS("Aplikasi", Icons.Filled.Apps, Icons.Outlined.Apps),
    HISTORY("Riwayat", Icons.Filled.History, Icons.Outlined.History),
    SETTINGS("Pengaturan", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
private fun PaySoundRootScreen(
    app: PaySoundApplication,
    checkNotificationAccess: () -> Boolean,
    checkPostNotificationPermission: () -> Boolean,
    checkBatteryOptimizationIgnored: () -> Boolean,
    openNotificationListenerSettings: () -> Unit,
    openBatterySettings: () -> Unit,
    openTtsSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentTab by remember { mutableIntStateOf(0) }

    val mode by app.prefsRepo.appMode.collectAsState()
    val rules by app.prefsRepo.merchantRules.collectAsState()
    val relayConfig by app.prefsRepo.relayConfig.collectAsState()
    val audioConfig by app.prefsRepo.audioConfig.collectAsState()
    val filterConfig by app.prefsRepo.filterConfig.collectAsState()
    val events by app.historyStore.events.collectAsState()
    val rawLogs by NotificationLog.entriesFlow.collectAsState()
    val connectionState by app.relayManager.connectionState.collectAsState()
    val ttsStatus by app.announcer.ttsStatus.collectAsState()
    val availableVoices by app.announcer.availableVoices.collectAsState()
    val playbackState by app.announcer.playbackState.collectAsState()
    val speakerRunning by SpeakerRelayService.isRunning.collectAsState()

    var listenerGranted by remember { mutableStateOf(checkNotificationAccess()) }
    var postNotifGranted by remember { mutableStateOf(checkPostNotificationPermission()) }
    var batteryIgnored by remember { mutableStateOf(checkBatteryOptimizationIgnored()) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        postNotifGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerGranted = checkNotificationAccess()
                postNotifGranted = checkPostNotificationPermission()
                batteryIgnored = checkBatteryOptimizationIgnored()
                app.announcer.reinitializeTts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val (todayCount, todayTotalAmount) = remember(events) {
        app.historyStore.todayStats(events)
    }

    val health = SystemHealthState(
        notificationListenerGranted = listenerGranted,
        postNotificationsGranted = postNotifGranted,
        batteryOptimizationIgnored = batteryIgnored,
        ttsStatus = ttsStatus,
        speakerServiceRunning = speakerRunning
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    NavTab.entries.forEachIndexed { index, tab ->
                        val selected = currentTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = index },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            when (NavTab.entries[currentTab]) {
                NavTab.HOME -> HomeScreen(
                    mode = mode,
                    rules = rules,
                    events = events,
                    todayCount = todayCount,
                    todayTotalAmount = todayTotalAmount,
                    relayConfig = relayConfig,
                    connectionState = connectionState,
                    playbackState = playbackState,
                    health = health,
                    onSelectMode = { selected -> app.prefsRepo.setAppMode(selected) },
                    onTestSound = { app.announcer.enqueueTest() },
                    onSimulatePayment = { rule: MerchantRule, amount: Long ->
                        val event = PaymentEvent(
                            merchantId = rule.id,
                            merchantName = rule.displayName,
                            packageName = rule.packageNames.firstOrNull() ?: "simulasi.app",
                            amount = amount,
                            formattedAmount = PaymentNotificationParser.formatRupiah(amount),
                            rawTitle = rule.displayName,
                            rawText = "Simulasi pembayaran masuk sebesar ${PaymentNotificationParser.formatRupiah(amount)}",
                            timestamp = System.currentTimeMillis(),
                            sourceDeviceName = relayConfig.deviceName,
                            deliveryStatus = if (mode == AppMode.LISTENER_ONLY) {
                                DeliveryStatus.PENDING
                            } else {
                                DeliveryStatus.LOCAL_ONLY
                            },
                            isSimulation = true
                        )
                        when (mode) {
                            AppMode.SINGLE_DEVICE -> app.announcer.enqueuePayment(event, rule.customSpeechTemplate)
                            AppMode.LISTENER_ONLY -> {
                                app.relayManager.publishPayment(event)
                                if (relayConfig.playLocalSoundInListenerMode) {
                                    app.announcer.enqueuePayment(event, rule.customSpeechTemplate)
                                }
                                Toast.makeText(context, "Simulasi dikirim ke Speaker", Toast.LENGTH_SHORT).show()
                            }
                            AppMode.SPEAKER_ONLY -> app.announcer.enqueuePayment(event)
                        }
                    },
                    onToggleSpeakerService = { start ->
                        if (start) SpeakerRelayService.start(context)
                        else SpeakerRelayService.stop(context)
                    },
                    onOpenNotificationListenerSettings = openNotificationListenerSettings,
                    onRequestPostNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenBatterySettings = openBatterySettings,
                    onOpenTtsSettings = openTtsSettings,
                    onGeneratePairing = {
                        app.prefsRepo.generateNewPairing()
                        Toast.makeText(context, "Kode pairing baru dibuat", Toast.LENGTH_SHORT).show()
                    },
                    onApplyPairingCode = { code -> app.prefsRepo.applyPairingCode(code) },
                    onReconnectRelay = {
                        app.relayManager.restartIfRunning(subscribeToPayments = mode == AppMode.SPEAKER_ONLY)
                    },
                    onNavigateToApps = { currentTab = NavTab.APPS.ordinal },
                    onNavigateToHistory = { currentTab = NavTab.HISTORY.ordinal }
                )

                NavTab.APPS -> AppsScreen(
                    rules = rules,
                    parser = app.parser,
                    onToggleRule = { id, enabled -> app.prefsRepo.toggleMerchant(id, enabled) },
                    onUpdateRule = { rule -> app.prefsRepo.updateMerchantRule(rule) },
                    onAddCustomApp = { name, pkg -> app.prefsRepo.addCustomAppRule(name, pkg) },
                    onRemoveCustomRule = { id -> app.prefsRepo.removeCustomRule(id) }
                )

                NavTab.HISTORY -> HistoryScreen(
                    events = events,
                    rawLogs = rawLogs,
                    monitoredPackages = rules.flatMap { it.packageNames }.toSet(),
                    playbackState = playbackState,
                    onReplaySound = { event -> app.announcer.enqueuePayment(event) },
                    onClearHistory = { app.historyStore.clear() },
                    onClearRawLogs = { NotificationLog.clear() },
                    onMonitorPackage = { pkg ->
                        val shortName = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                        app.prefsRepo.addCustomAppRule(shortName, pkg)
                    }
                )

                NavTab.SETTINGS -> SettingsScreen(
                    audioConfig = audioConfig,
                    filterConfig = filterConfig,
                    relayConfig = relayConfig,
                    availableVoices = availableVoices,
                    playbackState = playbackState,
                    onUpdateAudio = { transform -> app.prefsRepo.updateAudioConfig(transform) },
                    onUpdateFilter = { transform -> app.prefsRepo.updateFilterConfig(transform) },
                    onUpdateRelay = { transform -> app.prefsRepo.updateRelayConfig(transform) },
                    onPreviewChime = { option, uri -> app.announcer.previewChime(option, uri) },
                    onPreviewVoice = { voiceName -> app.announcer.previewVoice(voiceName) },
                    onTestSound = { app.announcer.enqueueTest() },
                    onOpenTtsSettings = openTtsSettings
                )
            }
        }
    }
}
