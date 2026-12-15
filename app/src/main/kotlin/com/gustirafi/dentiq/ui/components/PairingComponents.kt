package com.gustirafi.dentiq.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.data.AppMode
import com.gustirafi.dentiq.data.MerchantRule
import com.gustirafi.dentiq.data.RelayConfig
import com.gustirafi.dentiq.data.RelayConnectionState
import com.gustirafi.dentiq.ui.theme.CleanCard
import com.gustirafi.dentiq.ui.theme.CleanDialog
import com.gustirafi.dentiq.ui.theme.CleanTextField
import com.gustirafi.dentiq.ui.theme.LocalPaySoundExtraColors
import com.gustirafi.dentiq.ui.theme.cleanTextFieldColors

@Composable
fun RelayStatusPill(
    state: RelayConnectionState,
    onDarkBackground: Boolean = false
) {
    val extraColors = LocalPaySoundExtraColors.current
    val (label, dotColor, bgColor) = when (state) {
        RelayConnectionState.Connected -> Triple(
            stringResource(R.string.relay_status_connected),
            if (onDarkBackground) Color(0xFF1A2E05) else extraColors.successColor,
            if (onDarkBackground) Color.White else extraColors.successColor.copy(alpha = 0.14f)
        )
        RelayConnectionState.Connecting -> Triple(
            stringResource(R.string.relay_status_connecting),
            if (onDarkBackground) Color(0xFFFDE68A) else extraColors.warningColor,
            if (onDarkBackground) Color.White.copy(alpha = 0.16f) else extraColors.warningColor.copy(alpha = 0.14f)
        )
        RelayConnectionState.Disconnected -> Triple(
            stringResource(R.string.relay_status_disconnected),
            if (onDarkBackground) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
            if (onDarkBackground) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
        )
        is RelayConnectionState.Error -> Triple(
            stringResource(R.string.relay_status_error),
            if (onDarkBackground) Color(0xFFFCA5A5) else extraColors.errorColor,
            if (onDarkBackground) Color.White.copy(alpha = 0.16f) else extraColors.errorColor.copy(alpha = 0.14f)
        )
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor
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
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = dotColor
            )
        }
    }
}

