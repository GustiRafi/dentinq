package com.gustirafi.gopaysoundlistener.ui.screens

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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.gopaysoundlistener.audio.PlaybackState
import com.gustirafi.gopaysoundlistener.audio.TtsStatus
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.AudioConfig
import com.gustirafi.gopaysoundlistener.data.MerchantRule
import com.gustirafi.gopaysoundlistener.data.PaymentEvent
import com.gustirafi.gopaysoundlistener.data.RelayConfig
import com.gustirafi.gopaysoundlistener.data.RelayConnectionState
import com.gustirafi.gopaysoundlistener.parser.InstalledAppsHelper
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.ui.components.MerchantLogo
import com.gustirafi.gopaysoundlistener.ui.components.PairingSectionCard
import com.gustirafi.gopaysoundlistener.ui.components.PaySoundAppLogo
import com.gustirafi.gopaysoundlistener.ui.components.SimulatePaymentDialog
import com.gustirafi.gopaysoundlistener.ui.theme.AmberWarning
import com.gustirafi.gopaysoundlistener.ui.theme.CleanBottomSheet
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.CompactEmptyStateRow
import com.gustirafi.gopaysoundlistener.ui.theme.GreenSuccess
import com.gustirafi.gopaysoundlistener.ui.theme.LimeChip
import com.gustirafi.gopaysoundlistener.ui.theme.LimeDeep
import com.gustirafi.gopaysoundlistener.ui.theme.LimeHero
import com.gustirafi.gopaysoundlistener.ui.theme.LimeSoft
import com.gustirafi.gopaysoundlistener.ui.theme.PositiveGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemHealthState(
    val notificationListenerGranted: Boolean,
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
    var showSimulateDialog by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }

    val enabledRules = remember(rules) { rules.filter { it.enabled && it.packageNames.isNotEmpty() } }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val needsAttention = (mode != AppMode.SPEAKER_ONLY && !health.notificationListenerGranted) ||
        !health.postNotificationsGranted ||
        !health.batteryOptimizationIgnored ||
        (mode != AppMode.LISTENER_ONLY && health.ttsStatus !is TtsStatus.Ready)

    val topMerchants = remember(enabledRules) {
        val distinctBrand = enabledRules.distinctBy { shortMerchantLabel(it.displayName) }
        (distinctBrand + enabledRules).distinctBy { it.id }.take(5)
    }
    val topIcons = remember(topMerchants) {
        topMerchants.associate { it.id to InstalledAppsHelper.loadIconForPackages(context, it.packageNames) }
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
                            text = "Selamat Datang",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "PaySound",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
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
                        contentDescription = "Status & Izin",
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
                                .background(AmberWarning)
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
                isPlayingSound = playbackState is PlaybackState.Playing,
                onTestSound = onTestSound,
                onOpenSimulate = { showSimulateDialog = true },
                onOpenModeSheet = { showModeSheet = true },
                onToggleSpeakerService = onToggleSpeakerService
            )
        }

        // 3. Urgent Permission Banner (only if Notification Access is missing in Listener/1HP mode)
        if (mode != AppMode.SPEAKER_ONLY && !health.notificationListenerGranted) {
            item {
                CleanCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = LimeSoft,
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
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning)
                            Column {
                                Text(
                                    text = "Akses Notifikasi Belum Aktif",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LimeDeep
                                )
                                Text(
                                    text = "Aktifkan agar pembayaran masuk terbaca.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LimeDeep.copy(alpha = 0.78f)
                                )
                            }
                        }
                        Button(
                            onClick = onOpenNotificationListenerSettings,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Aktifkan", fontWeight = FontWeight.SemiBold)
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
                    onGenerateNew = onGeneratePairing,
                    onApplyPairingCode = onApplyPairingCode,
                    onReconnect = onReconnectRelay
                )
            }
        }

        // 5. Aplikasi Didengarkan (5 Circular Icons Row)
        if (mode != AppMode.SPEAKER_ONLY) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeaderRow(
                        title = "Aplikasi Didengarkan",
                        actionText = "Lihat semua",
                        onActionClick = onNavigateToApps
                    )

                    when {
                        topMerchants.isEmpty() -> {
                            CompactEmptyStateRow(
                                icon = Icons.Outlined.Apps,
                                message = "Belum ada merchant aktif. Ketuk 'Lihat semua' untuk mengaktifkan."
                            )
                        }
                        topMerchants.size == 1 -> {
                            val singleRule = topMerchants.first()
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
                                        iconBitmap = topIcons[singleRule.id],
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
                                            text = "${singleRule.category.label} • Aktif didengarkan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = LimeSoft,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "+ Tambah",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LimeDeep,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        topMerchants.size < 5 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                topMerchants.forEach { rule ->
                                    HomeMerchantCircleItem(
                                        rule = rule,
                                        iconBitmap = topIcons[rule.id],
                                        onClick = onNavigateToApps,
                                        modifier = Modifier.width(62.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .width(62.dp)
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
                                            .background(LimeSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Tambah merchant",
                                            tint = LimeDeep,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = "Tambah",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                topMerchants.forEach { rule ->
                                    HomeMerchantCircleItem(
                                        rule = rule,
                                        iconBitmap = topIcons[rule.id],
                                        onClick = onNavigateToApps,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Pembayaran Terbaru
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeaderRow(
                    title = "Pembayaran Terbaru",
                    actionText = "Lihat semua",
                    onActionClick = onNavigateToHistory
                )

                val latest = events.take(3)
                if (latest.isEmpty()) {
                    CompactEmptyStateRow(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        message = "Belum ada transaksi. Tekan 'Simulasi' di atas untuk mencoba suara."
                    )
                } else {
                    latest.forEachIndexed { idx, ev ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        val isPlayingThis = playbackState is PlaybackState.Playing &&
                            playbackState.eventId == ev.eventId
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
                                        "${timeFmt.format(Date(ev.timestamp))} • Memutar..."
                                    } else {
                                        "${timeFmt.format(Date(ev.timestamp))} • Dibacakan"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPlayingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = ev.formattedAmount.takeIf { it.isNotBlank() }?.let { "+$it" } ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = PositiveGreen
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = LimeHero
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "PEMASUKAN HARI INI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = LimeDeep.copy(alpha = 0.85f)
                )
                Text(
                    text = PaymentNotificationParser.formatRupiah(todayTotalAmount),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF111827)
                )
            }

            // 3 Action Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (mode != AppMode.LISTENER_ONLY) {
                    HeroActionPill(
                        icon = if (isPlayingSound) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                        label = if (isPlayingSound) "Memutar..." else "Test Suara",
                        onClick = onTestSound,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (mode == AppMode.SPEAKER_ONLY) {
                    HeroActionPill(
                        icon = if (health.speakerServiceRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        label = if (health.speakerServiceRunning) "Hentikan" else "Jalankan",
                        onClick = { onToggleSpeakerService(!health.speakerServiceRunning) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    HeroActionPill(
                        icon = Icons.Default.NotificationsActive,
                        label = "Simulasi",
                        onClick = onOpenSimulate,
                        modifier = Modifier.weight(1f)
                    )
                }

                val modeShort = when (mode) {
                    AppMode.SINGLE_DEVICE -> "1 HP"
                    AppMode.LISTENER_ONLY -> "Listener"
                    AppMode.SPEAKER_ONLY -> "Speaker"
                }
                val modeIcon = when (mode) {
                    AppMode.SINGLE_DEVICE -> Icons.Default.Smartphone
                    AppMode.LISTENER_ONLY -> Icons.Default.Devices
                    AppMode.SPEAKER_ONLY -> Icons.Default.Speaker
                }
                HeroActionPill(
                    icon = modeIcon,
                    label = modeShort,
                    onClick = onOpenModeSheet
                )
            }

            // Inner Mode & Status Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = LimeSoft
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MODE & STATUS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = LimeDeep.copy(alpha = 0.85f)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(LimeDeep)
                                .clickable { onOpenModeSheet() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Ubah Mode",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (statusLabel, dotColor) = when {
                            mode == AppMode.SINGLE_DEVICE && health.notificationListenerGranted -> "Aktif" to GreenSuccess
                            mode == AppMode.SINGLE_DEVICE -> "Perlu Izin" to AmberWarning
                            connectionState is RelayConnectionState.Connected -> "Terhubung" to GreenSuccess
                            connectionState is RelayConnectionState.Connecting -> "Konek..." to AmberWarning
                            else -> "Terputus" to AmberWarning
                        }
                        StatusWhitePill(label = statusLabel, dotColor = dotColor)
                        StatusWhitePill(label = "$todayCount Transaksi")
                        StatusWhitePill(label = audioConfig.chimeSound.label)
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = LimeChip,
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
                tint = LimeDeep,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = LimeDeep,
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
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White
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
                color = LimeDeep,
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
            color = PositiveGreen,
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
                text = "Pilih Mode Perangkat",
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
                    containerColor = if (selected) LimeSoft else MaterialTheme.colorScheme.surfaceVariant,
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
                                text = option.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Aktif",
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
                    Text(if (speakerRunning) "Hentikan Layanan Speaker" else "Jalankan Layanan Speaker")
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
                text = "Status Izin & Sistem",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (mode != AppMode.SPEAKER_ONLY) {
                HealthItemRow(
                    title = "Akses Notifikasi",
                    subtitle = if (health.notificationListenerGranted) "Aktif" else "Wajib agar notifikasi pembayaran terbaca.",
                    ok = health.notificationListenerGranted,
                    actionLabel = "Atur",
                    onAction = onOpenNotificationListenerSettings
                )
            }
            HealthItemRow(
                title = "Izin Tampilkan Notifikasi",
                subtitle = if (health.postNotificationsGranted) "Aktif" else "Diperlukan layanan Speaker latar belakang.",
                ok = health.postNotificationsGranted,
                actionLabel = "Izinkan",
                onAction = onRequestPostNotificationPermission
            )
            HealthItemRow(
                title = "Optimasi Baterai",
                subtitle = if (health.batteryOptimizationIgnored) "Dikecualikan (Stabil)" else "Disarankan dikecualikan agar tidak telat.",
                ok = health.batteryOptimizationIgnored,
                actionLabel = "Atur",
                onAction = onOpenBatterySettings
            )
            HealthItemRow(
                title = "Suara TTS Bahasa Indonesia",
                subtitle = when (val st = health.ttsStatus) {
                    TtsStatus.Ready -> "Siap"
                    TtsStatus.IndonesianNotInstalled -> "Paket suara Indonesia belum terpasang."
                    TtsStatus.Initializing -> "Menyiapkan mesin TTS..."
                    is TtsStatus.Error -> st.message
                },
                ok = health.ttsStatus is TtsStatus.Ready,
                actionLabel = "Cek TTS",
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
                    color = if (ok) GreenSuccess else AmberWarning
                )
            }
            if (ok) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = GreenSuccess)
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
    val first = name.substringBefore("/").trim()
    return when {
        first.contains("GoPay", ignoreCase = true) -> "GoPay"
        first.contains("DANA", ignoreCase = true) -> "DANA"
        first.contains("OVO", ignoreCase = true) -> "OVO"
        first.contains("Shopee", ignoreCase = true) -> "Shopee"
        first.contains("BCA", ignoreCase = true) -> "BCA"
        first.contains("BRI", ignoreCase = true) -> "BRI"
        first.contains("Mandiri", ignoreCase = true) -> "Mandiri"
        first.contains("BNI", ignoreCase = true) -> "BNI"
        else -> first.substringBefore(" ").take(8)
    }
}
