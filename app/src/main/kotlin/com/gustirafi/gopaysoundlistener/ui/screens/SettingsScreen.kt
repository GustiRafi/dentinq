package com.gustirafi.gopaysoundlistener.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.gustirafi.gopaysoundlistener.ui.theme.CleanSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gustirafi.gopaysoundlistener.audio.PlaybackState
import com.gustirafi.gopaysoundlistener.data.AudioConfig
import com.gustirafi.gopaysoundlistener.data.ChimeSoundOption
import com.gustirafi.gopaysoundlistener.data.FilterConfig
import com.gustirafi.gopaysoundlistener.data.RelayConfig
import com.gustirafi.gopaysoundlistener.data.TtsVoiceOption
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.CompactEmptyStateRow
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    audioConfig: AudioConfig,
    filterConfig: FilterConfig,
    relayConfig: RelayConfig,
    availableVoices: List<TtsVoiceOption>,
    playbackState: PlaybackState,
    onUpdateAudio: ((AudioConfig) -> AudioConfig) -> Unit,
    onUpdateFilter: ((FilterConfig) -> FilterConfig) -> Unit,
    onUpdateRelay: ((RelayConfig) -> RelayConfig) -> Unit,
    onPreviewChime: (ChimeSoundOption, String?) -> Unit,
    onPreviewVoice: (String?) -> Unit,
    onTestSound: () -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val context = LocalContext.current

    var templateInput by remember(audioConfig.speechTemplate) { mutableStateOf(audioConfig.speechTemplate) }
    var minAmountInput by remember(filterConfig.minAmountRupiah) {
        mutableStateOf(filterConfig.minAmountRupiah.toString())
    }
    var deviceNameInput by remember(relayConfig.deviceName) { mutableStateOf(relayConfig.deviceName) }
    var brokerHostInput by remember(relayConfig.brokerHost) { mutableStateOf(relayConfig.brokerHost) }
    var brokerPortInput by remember(relayConfig.brokerPort) { mutableStateOf(relayConfig.brokerPort.toString()) }
    var brokerUserInput by remember(relayConfig.username) { mutableStateOf(relayConfig.username) }
    var brokerPassInput by remember(relayConfig.password) { mutableStateOf(relayConfig.password) }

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
                    chimeSound = ChimeSoundOption.CUSTOM,
                    customChimeUri = uriStr
                )
            }
            onPreviewChime(ChimeSoundOption.CUSTOM, uriStr)
            Toast.makeText(context, "Nada bel kustom dipilih", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Pengaturan",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // 1. Nada Bel / Chime Picker
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Pilihan Nada Bel (Chime)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    SwitchSettingRow(
                        title = "Aktifkan Nada Bel Pembuka",
                        subtitle = "Putar nada bel sebelum suara membacakan nominal.",
                        checked = audioConfig.chimeEnabled,
                        onCheckedChange = { checked -> onUpdateAudio { it.copy(chimeEnabled = checked) } }
                    )

                    if (audioConfig.chimeEnabled) {
                        fun selectAndPlayChime(option: ChimeSoundOption) {
                            val hasCustomFile = !audioConfig.customChimeUri.isNullOrBlank()
                            if (option == ChimeSoundOption.CUSTOM && !hasCustomFile) {
                                customAudioPicker.launch(arrayOf("audio/*"))
                            } else {
                                onUpdateAudio { it.copy(chimeSound = option) }
                                onPreviewChime(option, audioConfig.customChimeUri)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChimeSoundOption.entries.forEach { option ->
                                val selected = audioConfig.chimeSound == option
                                val hasCustomFile = !audioConfig.customChimeUri.isNullOrBlank()
                                val isPlayingThis = playbackState is PlaybackState.Playing &&
                                    playbackState.chimeOption == option

                                Surface(
                                    onClick = { selectAndPlayChime(option) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isPlayingThis -> Icons.Default.GraphicEq
                                                option == ChimeSoundOption.CUSTOM -> Icons.Default.AudioFile
                                                selected -> Icons.Default.CheckCircle
                                                else -> Icons.Default.MusicNote
                                            },
                                            contentDescription = null,
                                            tint = if (selected || isPlayingThis) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = option.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                                )
                                                if (isPlayingThis) {
                                                    PlayingBadge()
                                                }
                                            }
                                            Text(
                                                text = if (option == ChimeSoundOption.CUSTOM && hasCustomFile) {
                                                    "File kustom terpasang"
                                                } else {
                                                    option.description
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (option == ChimeSoundOption.CUSTOM) {
                                            TextButton(onClick = { customAudioPicker.launch(arrayOf("audio/*")) }) {
                                                Text(if (hasCustomFile) "Ganti" else "Pilih File")
                                            }
                                        }
                                        if (option != ChimeSoundOption.CUSTOM || hasCustomFile) {
                                            IconButton(onClick = { selectAndPlayChime(option) }) {
                                                Icon(
                                                    imageVector = if (isPlayingThis) {
                                                        Icons.AutoMirrored.Filled.VolumeUp
                                                    } else {
                                                        Icons.Default.PlayArrow
                                                    },
                                                    contentDescription = "Putar ${option.label}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Suara Pembaca (TTS)
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Suara Pembaca (Text-to-Speech)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    SwitchSettingRow(
                        title = "Aktifkan Suara TTS",
                        subtitle = "Bacakan nama merchant dan nominal pembayaran.",
                        checked = audioConfig.ttsEnabled,
                        onCheckedChange = { checked -> onUpdateAudio { it.copy(ttsEnabled = checked) } }
                    )

                    if (audioConfig.ttsEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pilih Karakter Suara (${availableVoices.size.coerceAtLeast(1)} tersedia)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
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
                                fun selectAndPlayVoice(voiceName: String) {
                                    onUpdateAudio { it.copy(selectedVoiceName = voiceName) }
                                    onPreviewVoice(voiceName)
                                }

                                availableVoices.forEach { voice ->
                                    val selected = audioConfig.selectedVoiceName == voice.name ||
                                        (audioConfig.selectedVoiceName == null && voice == availableVoices.first())
                                    val isSpeakingThis = playbackState is PlaybackState.Playing &&
                                        playbackState.voiceName == voice.name

                                    Surface(
                                        onClick = { selectAndPlayVoice(voice.name) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        },
                                        border = if (selected) {
                                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                        } else null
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
                                                tint = if (selected || isSpeakingThis) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = voice.displayName,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isSpeakingThis) {
                                                        PlayingBadge()
                                                    }
                                                }
                                                Text(
                                                    text = voice.localeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { selectAndPlayVoice(voice.name) }) {
                                                Icon(
                                                    imageVector = if (isSpeakingThis) {
                                                        Icons.AutoMirrored.Filled.VolumeUp
                                                    } else {
                                                        Icons.Default.PlayArrow
                                                    },
                                                    contentDescription = "Coba Suara",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Text("Gaya Kalimat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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

                        OutlinedTextField(
                            value = templateInput,
                            onValueChange = {
                                templateInput = it
                                onUpdateAudio { cfg -> cfg.copy(speechTemplate = it) }
                            },
                            label = { Text("Template Kalimat") },
                            supportingText = { Text("Gunakan {merchant} dan {amount}") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Kecepatan Bicara: ${String.format("%.1fx", audioConfig.speechRate)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = audioConfig.speechRate,
                            onValueChange = { v -> onUpdateAudio { it.copy(speechRate = (v * 10f).roundToInt() / 10f) } },
                            valueRange = 0.7f..1.5f
                        )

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
                    }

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isTestPlaying = playbackState is PlaybackState.Playing && playbackState.isTest
                        Button(
                            onClick = onTestSound,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isTestPlaying) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Memutar Test...")
                            } else {
                                Text("Test Gabungan (Bel + Suara)")
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenTtsSettings,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("TTS OS")
                        }
                    }
                }
            }
        }

        // 3. Filter & Anti-Duplikat
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Filter Notifikasi & Anti-Duplikat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    SwitchSettingRow(
                        title = "Abaikan Notifikasi Berjalan",
                        subtitle = "Mencegah notifikasi ongoing/persisten terbaca sebagai transaksi.",
                        checked = filterConfig.ignoreOngoingNotifications,
                        onCheckedChange = { checked -> onUpdateFilter { it.copy(ignoreOngoingNotifications = checked) } }
                    )

                    OutlinedTextField(
                        value = minAmountInput,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() }
                            minAmountInput = clean
                            onUpdateFilter { it.copy(minAmountRupiah = clean.toLongOrNull() ?: 0L) }
                        },
                        label = { Text("Minimal Nominal (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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

        // 4. Relay & Broker MQTT
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Relay 2 HP & Broker MQTT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = deviceNameInput,
                        onValueChange = {
                            deviceNameInput = it
                            onUpdateRelay { cfg -> cfg.copy(deviceName = it) }
                        },
                        label = { Text("Nama Perangkat Ini") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    SwitchSettingRow(
                        title = "Bunyikan Juga di HP Listener",
                        subtitle = "Saat mode HP Listener aktif, tetap putar suara lokal selain mengirim ke HP Speaker.",
                        checked = relayConfig.playLocalSoundInListenerMode,
                        onCheckedChange = { checked -> onUpdateRelay { it.copy(playLocalSoundInListenerMode = checked) } }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    SwitchSettingRow(
                        title = "Gunakan Broker MQTT Kustom",
                        subtitle = "Default memakai broker.emqx.io (TLS) dengan enkripsi AES-256-GCM.",
                        checked = relayConfig.useCustomBroker,
                        onCheckedChange = { checked -> onUpdateRelay { it.copy(useCustomBroker = checked) } }
                    )

                    if (relayConfig.useCustomBroker) {
                        OutlinedTextField(
                            value = brokerHostInput,
                            onValueChange = { brokerHostInput = it },
                            label = { Text("Host Broker") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = brokerPortInput,
                                onValueChange = { brokerPortInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Port") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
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
                        OutlinedTextField(
                            value = brokerUserInput,
                            onValueChange = { brokerUserInput = it },
                            label = { Text("Username (opsional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = brokerPassInput,
                            onValueChange = { brokerPassInput = it },
                            label = { Text("Password (opsional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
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
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simpan & Terapkan Broker")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayingBadge() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    ) {
        Text(
            text = "Memutar...",
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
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
