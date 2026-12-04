package com.gustirafi.dentiq.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.audio.PlaybackState
import com.gustirafi.dentiq.data.AppLanguage
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.data.AudioConfig
import com.gustirafi.dentiq.data.ChimeSoundOption
import com.gustirafi.dentiq.data.FilterConfig
import com.gustirafi.dentiq.data.RelayConfig
import com.gustirafi.dentiq.data.RelayConnectionState
import com.gustirafi.dentiq.data.ThemeMode
import com.gustirafi.dentiq.data.TtsVoiceOption
import com.gustirafi.dentiq.parser.PaymentNotificationParser
import com.gustirafi.dentiq.ui.i18n.localizedLabel
import com.gustirafi.dentiq.ui.i18n.localizedShortLabel
import com.gustirafi.dentiq.ui.theme.CleanBottomSheet
import com.gustirafi.dentiq.ui.theme.CleanCard
import com.gustirafi.dentiq.ui.theme.CleanSwitch
import com.gustirafi.dentiq.ui.theme.CleanTextField
import com.gustirafi.dentiq.ui.theme.CompactEmptyStateRow
import com.gustirafi.dentiq.ui.theme.LocalPaySoundExtraColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    mode: AppMode,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    audioConfig: AudioConfig,
    filterConfig: FilterConfig,
    relayConfig: RelayConfig,
    connectionState: RelayConnectionState,
    health: SystemHealthState,
    availableVoices: List<TtsVoiceOption>,
    playbackState: PlaybackState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onUpdateAudio: ((AudioConfig) -> AudioConfig) -> Unit,
    onUpdateFilter: ((FilterConfig) -> FilterConfig) -> Unit,
    onUpdateRelay: ((RelayConfig) -> RelayConfig) -> Unit,
    onPreviewChime: (ChimeSoundOption, String?) -> Unit,
    onPreviewVoice: (String?) -> Unit,
    onTestSound: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onReplayOnboarding: () -> Unit,
    merchantCount: Int,
    historyCount: Int,
    onCreateBackupBytes: () -> ByteArray,
    onParseBackupBytes: (ByteArray) -> Result<com.gustirafi.dentiq.data.BackupPayload>,
    onApplyBackup: (com.gustirafi.dentiq.data.BackupPayload) -> com.gustirafi.dentiq.data.RestoreResult,
    branches: List<com.gustirafi.dentiq.data.BranchChannel>,
    branchSpeakers: Map<String, Map<String, String>>,
    merchantRules: List<com.gustirafi.dentiq.data.MerchantRule>,
    onAddBranch: (name: String, keywords: List<String>, merchantRuleIds: List<String>) -> Unit,
    onUpdateBranch: (com.gustirafi.dentiq.data.BranchChannel) -> Unit,
    onRegenerateBranchCode: (String) -> Unit,
    onRemoveBranch: (String) -> Unit,
    onTestBranchSound: (com.gustirafi.dentiq.data.BranchChannel) -> Unit
) {
    val context = LocalContext.current
    val isDarkActive = LocalPaySoundExtraColors.current.isDark

    var showVoiceSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }
    var showRelaySheet by remember { mutableStateOf(false) }
    var showBranchesSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showQuietHoursSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var pendingRestorePayload by remember { mutableStateOf<com.gustirafi.dentiq.data.BackupPayload?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                val bytes = onCreateBackupBytes()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: error("Null output stream")
            }.isSuccess
            Toast.makeText(
                context,
                context.getString(if (saved) R.string.backup_saved_toast else R.string.backup_save_error),
                Toast.LENGTH_SHORT
            ).show()
            if (saved) showBackupSheet = false
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val parsed = runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Null input stream")
                onParseBackupBytes(bytes).getOrThrow()
            }
            parsed.onSuccess { payload ->
                pendingRestorePayload = payload
            }.onFailure {
                Toast.makeText(context, context.getString(R.string.backup_invalid_file), Toast.LENGTH_SHORT).show()
            }
        }
    }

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
            Toast.makeText(
                context,
                context.getString(R.string.settings_custom_chime_selected),
                Toast.LENGTH_SHORT
            ).show()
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
        // 1. Header + Test Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    onClick = onTestSound,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isTestPlaying) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isTestPlaying) {
                                stringResource(R.string.home_playing)
                            } else {
                                stringResource(R.string.settings_test_pill)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // 2. Appearance & Language Card (Dark Mode Toggle + Language)
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance_card),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    val darkModeSubtitle = when (themeMode) {
                        ThemeMode.DARK -> stringResource(R.string.settings_dark_mode_on)
                        ThemeMode.LIGHT -> stringResource(R.string.settings_dark_mode_off)
                        ThemeMode.SYSTEM -> if (isDarkActive) {
                            stringResource(R.string.settings_dark_mode_system_dark)
                        } else {
                            stringResource(R.string.settings_dark_mode_system_light)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSetThemeMode(if (isDarkActive) ThemeMode.LIGHT else ThemeMode.DARK)
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(if (isDarkActive) Icons.Default.DarkMode else Icons.Default.LightMode)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_dark_mode_title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = darkModeSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CleanSwitch(
                            checked = isDarkActive,
                            onCheckedChange = { checked ->
                                onSetThemeMode(if (checked) ThemeMode.DARK else ThemeMode.LIGHT)
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    SettingsNavRow(
                        icon = Icons.Default.Language,
                        title = stringResource(R.string.settings_language_title),
                        subtitle = appLanguage.localizedLabel(),
                        onClick = { showLanguageSheet = true }
                    )
                }
            }
        }

        // 3. Audio & Voice Card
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
                            text = stringResource(R.string.settings_audio_card),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (audioConfig.chimeEnabled) {
                                stringResource(R.string.settings_chime_on)
                            } else {
                                stringResource(R.string.settings_chime_off)
                            },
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
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = option.localizedShortLabel(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Inner Row: TTS Voice
                    Surface(
                        onClick = { showVoiceSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        val isVoicePlaying = playbackState is PlaybackState.Playing && playbackState.isVoicePreview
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
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_tts_row_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (!audioConfig.ttsEnabled) {
                                        stringResource(R.string.settings_tts_disabled_sub)
                                    } else {
                                        activeVoice?.displayName ?: stringResource(R.string.settings_tts_default_sub)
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
                                    imageVector = if (isVoicePlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.settings_play_voice_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Speech Rate Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.settings_speech_rate),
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

        // 4. Filter & System Card
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_filter_system_card),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Row 1: Filter Promo & Min Amount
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
                                text = stringResource(R.string.settings_ignore_promo_title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (filterConfig.minAmountRupiah > 0) {
                                    stringResource(
                                        R.string.settings_min_amount_sub,
                                        PaymentNotificationParser.formatRupiah(filterConfig.minAmountRupiah)
                                    )
                                } else {
                                    stringResource(R.string.settings_dedup_sub, filterConfig.dedupWindowSeconds)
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

                    // Row 2: Permissions & Battery Optimization
                    val allHealthOk = (mode == AppMode.SPEAKER_ONLY || health.notificationListenerGranted) &&
                        health.postNotificationsGranted &&
                        health.batteryOptimizationIgnored
                    SettingsNavRow(
                        icon = Icons.Default.VerifiedUser,
                        title = stringResource(R.string.settings_permissions_title),
                        subtitle = if (allHealthOk) {
                            stringResource(R.string.settings_permissions_all_ok)
                        } else {
                            stringResource(R.string.settings_permissions_needs_attention)
                        },
                        onClick = { showHealthSheet = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 3: 2-Phone Relay (MQTT)
                    val relaySubtitle = when (connectionState) {
                        RelayConnectionState.Connected ->
                            stringResource(R.string.settings_relay_connected, relayConfig.deviceName)
                        RelayConnectionState.Connecting ->
                            stringResource(R.string.settings_relay_connecting, relayConfig.roomId)
                        RelayConnectionState.Disconnected ->
                            stringResource(
                                R.string.settings_relay_disconnected,
                                relayConfig.roomId.ifBlank { "-" },
                                relayConfig.deviceName
                            )
                        is RelayConnectionState.Error ->
                            stringResource(R.string.settings_relay_error, relayConfig.deviceName)
                    }
                    SettingsNavRow(
                        icon = Icons.Default.Devices,
                        title = stringResource(R.string.settings_relay_title),
                        subtitle = relaySubtitle,
                        onClick = { showRelaySheet = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 3b: Multi-Branch Outlets & Speakers
                    val totalBranchSpeakers = branchSpeakers.values.sumOf { it.size }
                    val branchesSubtitle = if (branches.isEmpty()) {
                        stringResource(R.string.settings_branches_empty)
                    } else {
                        stringResource(R.string.settings_branches_summary, branches.size, totalBranchSpeakers)
                    }
                    SettingsNavRow(
                        icon = Icons.Default.Storefront,
                        title = stringResource(R.string.settings_branches_title),
                        subtitle = branchesSubtitle,
                        onClick = { showBranchesSheet = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 4: Quiet Hours & Days Off
                    val dayLabels = mapOf(
                        java.util.Calendar.MONDAY to stringResource(R.string.day_short_mon),
                        java.util.Calendar.TUESDAY to stringResource(R.string.day_short_tue),
                        java.util.Calendar.WEDNESDAY to stringResource(R.string.day_short_wed),
                        java.util.Calendar.THURSDAY to stringResource(R.string.day_short_thu),
                        java.util.Calendar.FRIDAY to stringResource(R.string.day_short_fri),
                        java.util.Calendar.SATURDAY to stringResource(R.string.day_short_sat),
                        java.util.Calendar.SUNDAY to stringResource(R.string.day_short_sun)
                    )
                    val orderedDays = listOf(
                        java.util.Calendar.MONDAY,
                        java.util.Calendar.TUESDAY,
                        java.util.Calendar.WEDNESDAY,
                        java.util.Calendar.THURSDAY,
                        java.util.Calendar.FRIDAY,
                        java.util.Calendar.SATURDAY,
                        java.util.Calendar.SUNDAY
                    )
                    val activeDaysText = orderedDays
                        .filter { it in audioConfig.quietDaysOfWeek }
                        .mapNotNull { dayLabels[it] }
                        .joinToString(", ")
                    val startStr = String.format("%02d:%02d", audioConfig.quietStartHour, audioConfig.quietStartMinute)
                    val endStr = String.format("%02d:%02d", audioConfig.quietEndHour, audioConfig.quietEndMinute)
                    val quietSub = when {
                        audioConfig.quietHoursEnabled && activeDaysText.isNotEmpty() ->
                            stringResource(R.string.settings_quiet_hours_and_days, startStr, endStr, activeDaysText)
                        audioConfig.quietHoursEnabled ->
                            stringResource(R.string.settings_quiet_hours_on, startStr, endStr)
                        activeDaysText.isNotEmpty() ->
                            stringResource(R.string.settings_quiet_days_only, activeDaysText)
                        else ->
                            stringResource(R.string.settings_quiet_hours_off)
                    }
                    SettingsNavRow(
                        icon = Icons.Default.Bedtime,
                        title = stringResource(R.string.settings_quiet_hours_title),
                        subtitle = quietSub,
                        onClick = { showQuietHoursSheet = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 5: Backup & Restore
                    SettingsNavRow(
                        icon = Icons.Default.SettingsBackupRestore,
                        title = stringResource(R.string.settings_backup_title),
                        subtitle = stringResource(R.string.settings_backup_sub),
                        onClick = { showBackupSheet = true }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // Row 6: About & Privacy
                    val versionName = remember(context) {
                        runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                        }.getOrNull() ?: "1.0.0"
                    }
                    SettingsNavRow(
                        icon = Icons.Default.Info,
                        title = stringResource(R.string.settings_about_title),
                        subtitle = stringResource(R.string.settings_about_sub, versionName),
                        onClick = { showAboutSheet = true }
                    )
                }
            }
        }

        // 5. Full-Width Bottom CTA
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
                    Text(stringResource(R.string.settings_playing_sound), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                } else {
                    Text(stringResource(R.string.settings_test_now), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showLanguageSheet) {
        LanguagePickerSheet(
            selectedLanguage = appLanguage,
            onSelectLanguage = {
                onSetAppLanguage(it)
                showLanguageSheet = false
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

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

    if (showFilterSheet) {
        FilterSettingsSheet(
            filterConfig = filterConfig,
            onUpdateFilter = onUpdateFilter,
            onDismiss = { showFilterSheet = false }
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

    if (showRelaySheet) {
        RelayBrokerSheet(
            relayConfig = relayConfig,
            onUpdateRelay = onUpdateRelay,
            onDismiss = { showRelaySheet = false }
        )
    }

    if (showBranchesSheet) {
        com.gustirafi.dentiq.ui.components.BranchManagementSheet(
            branches = branches,
            branchSpeakers = branchSpeakers,
            merchantRules = merchantRules,
            onAddBranch = onAddBranch,
            onUpdateBranch = onUpdateBranch,
            onRegenerateBranchCode = onRegenerateBranchCode,
            onRemoveBranch = onRemoveBranch,
            onTestBranchSound = onTestBranchSound,
            onDismiss = { showBranchesSheet = false }
        )
    }

    if (showQuietHoursSheet) {
        QuietHoursSheet(
            audioConfig = audioConfig,
            onUpdateAudio = onUpdateAudio,
            onDismiss = { showQuietHoursSheet = false }
        )
    }

    if (showBackupSheet) {
        BackupRestoreSheet(
            merchantCount = merchantCount,
            historyCount = historyCount,
            onCreateBackup = {
                val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US)
                    .format(java.util.Date())
                createBackupLauncher.launch("dentinq_backup_$stamp.dentiq")
            },
            onChooseRestoreFile = {
                openBackupLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { showBackupSheet = false }
        )
    }

    pendingRestorePayload?.let { payload ->
        val formattedDate = remember(payload.exportedAt) {
            java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(payload.exportedAt))
        }
        AlertDialog(
            onDismissRequest = { pendingRestorePayload = null },
            title = { Text(stringResource(R.string.backup_restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.backup_restore_confirm_body,
                        formattedDate,
                        payload.merchantRules.size,
                        payload.historyEvents.size
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val result = onApplyBackup(payload)
                        pendingRestorePayload = null
                        showBackupSheet = false
                        Toast.makeText(
                            context,
                            context.getString(
                                R.string.backup_restored_toast,
                                result.merchantCount,
                                result.addedHistoryCount
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                ) {
                    Text(stringResource(R.string.backup_restore_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestorePayload = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAboutSheet) {
        AboutPrivacySheet(
            onReplayOnboarding = {
                showAboutSheet = false
                onReplayOnboarding()
            },
            onDismiss = { showAboutSheet = false }
        )
    }
}

@Composable
private fun LanguagePickerSheet(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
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
                text = stringResource(R.string.settings_language_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            AppLanguage.entries.forEach { option ->
                val selected = option == selectedLanguage
                CleanCard(
                    onClick = { onSelectLanguage(option) },
                    cornerRadius = 14.dp,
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
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option.localizedLabel(),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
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

    val speechPresets = listOf(
        stringResource(R.string.voice_preset_formal) to AudioConfig.SPEECH_PRESETS[0].second,
        stringResource(R.string.voice_preset_short) to AudioConfig.SPEECH_PRESETS[1].second,
        stringResource(R.string.voice_preset_friendly) to AudioConfig.SPEECH_PRESETS[2].second,
        stringResource(R.string.voice_preset_amount_only) to AudioConfig.SPEECH_PRESETS[3].second,
        stringResource(R.string.voice_preset_with_sender) to AudioConfig.SPEECH_PRESETS[4].second
    )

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
                    text = stringResource(R.string.voice_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                SwitchSettingRow(
                    title = stringResource(R.string.voice_enable_tts_title),
                    subtitle = stringResource(R.string.voice_enable_tts_sub),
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
                            Text(
                                stringResource(R.string.voice_custom_chime_title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (!audioConfig.customChimeUri.isNullOrBlank()) {
                                    stringResource(R.string.voice_custom_chime_set)
                                } else {
                                    stringResource(R.string.voice_custom_chime_pick)
                                },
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
                        text = stringResource(R.string.voice_characters_title, availableVoices.size.coerceAtLeast(1)),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onOpenTtsSettings) {
                        Text(stringResource(R.string.voice_download_voices))
                    }
                }
                if (availableVoices.isEmpty()) {
                    CompactEmptyStateRow(
                        icon = Icons.Outlined.RecordVoiceOver,
                        message = stringResource(R.string.voice_default_empty)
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
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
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
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isSpeakingThis) {
                                                stringResource(R.string.home_playing)
                                            } else {
                                                voice.localeLabel
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSpeakingThis) {
                                                MaterialTheme.colorScheme.primary
                                            } else if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    IconButton(onClick = {
                                        onUpdateAudio { it.copy(selectedVoiceName = voice.name) }
                                        onPreviewVoice(voice.name)
                                    }) {
                                        Icon(
                                            imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = stringResource(R.string.voice_preview_cd),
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
                Text(
                    stringResource(R.string.voice_speech_style),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speechPresets.forEach { (label, preset) ->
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
                    label = stringResource(R.string.voice_template_label),
                    supportingText = stringResource(R.string.voice_template_hint),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(
                    text = stringResource(R.string.voice_pitch_label, String.format("%.1f", audioConfig.pitch)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = audioConfig.pitch,
                    onValueChange = { v -> onUpdateAudio { it.copy(pitch = (v * 10f).roundToInt() / 10f) } },
                    valueRange = 0.7f..1.4f
                )
                SwitchSettingRow(
                    title = stringResource(R.string.voice_auto_volume_title),
                    subtitle = stringResource(R.string.voice_auto_volume_sub, audioConfig.targetVolumePercent),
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
                Spacer(Modifier.height(8.dp))
                SwitchSettingRow(
                    title = stringResource(R.string.voice_pause_media_title),
                    subtitle = stringResource(R.string.voice_pause_media_sub),
                    checked = audioConfig.pauseOtherMedia,
                    onCheckedChange = { checked -> onUpdateAudio { it.copy(pauseOtherMedia = checked) } }
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.voice_repeat_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.voice_repeat_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            1 to stringResource(R.string.voice_repeat_1x),
                            2 to stringResource(R.string.voice_repeat_2x)
                        ).forEach { (count, label) ->
                            val selected = audioConfig.repeatCount == count
                            Surface(
                                onClick = { onUpdateAudio { it.copy(repeatCount = count) } },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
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
                text = stringResource(R.string.filter_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            SwitchSettingRow(
                title = stringResource(R.string.filter_ongoing_title),
                subtitle = stringResource(R.string.filter_ongoing_sub),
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
                label = stringResource(R.string.filter_min_amount_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.filter_dedup_window, filterConfig.dedupWindowSeconds),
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
                    text = stringResource(R.string.relay_sheet_title),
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
                    label = stringResource(R.string.relay_device_name),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                SwitchSettingRow(
                    title = stringResource(R.string.relay_local_sound_title),
                    subtitle = stringResource(R.string.relay_local_sound_sub),
                    checked = relayConfig.playLocalSoundInListenerMode,
                    onCheckedChange = { checked -> onUpdateRelay { it.copy(playLocalSoundInListenerMode = checked) } }
                )
            }
            item {
                SwitchSettingRow(
                    title = stringResource(R.string.relay_custom_broker_title),
                    subtitle = stringResource(R.string.relay_custom_broker_sub),
                    checked = relayConfig.useCustomBroker,
                    onCheckedChange = { checked -> onUpdateRelay { it.copy(useCustomBroker = checked) } }
                )
            }
            if (relayConfig.useCustomBroker) {
                item {
                    CleanTextField(
                        value = brokerHostInput,
                        onValueChange = { brokerHostInput = it },
                        label = stringResource(R.string.relay_broker_host),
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
                            label = stringResource(R.string.relay_broker_port),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.relay_broker_tls), style = MaterialTheme.typography.bodyMedium)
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
                        label = stringResource(R.string.relay_broker_user),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    CleanTextField(
                        value = brokerPassInput,
                        onValueChange = { brokerPassInput = it },
                        label = stringResource(R.string.relay_broker_pass),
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
                        Text(stringResource(R.string.relay_save_broker), fontWeight = FontWeight.SemiBold)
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursSheet(
    audioConfig: AudioConfig,
    onUpdateAudio: ((AudioConfig) -> AudioConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var editingStart by remember { mutableStateOf(false) }
    var editingEnd by remember { mutableStateOf(false) }

    CleanBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.quiet_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            SwitchSettingRow(
                title = stringResource(R.string.quiet_enable_title),
                subtitle = stringResource(R.string.quiet_enable_sub),
                checked = audioConfig.quietHoursEnabled,
                onCheckedChange = { checked -> onUpdateAudio { it.copy(quietHoursEnabled = checked) } }
            )

            if (audioConfig.quietHoursEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimePickerCard(
                        title = stringResource(R.string.quiet_start_label),
                        hour = audioConfig.quietStartHour,
                        minute = audioConfig.quietStartMinute,
                        modifier = Modifier.weight(1f),
                        onClick = { editingStart = true }
                    )
                    TimePickerCard(
                        title = stringResource(R.string.quiet_end_label),
                        hour = audioConfig.quietEndHour,
                        minute = audioConfig.quietEndMinute,
                        modifier = Modifier.weight(1f),
                        onClick = { editingEnd = true }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.quiet_days_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.quiet_days_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val dayOptions = listOf(
                    java.util.Calendar.MONDAY to stringResource(R.string.day_short_mon),
                    java.util.Calendar.TUESDAY to stringResource(R.string.day_short_tue),
                    java.util.Calendar.WEDNESDAY to stringResource(R.string.day_short_wed),
                    java.util.Calendar.THURSDAY to stringResource(R.string.day_short_thu),
                    java.util.Calendar.FRIDAY to stringResource(R.string.day_short_fri),
                    java.util.Calendar.SATURDAY to stringResource(R.string.day_short_sat),
                    java.util.Calendar.SUNDAY to stringResource(R.string.day_short_sun)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayOptions.forEach { (dayConst, label) ->
                        val selected = dayConst in audioConfig.quietDaysOfWeek
                        Surface(
                            onClick = {
                                onUpdateAudio { current ->
                                    val next = current.quietDaysOfWeek.toMutableSet()
                                    if (selected) next.remove(dayConst) else next.add(dayConst)
                                    current.copy(quietDaysOfWeek = next)
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingStart) {
        QuietTimePickerDialog(
            titleRes = R.string.quiet_start_label,
            initialHour = audioConfig.quietStartHour,
            initialMinute = audioConfig.quietStartMinute,
            onConfirm = { h, m ->
                onUpdateAudio { it.copy(quietStartHour = h, quietStartMinute = m) }
                editingStart = false
            },
            onDismiss = { editingStart = false }
        )
    }

    if (editingEnd) {
        QuietTimePickerDialog(
            titleRes = R.string.quiet_end_label,
            initialHour = audioConfig.quietEndHour,
            initialMinute = audioConfig.quietEndMinute,
            onConfirm = { h, m ->
                onUpdateAudio { it.copy(quietEndHour = h, quietEndMinute = m) }
                editingEnd = false
            },
            onDismiss = { editingEnd = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietTimePickerDialog(
    titleRes: Int,
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val localizedContext = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = localizedContext.getString(titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Default.Schedule else Icons.Default.Keyboard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val pickerColors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                    if (useKeyboardInput) {
                        TimeInput(state = state, colors = pickerColors)
                    } else {
                        TimePicker(state = state, colors = pickerColors)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(localizedContext.getString(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(state.hour, state.minute) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(localizedContext.getString(R.string.action_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePickerCard(
    title: String,
    hour: Int,
    minute: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = String.format("%02d:%02d", hour, minute),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AboutPrivacySheet(
    onReplayOnboarding: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "2.0.0"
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
                text = stringResource(R.string.about_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.settings_about_sub, versionName),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.about_privacy_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onReplayOnboarding,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.about_replay_onboarding), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BackupRestoreSheet(
    merchantCount: Int,
    historyCount: Int,
    onCreateBackup: () -> Unit,
    onChooseRestoreFile: () -> Unit,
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
                text = stringResource(R.string.backup_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.backup_sheet_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.backup_summary_stats, merchantCount, historyCount),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            Button(
                onClick = onCreateBackup,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.backup_btn_create), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onChooseRestoreFile,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.backup_btn_restore), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
