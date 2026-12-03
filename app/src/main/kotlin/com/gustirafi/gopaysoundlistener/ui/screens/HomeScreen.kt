package com.gustirafi.gopaysoundlistener.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gustirafi.gopaysoundlistener.audio.PlaybackState
import com.gustirafi.gopaysoundlistener.audio.TtsStatus
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.MerchantRule
import com.gustirafi.gopaysoundlistener.data.PaymentEvent
import com.gustirafi.gopaysoundlistener.data.RelayConfig
import com.gustirafi.gopaysoundlistener.data.RelayConnectionState
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.ui.components.MerchantLogo
import com.gustirafi.gopaysoundlistener.ui.components.PairingSectionCard
import com.gustirafi.gopaysoundlistener.ui.components.PaySoundAppLogo
import com.gustirafi.gopaysoundlistener.ui.components.RelayStatusPill
import com.gustirafi.gopaysoundlistener.ui.components.SimulatePaymentDialog
import com.gustirafi.gopaysoundlistener.ui.theme.AmberWarning
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.CompactEmptyStateRow
import com.gustirafi.gopaysoundlistener.ui.theme.EmeraldDeep
import com.gustirafi.gopaysoundlistener.ui.theme.EmeraldPrimary
import com.gustirafi.gopaysoundlistener.ui.theme.GreenSuccess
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    mode: AppMode,
    rules: List<MerchantRule>,
    events: List<PaymentEvent>,
    todayCount: Int,
    todayTotalAmount: Long,
    relayConfig: RelayConfig,
    connectionState: RelayConnectionState,
    playbackState: PlaybackState,
    health: SystemHealthState,
    onSelectMode: (AppMode) -> Unit,
    onTestSound: () -> Unit,
    onSimulatePayment: (MerchantRule, Long) -> Unit,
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
    var showSimulateDialog by remember { mutableStateOf(false) }
    val enabledRules = remember(rules) { rules.filter { it.enabled && it.packageNames.isNotEmpty() } }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal Header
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
                    PaySoundAppLogo(size = 38.dp)
                    Column {
                        Text(
                            text = "PaySound",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (mode != AppMode.SINGLE_DEVICE) {
                    RelayStatusPill(connectionState)
                } else {
                    val ready = health.notificationListenerGranted
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (ready) GreenSuccess else AmberWarning).copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (ready) GreenSuccess else AmberWarning)
                            )
                            Text(
                                text = if (ready) "Aktif" else "Perlu Izin",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ready) GreenSuccess else AmberWarning
                            )
                        }
                    }
                }
            }
        }

        // Modern Gradient Hero Card
        item {
            HeroCard(
                mode = mode,
                todayCount = todayCount,
                todayTotalAmount = todayTotalAmount,
                health = health,
                connectionState = connectionState,
                isPlayingSound = playbackState is PlaybackState.Playing,
                onTestSound = onTestSound,
                onOpenSimulate = { showSimulateDialog = true },
                onToggleSpeakerService = onToggleSpeakerService
            )
        }

        // Compact Segmented Mode Selector
        item {
            ModeSegmentedSelector(
                selectedMode = mode,
                onSelectMode = onSelectMode
            )
        }

        // Permission Checklist (only when items need attention)
        item {
            HealthChecklistCard(
                mode = mode,
                health = health,
                onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                onRequestPostNotificationPermission = onRequestPostNotificationPermission,
                onOpenBatterySettings = onOpenBatterySettings,
                onOpenTtsSettings = onOpenTtsSettings
            )
        }

        // Pairing Card (2-phone mode)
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

        // Monitored Apps Preview
        if (mode != AppMode.SPEAKER_ONLY) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Aplikasi Didengarkan (${enabledRules.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onNavigateToApps() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Atur",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (enabledRules.isEmpty()) {
                            CompactEmptyStateRow(
                                icon = Icons.Outlined.Apps,
                                message = "Belum ada merchant aktif. Ketuk 'Atur' untuk memilih aplikasi.",
                                tint = AmberWarning
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                enabledRules.take(6).forEach { rule ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        onClick = onNavigateToApps
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MerchantLogo(
                                                merchantId = rule.id,
                                                displayName = rule.displayName,
                                                size = 18.dp,
                                                cornerRadius = 5.dp
                                            )
                                            Text(
                                                text = rule.displayName,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                                if (enabledRules.size > 6) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        onClick = onNavigateToApps
                                    ) {
                                        Text(
                                            text = "+${enabledRules.size - 6} lainnya",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pembayaran Terbaru",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onNavigateToHistory) {
                            Text("Semua (${events.size})")
                        }
                    }

                    val latest = events.take(3)
                    if (latest.isEmpty()) {
                        CompactEmptyStateRow(
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            message = "Belum ada transaksi. Tekan 'Simulasi' di atas untuk mencoba suara."
                        )
                    } else {
                        latest.forEachIndexed { idx, ev ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.merchantName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${timeFmt.format(Date(ev.timestamp))} • ${ev.deliveryStatus.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = ev.formattedAmount.ifBlank { "-" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenSuccess
                                )
                            }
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
}

@Composable
private fun HeroCard(
    mode: AppMode,
    todayCount: Int,
    todayTotalAmount: Long,
    health: SystemHealthState,
    connectionState: RelayConnectionState,
    isPlayingSound: Boolean,
    onTestSound: () -> Unit,
    onOpenSimulate: () -> Unit,
    onToggleSpeakerService: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(EmeraldDeep, EmeraldPrimary)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "Pemasukan Hari Ini",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = PaymentNotificationParser.formatRupiah(todayTotalAmount),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "$todayCount transaksi masuk",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    if (mode != AppMode.SINGLE_DEVICE) {
                        RelayStatusPill(connectionState, onDarkBackground = true)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mode != AppMode.LISTENER_ONLY) {
                        Button(
                            onClick = onTestSound,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = EmeraldDeep
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isPlayingSound) "Memutar..." else "Test Suara",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (mode == AppMode.SPEAKER_ONLY) {
                        Button(
                            onClick = { onToggleSpeakerService(!health.speakerServiceRunning) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (health.speakerServiceRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (health.speakerServiceRunning) "Hentikan" else "Jalankan")
                        }
                    } else {
                        Button(
                            onClick = onOpenSimulate,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.20f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simulasi", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSegmentedSelector(
    selectedMode: AppMode,
    onSelectMode: (AppMode) -> Unit
) {
    CleanCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Mode Perangkat",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppMode.entries.forEach { option ->
                        val selected = option == selectedMode
                        val icon: ImageVector = when (option) {
                            AppMode.SINGLE_DEVICE -> Icons.Default.Smartphone
                            AppMode.LISTENER_ONLY -> Icons.Default.Devices
                            AppMode.SPEAKER_ONLY -> Icons.Default.Speaker
                        }
                        Surface(
                            onClick = { onSelectMode(option) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = option.shortTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = selectedMode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HealthChecklistCard(
    mode: AppMode,
    health: SystemHealthState,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val needsListener = mode != AppMode.SPEAKER_ONLY && !health.notificationListenerGranted
    val needsPostNotif = !health.postNotificationsGranted
    val needsBattery = !health.batteryOptimizationIgnored
    val needsTts = mode != AppMode.LISTENER_ONLY && health.ttsStatus !is TtsStatus.Ready

    if (!needsListener && !needsPostNotif && !needsBattery && !needsTts) return

    CleanCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(20.dp))
                Text(
                    text = "Persiapan Izin",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (needsListener) {
                ChecklistRow(
                    title = "Akses Notifikasi",
                    subtitle = "Wajib untuk membaca notifikasi masuk.",
                    buttonLabel = "Aktifkan",
                    onClick = onOpenNotificationListenerSettings
                )
            }
            if (needsPostNotif) {
                ChecklistRow(
                    title = "Izin Notifikasi Layanan",
                    subtitle = "Agar mode Speaker tetap hidup di latar belakang.",
                    buttonLabel = "Izinkan",
                    onClick = onRequestPostNotificationPermission
                )
            }
            if (needsBattery) {
                ChecklistRow(
                    title = "Optimasi Baterai",
                    subtitle = "Kecualikan agar suara tidak telat saat layar mati.",
                    buttonLabel = "Atur",
                    onClick = onOpenBatterySettings
                )
            }
            if (needsTts) {
                val ttsMsg = when (val st = health.ttsStatus) {
                    TtsStatus.IndonesianNotInstalled -> "Paket suara Bahasa Indonesia belum terpasang."
                    is TtsStatus.Error -> st.message
                    TtsStatus.Initializing -> "Menyiapkan mesin TTS..."
                    TtsStatus.Ready -> ""
                }
                if (ttsMsg.isNotEmpty()) {
                    ChecklistRow(
                        title = "Suara TTS Indonesia",
                        subtitle = ttsMsg,
                        buttonLabel = "Cek TTS",
                        onClick = onOpenTtsSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistRow(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(buttonLabel)
        }
    }
}
