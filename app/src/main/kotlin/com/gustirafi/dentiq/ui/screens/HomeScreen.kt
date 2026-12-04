package com.gustirafi.dentiq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.audio.PlaybackState
import com.gustirafi.dentiq.audio.TtsStatus
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.data.AudioConfig
import com.gustirafi.dentiq.data.MerchantRule
import com.gustirafi.dentiq.data.PaymentEvent
import com.gustirafi.dentiq.data.RelayConfig
import com.gustirafi.dentiq.data.RelayConnectionState
import com.gustirafi.dentiq.parser.InstalledAppsHelper
import com.gustirafi.dentiq.parser.PaymentNotificationParser
import com.gustirafi.dentiq.ui.components.MerchantLogo
import com.gustirafi.dentiq.ui.components.PairingSectionCard
import com.gustirafi.dentiq.ui.components.PaySoundAppLogo
import com.gustirafi.dentiq.ui.components.SimulatePaymentDialog
import com.gustirafi.dentiq.ui.i18n.localizedDescription
import com.gustirafi.dentiq.ui.i18n.localizedLabel
import com.gustirafi.dentiq.ui.i18n.localizedShortTitle
import com.gustirafi.dentiq.ui.i18n.localizedTitle
import com.gustirafi.dentiq.ui.theme.CleanBottomSheet
import com.gustirafi.dentiq.ui.theme.CleanCard
import com.gustirafi.dentiq.ui.theme.CompactEmptyStateRow
import com.gustirafi.dentiq.ui.theme.LocalPaySoundExtraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemHealthState(
    val notificationListenerGranted: Boolean,
    val listenerConnected: Boolean = true,
    val listenerDiagnosticText: String? = null,
    val postNotificationsGranted: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val ttsStatus: TtsStatus,
    val speakerServiceRunning: Boolean
)

