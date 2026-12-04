package com.gustirafi.dentiq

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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gustirafi.dentiq.audio.TtsStatus
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.data.DeliveryStatus
import com.gustirafi.dentiq.data.MerchantRule
import com.gustirafi.dentiq.data.PaymentEvent
import com.gustirafi.dentiq.data.ThemeMode
import com.gustirafi.dentiq.parser.PaymentNotificationParser
import com.gustirafi.dentiq.service.ListenerForegroundService
import com.gustirafi.dentiq.service.ListenerGuard
import com.gustirafi.dentiq.service.SpeakerRelayService
import com.gustirafi.dentiq.ui.i18n.ProvideAppLanguage
import com.gustirafi.dentiq.ui.screens.AppsScreen
import com.gustirafi.dentiq.ui.screens.HistoryScreen
import com.gustirafi.dentiq.ui.screens.HomeScreen
import com.gustirafi.dentiq.ui.screens.OnboardingScreen
import com.gustirafi.dentiq.ui.screens.SettingsScreen
import com.gustirafi.dentiq.ui.screens.SystemHealthState
import com.gustirafi.dentiq.ui.theme.PaySoundTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as PaySoundApplication

        setContent {
            val themeMode by app.prefsRepo.themeMode.collectAsState()
            val appLanguage by app.prefsRepo.appLanguage.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            DisposableEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            ProvideAppLanguage(language = appLanguage) {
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
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }.onFailure {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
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
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    APPS(R.string.nav_apps, Icons.Filled.Apps, Icons.Outlined.Apps),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
private fun PaySoundBottomBar(
    tabs: List<NavTab>,
    currentTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentTab == tab
                    val label = stringResource(tab.labelRes)
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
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

    var currentTab by remember { mutableStateOf(NavTab.HOME) }

    val mode by app.prefsRepo.appMode.collectAsState()
    val visibleTabs = remember(mode) {
        if (mode == AppMode.SPEAKER_ONLY) {
            listOf(NavTab.HOME, NavTab.HISTORY, NavTab.SETTINGS)
        } else {
            NavTab.entries
        }
    }
    LaunchedEffect(mode) {
        if (mode == AppMode.SPEAKER_ONLY && currentTab == NavTab.APPS) {
            currentTab = NavTab.HOME
        }
    }
    val themeMode by app.prefsRepo.themeMode.collectAsState()
    val appLanguage by app.prefsRepo.appLanguage.collectAsState()
    val onboardingCompleted by app.prefsRepo.onboardingCompleted.collectAsState()
    val rules by app.prefsRepo.merchantRules.collectAsState()
    val relayConfig by app.prefsRepo.relayConfig.collectAsState()
    val audioConfig by app.prefsRepo.audioConfig.collectAsState()
    val filterConfig by app.prefsRepo.filterConfig.collectAsState()
    val events by app.historyStore.events.collectAsState()
    val connectionState by app.relayManager.connectionState.collectAsState()
    val connectedSpeakers by app.relayManager.connectedSpeakers.collectAsState()
    val branchChannels by app.prefsRepo.branchChannels.collectAsState()
    val branchSpeakers by app.relayManager.branchSpeakers.collectAsState()
    val ttsStatus by app.announcer.ttsStatus.collectAsState()
    val availableVoices by app.announcer.availableVoices.collectAsState()
    val playbackState by app.announcer.playbackState.collectAsState()
    val speakerRunning by SpeakerRelayService.isRunning.collectAsState()
    val listenerConnected by PaymentNotificationListener.isConnected.collectAsState()
    val listenerDiagnostic by PaymentNotificationListener.diagnostic.collectAsState()

    var listenerGranted by remember { mutableStateOf(checkNotificationAccess()) }
    var postNotifGranted by remember { mutableStateOf(checkPostNotificationPermission()) }
    var batteryIgnored by remember { mutableStateOf(checkBatteryOptimizationIgnored()) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        postNotifGranted = granted
    }

    LaunchedEffect(app) {
        app.relayManager.pairingRevokedEvents.collect {
            Toast.makeText(
                context,
                context.getString(R.string.pairing_revoked_toast),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerGranted = checkNotificationAccess()
                postNotifGranted = checkPostNotificationPermission()
                batteryIgnored = checkBatteryOptimizationIgnored()
                if (listenerGranted && app.prefsRepo.appMode.value != AppMode.SPEAKER_ONLY) {
                    if (!PaymentNotificationListener.isConnected.value) {
                        ListenerGuard.requestRebindIfNeeded(context)
                    }
                    if (!ListenerForegroundService.isRunning.value) {
                        runCatching { ListenerForegroundService.start(context) }
                    }
                }
                if (app.announcer.ttsStatus.value !is TtsStatus.Ready) {
                    app.announcer.reinitializeTts()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val (todayCount, todayTotalAmount) = remember(events) {
        app.historyStore.todayStats(events)
    }

    val diagText = buildString {
        append(if (listenerConnected) "Terhubung" else "Belum terhubung")
        append(" • ${listenerDiagnostic.receivedCount} notif terbaca")
        if (listenerDiagnostic.lastOutcome.isNotBlank()) {
            append("\n${listenerDiagnostic.lastOutcome}")
        }
    }

    val health = SystemHealthState(
        notificationListenerGranted = listenerGranted,
        listenerConnected = listenerConnected,
        listenerDiagnosticText = diagText,
        postNotificationsGranted = postNotifGranted,
        batteryOptimizationIgnored = batteryIgnored,
        ttsStatus = ttsStatus,
        speakerServiceRunning = speakerRunning
    )

    if (!onboardingCompleted) {
        OnboardingScreen(
            mode = mode,
            appLanguage = appLanguage,
            notificationAccessGranted = listenerGranted,
            onSelectMode = { selected -> app.prefsRepo.setAppMode(selected) },
            onSelectLanguage = { selected -> app.prefsRepo.setAppLanguage(selected) },
            onOpenNotificationSettings = openNotificationListenerSettings,
            onFinish = { app.prefsRepo.setOnboardingCompleted(true) }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            PaySoundBottomBar(
                tabs = visibleTabs,
                currentTab = currentTab,
                onSelectTab = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            when (currentTab) {
                NavTab.HOME -> HomeScreen(
                    mode = mode,
                    rules = rules,
                    events = events,
                    todayCount = todayCount,
                    todayTotalAmount = todayTotalAmount,
                    audioConfig = audioConfig,
                    relayConfig = relayConfig,
                    connectionState = connectionState,
                    connectedSpeakers = connectedSpeakers,
                    playbackState = playbackState,
                    health = health,
                    onSelectMode = { selected -> app.prefsRepo.setAppMode(selected) },
                    onTestSound = { app.announcer.toggleTest() },
                    onSimulatePayment = { rule: MerchantRule, amount: Long ->
                        val formattedAmt = PaymentNotificationParser.formatRupiah(amount)
                        val event = PaymentEvent(
                            merchantId = rule.id,
                            merchantName = rule.displayName,
                            packageName = rule.packageNames.firstOrNull() ?: "simulasi.app",
                            amount = amount,
                            formattedAmount = formattedAmt,
                            rawTitle = rule.displayName,
                            rawText = context.getString(R.string.simulate_raw_text, formattedAmt),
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
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.simulate_sent_to_speaker),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            AppMode.SPEAKER_ONLY -> app.announcer.enqueuePayment(event)
                        }
                    },
                    onReplaySound = { event -> app.announcer.toggleReplayPayment(event) },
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
                        app.rotateListenerPairing()
                        Toast.makeText(
                            context,
                            context.getString(R.string.pairing_new_generated),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onApplyPairingCode = { code -> app.prefsRepo.applyPairingCode(code) },
                    onReconnectRelay = {
                        if (mode == AppMode.SPEAKER_ONLY && !speakerRunning) {
                            SpeakerRelayService.start(context)
                        } else {
                            app.relayManager.restartIfRunning(subscribeToPayments = mode == AppMode.SPEAKER_ONLY)
                        }
                    },
                    onNavigateToApps = { if (mode != AppMode.SPEAKER_ONLY) currentTab = NavTab.APPS },
                    onNavigateToHistory = { currentTab = NavTab.HISTORY }
                )

                NavTab.APPS -> AppsScreen(
                    rules = rules,
                    parser = app.parser,
                    onNavigateBack = { currentTab = NavTab.HOME },
                    onToggleRule = { id, enabled -> app.prefsRepo.toggleMerchant(id, enabled) },
                    onUpdateRule = { rule -> app.prefsRepo.updateMerchantRule(rule) },
                    onAddCustomApp = { name, pkg -> app.prefsRepo.addCustomAppRule(name, pkg) },
                    onRemoveCustomRule = { id -> app.prefsRepo.removeCustomRule(id) }
                )

                NavTab.HISTORY -> HistoryScreen(
                    events = events,
                    todayCount = todayCount,
                    todayTotalAmount = todayTotalAmount,
                    playbackState = playbackState,
                    onReplaySound = { event -> app.announcer.toggleReplayPayment(event) },
                    onClearHistory = { app.historyStore.clear() }
                )

                NavTab.SETTINGS -> SettingsScreen(
                    mode = mode,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    audioConfig = audioConfig,
                    filterConfig = filterConfig,
                    relayConfig = relayConfig,
                    connectionState = connectionState,
                    health = health,
                    availableVoices = availableVoices,
                    playbackState = playbackState,
                    onSetThemeMode = { selected -> app.prefsRepo.setThemeMode(selected) },
                    onSetAppLanguage = { selected -> app.prefsRepo.setAppLanguage(selected) },
                    onUpdateAudio = { transform -> app.prefsRepo.updateAudioConfig(transform) },
                    onUpdateFilter = { transform -> app.prefsRepo.updateFilterConfig(transform) },
                    onUpdateRelay = { transform -> app.prefsRepo.updateRelayConfig(transform) },
                    onPreviewChime = { option, uri -> app.announcer.togglePreviewChime(option, uri) },
                    onPreviewVoice = { voiceName -> app.announcer.togglePreviewVoice(voiceName) },
                    onTestSound = { app.announcer.toggleTest() },
                    onOpenNotificationListenerSettings = openNotificationListenerSettings,
                    onRequestPostNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenBatterySettings = openBatterySettings,
                    onOpenTtsSettings = openTtsSettings,
                    onReplayOnboarding = { app.prefsRepo.setOnboardingCompleted(false) },
                    merchantCount = rules.size,
                    historyCount = events.size,
                    onCreateBackupBytes = {
                        com.gustirafi.dentiq.data.AppBackupManager.createBackupBytes(app.prefsRepo, app.historyStore)
                    },
                    onParseBackupBytes = { bytes ->
                        com.gustirafi.dentiq.data.AppBackupManager.parseBackupBytes(bytes)
                    },
                    onApplyBackup = { payload ->
                        val res = com.gustirafi.dentiq.data.AppBackupManager.restoreBackup(payload, app.prefsRepo, app.historyStore)
                        app.relayManager.refreshBranchSubscriptions()
                        res
                    },
                    branches = branchChannels,
                    branchSpeakers = branchSpeakers,
                    merchantRules = rules,
                    onAddBranch = { name, keywords, ruleIds ->
                        app.prefsRepo.addBranchChannel(name, keywords, ruleIds)
                        app.relayManager.refreshBranchSubscriptions()
                    },
                    onUpdateBranch = { branch ->
                        app.prefsRepo.updateBranchChannel(branch)
                        app.relayManager.refreshBranchSubscriptions()
                    },
                    onRegenerateBranchCode = { branchId ->
                        val pair = app.prefsRepo.regenerateBranchPairing(branchId)
                        if (pair != null) {
                            app.relayManager.revokeBranchAndRefresh(pair.first)
                        }
                    },
                    onRemoveBranch = { branchId ->
                        val removed = app.prefsRepo.removeBranchChannel(branchId)
                        if (removed != null) {
                            app.relayManager.revokeBranchAndRefresh(removed)
                        }
                    },
                    onTestBranchSound = { branch ->
                        val testEvent = PaymentEvent(
                            merchantId = "simulation",
                            merchantName = branch.name,
                            packageName = context.packageName,
                            amount = 25_000L,
                            formattedAmount = "Rp 25.000",
                            rawTitle = branch.name,
                            rawText = "Tes suara cabang ${branch.name}",
                            timestamp = System.currentTimeMillis(),
                            sourceDeviceName = relayConfig.deviceName,
                            deliveryStatus = DeliveryStatus.PENDING,
                            isSimulation = true,
                            branchName = branch.name
                        )
                        app.relayManager.publishPaymentToBranch(testEvent, branch)
                    }
                )
            }
        }
    }
}