@Composable
fun PairingSectionCard(
    mode: AppMode,
    relayConfig: RelayConfig,
    connectionState: RelayConnectionState,
    connectedSpeakers: Map<String, String>,
    onGenerateNew: () -> Unit,
    onApplyPairingCode: (String) -> Result<RelayConfig>,
    onReconnect: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extraColors = LocalPaySoundExtraColors.current
    var showQrDialog by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showQrScanner = true
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.pairing_scanner_camera_permission_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val openQrScanner = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            showQrScanner = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val isConnected = connectionState is RelayConnectionState.Connected
    var isEditingSpeakerCode by remember { mutableStateOf(false) }
    var speakerCodeInput by remember(relayConfig.pairingCode) { mutableStateOf(relayConfig.pairingCode) }
    var speakerCodeError by remember { mutableStateOf<String?>(null) }

    val applyAndConnect: (String) -> Unit = { code ->
        onApplyPairingCode(code)
            .onSuccess {
                speakerCodeInput = it.pairingCode
                speakerCodeError = null
                isEditingSpeakerCode = false
                onReconnect()
                Toast.makeText(
                    context,
                    context.getString(R.string.pairing_updated),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .onFailure { speakerCodeError = it.message }
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pairing_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            mode == AppMode.SPEAKER_ONLY && isConnected ->
                                stringResource(R.string.pairing_sub_speaker_connected)
                            mode == AppMode.SPEAKER_ONLY ->
                                stringResource(R.string.pairing_sub_speaker)
                            else ->
                                stringResource(R.string.pairing_sub_listener)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RelayStatusPill(connectionState)
            }

            if (mode == AppMode.LISTENER_ONLY) {
                // LISTENER MODE: Show Room:PIN + Copy + QR + Connected Speakers count + New Code only
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.pairing_room_pin_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = relayConfig.pairingCode,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(relayConfig.pairingCode))
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.pairing_code_copied),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.pairing_copy_cd)
                                )
                            }
                            IconButton(onClick = { showQrDialog = true }) {
                                Icon(
                                    Icons.Default.QrCode2,
                                    contentDescription = stringResource(R.string.pairing_qr_cd)
                                )
                            }
                        }
                    }
                }

                // Connected Speaker Devices Counter
                val speakerCount = connectedSpeakers.size
                val speakerNames = connectedSpeakers.values.distinct()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (speakerCount > 0) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speaker,
                            contentDescription = null,
                            tint = if (speakerCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (speakerCount) {
                                    0 -> stringResource(R.string.pairing_no_speakers)
                                    1 -> stringResource(R.string.pairing_speakers_connected, 1)
                                    else -> stringResource(R.string.pairing_speakers_connected_plural, speakerCount)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (speakerCount > 0) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (speakerNames.isNotEmpty()) {
                                Text(
                                    text = speakerNames.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }

                if (connectionState is RelayConnectionState.Error) {
                    Text(
                        text = connectionState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = extraColors.errorColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onGenerateNew,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.pairing_new_code))
                    }
                    if (!isConnected) {
                        Button(
                            onClick = onReconnect,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.pairing_reconnect))
                        }
                    }
                }
            } else {
                // SPEAKER MODE: Direct inline input when not connected (or editing); hide input when connected!
                if (isConnected && !isEditingSpeakerCode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.pairing_connected_room, relayConfig.roomId),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = relayConfig.deviceName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    speakerCodeInput = ""
                                    speakerCodeError = null
                                    isEditingSpeakerCode = true
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.pairing_change_code))
                            }
                        }
                    }
                } else {
                    TextField(
                        value = speakerCodeInput,
                        onValueChange = {
                            speakerCodeInput = it
                            speakerCodeError = null
                        },
                        label = { Text(stringResource(R.string.pairing_code_label)) },
                        placeholder = { Text("PS-8F3K9A:482910") },
                        singleLine = true,
                        isError = speakerCodeError != null,
                        trailingIcon = {
                            IconButton(onClick = openQrScanner) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = stringResource(R.string.pairing_scan_qr_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            errorContainerColor = MaterialTheme.colorScheme.surface,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            errorIndicatorColor = Color.Transparent,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (speakerCodeError != null) {
                        Text(
                            text = speakerCodeError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = extraColors.errorColor
                        )
                    } else if (relayConfig.isPaired && connectionState is RelayConnectionState.Error) {
                        Text(
                            text = connectionState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = extraColors.errorColor
                        )
                    }

                    val isConnecting = connectionState is RelayConnectionState.Connecting &&
                        relayConfig.isPaired &&
                        speakerCodeInput.isNotBlank()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isConnected && isEditingSpeakerCode) {
                            OutlinedButton(
                                onClick = {
                                    isEditingSpeakerCode = false
                                    speakerCodeError = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        } else {
                            OutlinedButton(
                                enabled = !isConnecting,
                                onClick = openQrScanner,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.pairing_scan_qr),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Button(
                            enabled = speakerCodeInput.isNotBlank() && !isConnecting,
                            onClick = { applyAndConnect(speakerCodeInput) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isConnecting) {
                                    stringResource(R.string.home_status_connecting)
                                } else {
                                    stringResource(R.string.pairing_connect_button)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        val qrBitmap = remember(relayConfig.pairingCode) {
            generateQrBitmap(relayConfig.pairingCode, 512)
        }
        CleanDialog(
            onDismissRequest = { showQrDialog = false },
            title = stringResource(R.string.pairing_qr_title, relayConfig.roomId),
            icon = Icons.Default.QrCode2,
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    onClick = {
                        clipboard.setText(AnnotatedString(relayConfig.pairingCode))
                        Toast.makeText(
                            context,
                            context.getString(R.string.pairing_code_copied_short),
                            Toast.LENGTH_SHORT
                        ).show()
                        showQrDialog = false
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_copy_and_close), fontWeight = FontWeight.SemiBold)
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.pairing_qr_cd),
                            modifier = Modifier
                                .size(216.dp)
                                .padding(12.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = relayConfig.pairingCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onCodeScanned = { scannedCode ->
                showQrScanner = false
                applyAndConnect(scannedCode)
            },
            onDismiss = { showQrScanner = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulatePaymentDialog(
    rules: List<MerchantRule>,
    onDismiss: () -> Unit,
    onSimulate: (MerchantRule, Long) -> Unit
) {
    val activeRules = remember(rules) { rules.filter { it.enabled && it.packageNames.isNotEmpty() }.ifEmpty { rules } }
    var selectedRule by remember(activeRules) { mutableStateOf(activeRules.first()) }
    var expanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("25000") }

    CleanDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.simulate_dialog_title),
        icon = Icons.Default.NotificationsActive,
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    val amount = amountText.toLongOrNull()?.takeIf { it > 0 } ?: 25000L
                    onSimulate(selectedRule, amount)
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.action_send), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    ) {
        Text(
            text = stringResource(R.string.simulate_dialog_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            TextField(
                value = selectedRule.displayName,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.simulate_merchant_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                shape = RoundedCornerShape(14.dp),
                colors = cleanTextFieldColors(),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                activeRules.forEach { rule ->
                    DropdownMenuItem(
                        text = { Text(rule.displayName) },
                        onClick = {
                            selectedRule = rule
                            expanded = false
                        }
                    )
                }
            }
        }
        CleanTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
            label = stringResource(R.string.simulate_amount_label),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun generateQrBitmap(content: String, size: Int): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
    bmp
}.getOrNull()