@Composable
fun HomeScreen(
    mode: AppMode,
    rules: List<MerchantRule>,
    events: List<PaymentEvent>,
    todayCount: Int,
    todayTotalAmount: Long,
    audioConfig: AudioConfig,
    relayConfig: RelayConfig,
    connectionState: RelayConnectionState,
    connectedSpeakers: Map<String, String>,
    playbackState: PlaybackState,
    health: SystemHealthState,
    onSelectMode: (AppMode) -> Unit,
    onTestSound: () -> Unit,
    onSimulatePayment: (MerchantRule, Long) -> Unit,
    onReplaySound: (PaymentEvent) -> Unit,
    onToggleSpeakerService: (Boolean) -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onGeneratePairing: () -> Unit,
    onApplyPairingCode: (String) -> Result<RelayConfig>,
    onReconnectRelay: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    val context = LocalContext.current
    val extraColors = LocalPaySoundExtraColors.current
    var showSimulateDialog by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }

    // Always reflect the latest enabled rules; show custom apps first so newly added apps are visible right away
    val enabledRules = remember(rules) {
        val active = rules.filter { it.enabled && it.packageNames.isNotEmpty() }
        val custom = active.filter { it.isCustom }.reversed()
        val builtIn = active.filterNot { it.isCustom }
        custom + builtIn
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val needsAttention = (mode != AppMode.SPEAKER_ONLY && (!health.notificationListenerGranted || !health.listenerConnected)) ||
        !health.postNotificationsGranted ||
        !health.batteryOptimizationIgnored ||
        (mode != AppMode.LISTENER_ONLY && health.ttsStatus !is TtsStatus.Ready)

    val merchantIcons = remember(enabledRules) {
        enabledRules.associate { it.id to InstalledAppsHelper.loadIconForPackages(context, it.packageNames) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaySoundAppLogo(size = 40.dp)
                    Column {
                        Text(
                            text = "dentinq",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(R.string.home_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { showHealthSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.home_status_permissions_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                    if (needsAttention) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(9.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(extraColors.warningColor)
                        )
                    }
                }
            }
        }

        // 2. Signature Lime Hero Card
        item {
            HeroLimeCard(
                mode = mode,
                todayCount = todayCount,
                todayTotalAmount = todayTotalAmount,
                audioConfig = audioConfig,
                health = health,
                connectionState = connectionState,
                isPlayingSound = playbackState is PlaybackState.Playing && playbackState.isTest,
                onTestSound = onTestSound,
                onOpenSimulate = { showSimulateDialog = true },
                onOpenModeSheet = { showModeSheet = true },
                onToggleSpeakerService = onToggleSpeakerService
            )
        }

        // 3. Urgent Permission Banner (if Notification Access is missing or disconnected in Listener/1HP mode)
        if (mode != AppMode.SPEAKER_ONLY && (!health.notificationListenerGranted || !health.listenerConnected)) {
            item {
                CleanCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    cornerRadius = 16.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = extraColors.warningColor
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.home_notif_access_inactive_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (!health.notificationListenerGranted) {
                                        stringResource(R.string.home_notif_access_inactive_desc)
                                    } else {
                                        stringResource(R.string.health_notif_access_disconnected)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Button(
                            onClick = onOpenNotificationListenerSettings,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                if (!health.notificationListenerGranted) {
                                    stringResource(R.string.action_enable)
                                } else {
                                    stringResource(R.string.action_configure)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 4. Pairing Card for 2-Phone Modes
        if (mode != AppMode.SINGLE_DEVICE) {
            item {
                PairingSectionCard(
                    mode = mode,
                    relayConfig = relayConfig,
                    connectionState = connectionState,
                    connectedSpeakers = connectedSpeakers,
                    onGenerateNew = onGeneratePairing,
                    onApplyPairingCode = onApplyPairingCode,
                    onReconnect = onReconnectRelay
                )
            }
        }

        // 5. Listened Apps (Live auto-updating row)
        if (mode != AppMode.SPEAKER_ONLY) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderRow(
                        title = stringResource(R.string.home_listened_apps_title, enabledRules.size),
                        actionText = stringResource(R.string.action_see_all),
                        onActionClick = onNavigateToApps
                    )

                    when {
                        enabledRules.isEmpty() -> {
                            CompactEmptyStateRow(
                                icon = Icons.Outlined.Apps,
                                message = stringResource(R.string.home_listened_apps_empty)
                            )
                        }
                        enabledRules.size == 1 -> {
                            val singleRule = enabledRules.first()
                            CleanCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onNavigateToApps() },
                                cornerRadius = 16.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MerchantLogo(
                                        merchantId = singleRule.id,
                                        displayName = singleRule.displayName,
                                        iconBitmap = merchantIcons[singleRule.id],
                                        size = 44.dp,
                                        cornerRadius = 999.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = singleRule.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.home_single_merchant_active,
                                                singleRule.category.localizedLabel()
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_add_plus),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(enabledRules, key = { it.id }) { rule ->
                                    HomeMerchantCircleItem(
                                        rule = rule,
                                        iconBitmap = merchantIcons[rule.id],
                                        onClick = onNavigateToApps,
                                        modifier = Modifier.width(66.dp)
                                    )
                                }
                                item(key = "add_merchant_action") {
                                    Column(
                                        modifier = Modifier
                                            .width(66.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onNavigateToApps() }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = stringResource(R.string.home_add_merchant_cd),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.action_add),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Recent Payments
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = stringResource(R.string.home_recent_payments),
                    actionText = stringResource(R.string.action_see_all),
                    onActionClick = onNavigateToHistory
                )

                val latest = events.take(3)
                if (latest.isEmpty()) {
                    CompactEmptyStateRow(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        message = stringResource(R.string.home_recent_payments_empty)
                    )
                } else {
                    latest.forEachIndexed { idx, ev ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        val isPlayingThis = playbackState is PlaybackState.Playing &&
                            playbackState.eventId == ev.eventId
                        val eventIcon = remember(ev.packageName) {
                            InstalledAppsHelper.loadIconForPackages(context, listOf(ev.packageName))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onReplaySound(ev) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MerchantLogo(
                                merchantId = ev.merchantId,
                                displayName = ev.merchantName,
                                iconBitmap = eventIcon,
                                size = 42.dp,
                                cornerRadius = 999.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ev.merchantName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isPlayingThis) {
                                        "${timeFmt.format(Date(ev.timestamp))} • ${stringResource(R.string.home_playing)}"
                                    } else {
                                        "${timeFmt.format(Date(ev.timestamp))} • ${stringResource(R.string.home_status_spoken)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPlayingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = ev.formattedAmount.takeIf { it.isNotBlank() }?.let { "+$it" } ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = extraColors.positiveAmount
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSimulateDialog) {
        SimulatePaymentDialog(
            rules = rules,
            onDismiss = { showSimulateDialog = false },
            onSimulate = onSimulatePayment
        )
    }

    if (showModeSheet) {
        ModePickerSheet(
            selectedMode = mode,
            speakerRunning = health.speakerServiceRunning,
            onSelectMode = {
                onSelectMode(it)
                showModeSheet = false
            },
            onToggleSpeakerService = onToggleSpeakerService,
            onDismiss = { showModeSheet = false }
        )
    }

    if (showHealthSheet) {
        SystemHealthSheet(
            mode = mode,
            health = health,
            onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
            onRequestPostNotificationPermission = onRequestPostNotificationPermission,
            onOpenBatterySettings = onOpenBatterySettings,
            onOpenTtsSettings = onOpenTtsSettings,
            onDismiss = { showHealthSheet = false }
        )
    }
}

@Composable
private fun HeroLimeCard(
    mode: AppMode,
    todayCount: Int,
    todayTotalAmount: Long,
    audioConfig: AudioConfig,
    health: SystemHealthState,
    connectionState: RelayConnectionState,
    isPlayingSound: Boolean,
    onTestSound: () -> Unit,
    onOpenSimulate: () -> Unit,
    onOpenModeSheet: () -> Unit,
    onToggleSpeakerService: (Boolean) -> Unit
) {
    val extraColors = LocalPaySoundExtraColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = extraColors.heroCardBg
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.home_today_income),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = extraColors.heroTitleColor
                )
                Text(
                    text = PaymentNotificationParser.formatRupiah(todayTotalAmount),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = extraColors.heroAmountColor
                )
            }

            // 3 Action Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (mode != AppMode.LISTENER_ONLY) {
                    HeroActionPill(
                        icon = if (isPlayingSound) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        label = if (isPlayingSound) {
                            stringResource(R.string.action_stop)
                        } else {
                            stringResource(R.string.home_test_sound)
                        },
                        onClick = onTestSound,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (mode == AppMode.SPEAKER_ONLY) {
                    HeroActionPill(
                        icon = if (health.speakerServiceRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        label = if (health.speakerServiceRunning) {
                            stringResource(R.string.action_stop)
                        } else {
                            stringResource(R.string.action_start)
                        },
                        onClick = { onToggleSpeakerService(!health.speakerServiceRunning) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    HeroActionPill(
                        icon = Icons.Default.NotificationsActive,
                        label = stringResource(R.string.home_simulate),
                        onClick = onOpenSimulate,
                        modifier = Modifier.weight(1f)
                    )
                }

                val modeIcon = when (mode) {
                    AppMode.SINGLE_DEVICE -> Icons.Default.Smartphone
                    AppMode.LISTENER_ONLY -> Icons.Default.Devices
                    AppMode.SPEAKER_ONLY -> Icons.Default.Speaker
                }
                HeroActionPill(
                    icon = modeIcon,
                    label = mode.localizedShortTitle(),
                    onClick = onOpenModeSheet
                )
            }

            // Inner Mode & Status Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = extraColors.heroInnerPanelBg
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_mode_and_status),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = extraColors.heroTitleColor
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (statusLabel, dotColor) = when {
                            mode == AppMode.SINGLE_DEVICE && health.notificationListenerGranted ->
                                stringResource(R.string.home_status_active) to extraColors.successColor
                            mode == AppMode.SINGLE_DEVICE ->
                                stringResource(R.string.home_status_needs_permission) to extraColors.warningColor
                            connectionState is RelayConnectionState.Connected ->
                                stringResource(R.string.home_status_connected) to extraColors.successColor
                            connectionState is RelayConnectionState.Connecting ->
                                stringResource(R.string.home_status_connecting) to extraColors.warningColor
                            else ->
                                stringResource(R.string.home_status_disconnected) to extraColors.warningColor
                        }
                        StatusWhitePill(label = statusLabel, dotColor = dotColor)
                        StatusWhitePill(label = stringResource(R.string.home_transactions_count, todayCount))
                        StatusWhitePill(label = audioConfig.chimeSound.localizedLabel())
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalPaySoundExtraColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = extraColors.heroActionBg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extraColors.heroActionContent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = extraColors.heroActionContent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusWhitePill(
    label: String,
    dotColor: Color? = null
) {
    val extraColors = LocalPaySoundExtraColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = extraColors.statusPillBg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = extraColors.statusPillContent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String,
    onActionClick: () -> Unit
) {
    val extraColors = LocalPaySoundExtraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = actionText,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = extraColors.positiveAmount,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onActionClick() }
                .padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ModePickerSheet(
    selectedMode: AppMode,
    speakerRunning: Boolean,
    onSelectMode: (AppMode) -> Unit,
    onToggleSpeakerService: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    CleanBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.home_pick_mode_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            AppMode.entries.forEach { option ->
                val selected = option == selectedMode
                val icon: ImageVector = when (option) {
                    AppMode.SINGLE_DEVICE -> Icons.Default.Smartphone
                    AppMode.LISTENER_ONLY -> Icons.Default.Devices
                    AppMode.SPEAKER_ONLY -> Icons.Default.Speaker
                }
                CleanCard(
                    onClick = { onSelectMode(option) },
                    cornerRadius = 16.dp,
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.localizedTitle(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = option.localizedDescription(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.home_status_active),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            if (selectedMode == AppMode.SPEAKER_ONLY) {
                Button(
                    onClick = { onToggleSpeakerService(!speakerRunning) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (speakerRunning) {
                            stringResource(R.string.home_stop_speaker_service)
                        } else {
                            stringResource(R.string.home_start_speaker_service)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SystemHealthSheet(
    mode: AppMode,
    health: SystemHealthState,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    CleanBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.health_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (mode != AppMode.SPEAKER_ONLY) {
                HealthItemRow(
                    title = stringResource(R.string.health_notif_access_title),
                    subtitle = when {
                        !health.notificationListenerGranted -> stringResource(R.string.health_notif_access_missing)
                        !health.listenerConnected -> stringResource(R.string.health_notif_access_disconnected)
                        else -> stringResource(R.string.home_status_active)
                    },
                    ok = health.notificationListenerGranted && health.listenerConnected,
                    actionLabel = stringResource(R.string.action_configure),
                    onAction = onOpenNotificationListenerSettings
                )
                health.listenerDiagnosticText?.let { diag ->
                    HealthItemRow(
                        title = stringResource(R.string.health_listener_diag_title),
                        subtitle = diag,
                        ok = health.listenerConnected,
                        actionLabel = stringResource(R.string.action_configure),
                        onAction = onOpenNotificationListenerSettings
                    )
                }
            }
            HealthItemRow(
                title = stringResource(R.string.health_post_notif_title),
                subtitle = if (health.postNotificationsGranted) {
                    stringResource(R.string.home_status_active)
                } else {
                    stringResource(R.string.health_post_notif_missing)
                },
                ok = health.postNotificationsGranted,
                actionLabel = stringResource(R.string.action_allow),
                onAction = onRequestPostNotificationPermission
            )
            HealthItemRow(
                title = stringResource(R.string.health_battery_title),
                subtitle = if (health.batteryOptimizationIgnored) {
                    stringResource(R.string.health_battery_ok)
                } else {
                    stringResource(R.string.health_battery_missing)
                },
                ok = health.batteryOptimizationIgnored,
                actionLabel = stringResource(R.string.action_configure),
                onAction = onOpenBatterySettings
            )
            HealthItemRow(
                title = stringResource(R.string.health_tts_title),
                subtitle = when (val st = health.ttsStatus) {
                    TtsStatus.Ready -> stringResource(R.string.health_tts_ready)
                    TtsStatus.IndonesianNotInstalled -> stringResource(R.string.health_tts_missing)
                    TtsStatus.Initializing -> stringResource(R.string.health_tts_init)
                    is TtsStatus.Error -> st.message
                },
                ok = health.ttsStatus is TtsStatus.Ready,
                actionLabel = stringResource(R.string.health_check_tts),
                onAction = onOpenTtsSettings
            )
        }
    }
}

@Composable
private fun HealthItemRow(
    title: String,
    subtitle: String,
    ok: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val extraColors = LocalPaySoundExtraColors.current
    CleanCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok) extraColors.successColor else extraColors.warningColor
                )
            }
            if (ok) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = extraColors.successColor)
            } else {
                FilledTonalButton(onClick = onAction, shape = RoundedCornerShape(10.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun HomeMerchantCircleItem(
    rule: MerchantRule,
    iconBitmap: android.graphics.Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MerchantLogo(
            merchantId = rule.id,
            displayName = rule.displayName,
            iconBitmap = iconBitmap,
            size = 48.dp,
            cornerRadius = 999.dp
        )
        Text(
            text = shortMerchantLabel(rule.displayName),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun shortMerchantLabel(name: String): String {
    return name.substringBefore("/").trim().ifBlank { name }
}
