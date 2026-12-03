package com.gustirafi.gopaysoundlistener.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.gopaysoundlistener.audio.PlaybackState
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.AudioConfig
import com.gustirafi.gopaysoundlistener.data.ChimeSoundOption
import com.gustirafi.gopaysoundlistener.data.FilterConfig
import com.gustirafi.gopaysoundlistener.data.RelayConfig
import com.gustirafi.gopaysoundlistener.data.RelayConnectionState
import com.gustirafi.gopaysoundlistener.data.TtsVoiceOption
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.ui.theme.CleanBottomSheet
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.CleanSwitch
import com.gustirafi.gopaysoundlistener.ui.theme.CleanTextField
import com.gustirafi.gopaysoundlistener.ui.theme.CompactEmptyStateRow
import com.gustirafi.gopaysoundlistener.ui.theme.LimeDeep
import com.gustirafi.gopaysoundlistener.ui.theme.LimeSoft
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    mode: AppMode,
    audioConfig: AudioConfig,
    filterConfig: FilterConfig,
    relayConfig: RelayConfig,
    connectionState: RelayConnectionState,
    health: SystemHealthState,
    availableVoices: List<TtsVoiceOption>,
    playbackState: PlaybackState,
    onUpdateAudio: ((AudioConfig) -> AudioConfig) -> Unit,
    onUpdateFilter: ((FilterConfig) -> FilterConfig) -> Unit,
    onUpdateRelay: ((RelayConfig) -> RelayConfig) -> Unit,
    onPreviewChime: (ChimeSoundOption, String?) -> Unit,
    onPreviewVoice: (String?) -> Unit,
    onTestSound: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val context = LocalContext.current

    var showVoiceSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }
    var showRelaySheet by remember { mutableStateOf(false) }

    val customAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriStr = uri.toString()
            onUpdateAudio {
                it.copy(
                    chimeEnabled = true,
                    chimeSound = ChimeSoundOption.CUSTOM,
                    customChimeUri = uriStr
                )
            }
            onPreviewChime(ChimeSoundOption.CUSTOM, uriStr)
            Toast.makeText(context, "Nada bel kustom dipilih", Toast.LENGTH_SHORT).show()
        }
    }

    fun selectAndPlayChime(option: ChimeSoundOption) {
        val hasCustomFile = !audioConfig.customChimeUri.isNullOrBlank()
        if (option == ChimeSoundOption.CUSTOM && !hasCustomFile) {
            customAudioPicker.launch(arrayOf("audio/*"))
        } else {
            onUpdateAudio { it.copy(chimeEnabled = true, chimeSound = option) }
            onPreviewChime(option, audioConfig.customChimeUri)
        }
    }

    val isTestPlaying = playbackState is PlaybackState.Playing && playbackState.isTest
    val activeVoice = availableVoices.firstOrNull { it.name == audioConfig.selectedVoiceName }
        ?: availableVoices.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header + Tes Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pengaturan",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    onClick = onTestSound,
                    shape = RoundedCornerShape(999.dp),
                    color = LimeSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isTestPlaying) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = LimeDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isTestPlaying) "Memutar..." else "Tes",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = LimeDeep
                        )
                    }
                }
            }
        }

        // 2. Audio & Suara Card
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Audio & Suara",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (audioConfig.chimeEnabled) "Bel Aktif" else "Bel Mati",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateAudio { it.copy(chimeEnabled = !it.chimeEnabled) } }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Horizontal Chime Pills
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChimeSoundOption.entries.forEach { option ->
                            val selected = audioConfig.chimeSound == option
                            val isPlayingThis = playbackState is PlaybackState.Playing &&
                                playbackState.chimeOption == option
                            Surface(
                                onClick = { selectAndPlayChime(option) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isPlayingThis) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = null,
                                            tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = shortChimeLabel(option),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // White Inner Row: Suara TTS Indonesia
                    Surface(
                        onClick = { showVoiceSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        val isVoicePlaying = playbackState is PlaybackState.Playing &&
                            (playbackState.voiceName != null || playbackState.isTest)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LimeSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = LimeDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Suara TTS Indonesia",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (!audioConfig.ttsEnabled) {
                                        "Suara TTS dimatikan • Ketuk untuk atur"
                                    } else {
                                        activeVoice?.displayName ?: "id-ID Standard • Ketuk untuk ubah"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val target = activeVoice?.name
                                    onPreviewVoice(target)
                                }
                            ) {
                                Icon(
                                    imageVector = if (isVoicePlaying) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.PlayArrow,
                                    contentDescription = "Putar Suara",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Kecepatan Bicara Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Kecepatan Bicara",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format("%.1fx", audioConfig.speechRate),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val rateFraction = ((audioConfig.speechRate - 0.7f) / (1.5f - 0.7f)).coerceIn(0f, 1f)
                        Slider(
                            value = audioConfig.speechRate,
                            onValueChange = { v -> onUpdateAudio { it.copy(speechRate = (v * 10f).roundToInt() / 10f) } },
                            valueRange = 0.7f..1.5f,
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            },
                            track = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(rateFraction)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // 3. Filter & Sistem Card
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Filter & Sistem",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Row 1: Filter Promo & Minimal Nominal
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showFilterSheet = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(Icons.Default.Tune)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Abaikan Notifikasi Promo",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (filterConfig.minAmountRupiah > 0) {
                                    "Min. nominal ${PaymentNotificationParser.formatRupiah(filterConfig.minAmountRupiah)}"
                                } else {
                                    "Anti-duplikat ${filterConfig.dedupWindowSeconds}d • Ketuk untuk atur"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CleanSwitch(
                            checked = filterConfig.ignoreOngoingNotifications,
                            onCheckedChange = { checked -> onUpdateFilter { it.copy(ignoreOngoingNotifications = checked) } }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 2: Izin & Optimasi Baterai
                    val allHealthOk = (mode == AppMode.SPEAKER_ONLY || health.notificationListenerGranted) &&
                        health.postNotificationsGranted &&
                        health.batteryOptimizationIgnored
                    SettingsNavRow(
                        icon = Icons.Default.VerifiedUser,
                        title = "Izin & Optimasi Baterai",
                        subtitle = if (allHealthOk) "Semua izin aktif" else "Ada izin yang perlu perhatian",
                        onClick = { showHealthSheet = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 3: Relay 2 HP (MQTT)
                    val relaySubtitle = when (connectionState) {
                        RelayConnectionState.Connected -> "Terhubung • ${relayConfig.deviceName}"
                        RelayConnectionState.Connecting -> "Menghubungkan • ${relayConfig.roomId}"
                        RelayConnectionState.Disconnected -> "Room ${relayConfig.roomId} • ${relayConfig.deviceName}"
                        is RelayConnectionState.Error -> "Gangguan • ${relayConfig.deviceName}"
                    }
                    SettingsNavRow(
                        icon = Icons.Default.Devices,
                        title = "Relay 2 HP (MQTT)",
                        subtitle = relaySubtitle,
                        onClick = { showRelaySheet = true }
                    )
                }
            }
        }

        // 4. Full-Width Bottom CTA
        item {
            Button(
                onClick = onTestSound,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isTestPlaying) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Memutar Suara...", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                } else {
                    Text("Test Suara Sekarang", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    // Bottom Sheet 1: Voice, Custom Chime, Template, Pitch & Volume
    if (showVoiceSheet) {
        VoiceSettingsSheet(
            audioConfig = audioConfig,
            availableVoices = availableVoices,
            playbackState = playbackState,
            onUpdateAudio = onUpdateAudio,
            onPreviewVoice = onPreviewVoice,
            onPickCustomChime = { customAudioPicker.launch(arrayOf("audio/*")) },
            onOpenTtsSettings = onOpenTtsSettings,
            onDismiss = { showVoiceSheet = false }
        )
    }

    // Bottom Sheet 2: Filter & Anti-Duplicate
    if (showFilterSheet) {
        FilterSettingsSheet(
            filterConfig = filterConfig,
            onUpdateFilter = onUpdateFilter,
            onDismiss = { showFilterSheet = false }
        )
    }

    // Bottom Sheet 3: System Health & Permissions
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

    // Bottom Sheet 4: Relay & Custom Broker MQTT
    if (showRelaySheet) {
        RelayBrokerSheet(
            relayConfig = relayConfig,
            onUpdateRelay = onUpdateRelay,
            onDismiss = { showRelaySheet = false }
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(LimeSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LimeDeep,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VoiceSettingsSheet(
    audioConfig: AudioConfig,
    availableVoices: List<TtsVoiceOption>,
    playbackState: PlaybackState,
    onUpdateAudio: ((AudioConfig) -> AudioConfig) -> Unit,
    onPreviewVoice: (String?) -> Unit,
    onPickCustomChime: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var templateInput by remember(audioConfig.speechTemplate) { mutableStateOf(audioConfig.speechTemplate) }

    CleanBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Pengaturan Suara & Kalimat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                SwitchSettingRow(
                    title = "Aktifkan Suara TTS",
                    subtitle = "Bacakan nama merchant dan nominal pembayaran.",
                    checked = audioConfig.ttsEnabled,
                    onCheckedChange = { checked -> onUpdateAudio { it.copy(ttsEnabled = checked) } }
                )
            }

            item {
                CleanCard(
                    onClick = onPickCustomChime,
                    cornerRadius = 14.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("File Bel Kustom (MP3 / WAV)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (!audioConfig.customChimeUri.isNullOrBlank()) "File terpasang • Ketuk untuk ganti" else "Pilih dari penyimpanan HP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Karakter Suara TTS (${availableVoices.size.coerceAtLeast(1)})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onOpenTtsSettings) {
                        Text("Unduh Suara")
                    }
                }
                if (availableVoices.isEmpty()) {
                    CompactEmptyStateRow(
                        icon = Icons.Outlined.RecordVoiceOver,
                        message = "Menggunakan suara default Bahasa Indonesia perangkat."
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableVoices.forEach { voice ->
                            val selected = audioConfig.selectedVoiceName == voice.name ||
                                (audioConfig.selectedVoiceName == null && voice == availableVoices.first())
                            val isSpeakingThis = playbackState is PlaybackState.Playing &&
                                playbackState.voiceName == voice.name
                            Surface(
                                onClick = {
                                    onUpdateAudio { it.copy(selectedVoiceName = voice.name) }
                                    onPreviewVoice(voice.name)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) LimeSoft else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isSpeakingThis -> Icons.Default.GraphicEq
                                            selected -> Icons.Default.CheckCircle
                                            else -> Icons.Default.RecordVoiceOver
                                        },
                                        contentDescription = null,
                                        tint = if (selected || isSpeakingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = voice.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isSpeakingThis) "Memutar..." else voice.localeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSpeakingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        onUpdateAudio { it.copy(selectedVoiceName = voice.name) }
                                        onPreviewVoice(voice.name)
                                    }) {
                                        Icon(
                                            imageVector = if (isSpeakingThis) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.PlayArrow,
                                            contentDescription = "Coba Suara",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Gaya Kalimat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioConfig.SPEECH_PRESETS.forEach { (label, preset) ->
                        FilterChip(
                            selected = templateInput == preset,
                            onClick = {
                                templateInput = preset
                                onUpdateAudio { cfg -> cfg.copy(speechTemplate = preset) }
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                CleanTextField(
                    value = templateInput,
                    onValueChange = {
                        templateInput = it
                        onUpdateAudio { cfg -> cfg.copy(speechTemplate = it) }
                    },
                    label = "Template Kalimat",
                    supportingText = "Gunakan {merchant} dan {amount}",
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(
                    text = "Nada Suara (Pitch): ${String.format("%.1f", audioConfig.pitch)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = audioConfig.pitch,
                    onValueChange = { v -> onUpdateAudio { it.copy(pitch = (v * 10f).roundToInt() / 10f) } },
                    valueRange = 0.7f..1.4f
                )
                SwitchSettingRow(
                    title = "Naikkan Volume Otomatis",
                    subtitle = "Pastikan volume media minimal ${audioConfig.targetVolumePercent}% saat berbunyi.",
                    checked = audioConfig.overrideVolume,
                    onCheckedChange = { checked -> onUpdateAudio { it.copy(overrideVolume = checked) } }
                )
                if (audioConfig.overrideVolume) {
                    Slider(
                        value = audioConfig.targetVolumePercent.toFloat(),
                        onValueChange = { v -> onUpdateAudio { it.copy(targetVolumePercent = v.roundToInt()) } },
                        valueRange = 30f..100f
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSettingsSheet(
    filterConfig: FilterConfig,
    onUpdateFilter: ((FilterConfig) -> FilterConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var minAmountInput by remember(filterConfig.minAmountRupiah) {
        mutableStateOf(filterConfig.minAmountRupiah.toString())
    }

    CleanBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Filter Notifikasi & Anti-Duplikat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            SwitchSettingRow(
                title = "Abaikan Notifikasi Berjalan",
                subtitle = "Mencegah notifikasi ongoing/persisten terbaca sebagai transaksi.",
                checked = filterConfig.ignoreOngoingNotifications,
                onCheckedChange = { checked -> onUpdateFilter { it.copy(ignoreOngoingNotifications = checked) } }
            )

            CleanTextField(
                value = minAmountInput,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    minAmountInput = clean
                    onUpdateFilter { it.copy(minAmountRupiah = clean.toLongOrNull() ?: 0L) }
                },
                label = "Minimal Nominal (Rp)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Jendela Anti-Duplikat: ${filterConfig.dedupWindowSeconds} detik",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = filterConfig.dedupWindowSeconds.toFloat(),
                onValueChange = { v -> onUpdateFilter { it.copy(dedupWindowSeconds = v.roundToInt()) } },
                valueRange = 0f..30f
            )
        }
    }
}

@Composable
private fun RelayBrokerSheet(
    relayConfig: RelayConfig,
    onUpdateRelay: ((RelayConfig) -> RelayConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var deviceNameInput by remember(relayConfig.deviceName) { mutableStateOf(relayConfig.deviceName) }
    var brokerHostInput by remember(relayConfig.brokerHost) { mutableStateOf(relayConfig.brokerHost) }
    var brokerPortInput by remember(relayConfig.brokerPort) { mutableStateOf(relayConfig.brokerPort.toString()) }
    var brokerUserInput by remember(relayConfig.username) { mutableStateOf(relayConfig.username) }
    var brokerPassInput by remember(relayConfig.password) { mutableStateOf(relayConfig.password) }

    CleanBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Relay 2 HP & Broker MQTT",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                CleanTextField(
                    value = deviceNameInput,
                    onValueChange = {
                        deviceNameInput = it
                        onUpdateRelay { cfg -> cfg.copy(deviceName = it) }
                    },
                    label = "Nama Perangkat Ini",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                SwitchSettingRow(
                    title = "Bunyikan Juga di HP Listener",
                    subtitle = "Saat mode HP Listener aktif, tetap putar suara lokal selain mengirim ke HP Speaker.",
                    checked = relayConfig.playLocalSoundInListenerMode,
                    onCheckedChange = { checked -> onUpdateRelay { it.copy(playLocalSoundInListenerMode = checked) } }
                )
            }
            item {
                SwitchSettingRow(
                    title = "Gunakan Broker MQTT Kustom",
                    subtitle = "Default memakai broker.emqx.io (TLS) dengan enkripsi AES-256-GCM.",
                    checked = relayConfig.useCustomBroker,
                    onCheckedChange = { checked -> onUpdateRelay { it.copy(useCustomBroker = checked) } }
                )
            }
            if (relayConfig.useCustomBroker) {
                item {
                    CleanTextField(
                        value = brokerHostInput,
                        onValueChange = { brokerHostInput = it },
                        label = "Host Broker",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CleanTextField(
                            value = brokerPortInput,
                            onValueChange = { brokerPortInput = it.filter { ch -> ch.isDigit() } },
                            label = "Port",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("TLS", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.width(6.dp))
                            CleanSwitch(
                                checked = relayConfig.useTls,
                                onCheckedChange = { tls -> onUpdateRelay { it.copy(useTls = tls) } }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CleanTextField(
                        value = brokerUserInput,
                        onValueChange = { brokerUserInput = it },
                        label = "Username (opsional)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    CleanTextField(
                        value = brokerPassInput,
                        onValueChange = { brokerPassInput = it },
                        label = "Password (opsional)",
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onUpdateRelay {
                                it.copy(
                                    brokerHost = brokerHostInput.trim().ifBlank { RelayConfig.DEFAULT_BROKER_HOST },
                                    brokerPort = brokerPortInput.toIntOrNull() ?: RelayConfig.DEFAULT_BROKER_PORT,
                                    username = brokerUserInput.trim(),
                                    password = brokerPassInput
                                )
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan & Terapkan Broker", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CleanSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun shortChimeLabel(option: ChimeSoundOption): String = when (option) {
    ChimeSoundOption.CLASSIC -> "Klasik"
    ChimeSoundOption.COIN -> "Koin"
    ChimeSoundOption.MODERN -> "Modern"
    ChimeSoundOption.SOFT -> "Lembut"
    ChimeSoundOption.ALERT -> "Ramai"
    ChimeSoundOption.CUSTOM -> "Kustom"
}
