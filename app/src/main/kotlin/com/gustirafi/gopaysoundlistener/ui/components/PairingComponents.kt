package com.gustirafi.gopaysoundlistener.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.gustirafi.gopaysoundlistener.data.AppMode
import com.gustirafi.gopaysoundlistener.data.MerchantRule
import com.gustirafi.gopaysoundlistener.data.RelayConfig
import com.gustirafi.gopaysoundlistener.data.RelayConnectionState
import com.gustirafi.gopaysoundlistener.ui.theme.AmberWarning
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.GreenSuccess
import com.gustirafi.gopaysoundlistener.ui.theme.RedError

@Composable
fun RelayStatusPill(
    state: RelayConnectionState,
    onDarkBackground: Boolean = false
) {
    val (label, dotColor, bgColor) = when (state) {
        RelayConnectionState.Connected -> Triple(
            "Terhubung",
            if (onDarkBackground) Color(0xFF86EFAC) else GreenSuccess,
            if (onDarkBackground) Color.White.copy(alpha = 0.16f) else GreenSuccess.copy(alpha = 0.12f)
        )
        RelayConnectionState.Connecting -> Triple(
            "Menghubungkan",
            if (onDarkBackground) Color(0xFFFDE68A) else AmberWarning,
            if (onDarkBackground) Color.White.copy(alpha = 0.16f) else AmberWarning.copy(alpha = 0.12f)
        )
        RelayConnectionState.Disconnected -> Triple(
            "Terputus",
            if (onDarkBackground) Color.White.copy(alpha = 0.7f) else Color.Gray,
            if (onDarkBackground) Color.White.copy(alpha = 0.12f) else Color.Gray.copy(alpha = 0.12f)
        )
        is RelayConnectionState.Error -> Triple(
            "Gangguan",
            if (onDarkBackground) Color(0xFFFCA5A5) else RedError,
            if (onDarkBackground) Color.White.copy(alpha = 0.16f) else RedError.copy(alpha = 0.12f)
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
    onGenerateNew: () -> Unit,
    onApplyPairingCode: (String) -> Result<RelayConfig>,
    onReconnect: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showJoinDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }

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
                        text = "Pairing 2 HP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (mode == AppMode.SPEAKER_ONLY) {
                            "Bagikan kode ini ke HP Listener"
                        } else {
                            "Samakan kode dengan HP Speaker"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RelayStatusPill(connectionState)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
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
                            text = "KODE ROOM : PIN",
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
                            Toast.makeText(context, "Kode pairing disalin", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Salin Kode")
                        }
                        IconButton(onClick = { showQrDialog = true }) {
                            Icon(Icons.Default.QrCode2, contentDescription = "QR Code")
                        }
                    }
                }
            }

            if (connectionState is RelayConnectionState.Error) {
                Text(
                    text = connectionState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = RedError
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showJoinDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Input Kode")
                }
                OutlinedButton(
                    onClick = onGenerateNew,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kode Baru")
                }
            }

            if (connectionState !is RelayConnectionState.Connected) {
                TextButton(
                    onClick = onReconnect,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Hubungkan Ulang Relay")
                }
            }
        }
    }

    if (showJoinDialog) {
        var input by remember { mutableStateOf(relayConfig.pairingCode) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            title = { Text("Masukkan Kode Pairing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tempel kode ROOM:PIN dari HP pasangan Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            error = null
                        },
                        label = { Text("Kode Pairing") },
                        placeholder = { Text("PS-8F3K9A:482910") },
                        singleLine = true,
                        isError = error != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, color = RedError, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onApplyPairingCode(input)
                        .onSuccess {
                            showJoinDialog = false
                            Toast.makeText(context, "Pairing diperbarui", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { error = it.message }
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showQrDialog) {
        val qrBitmap = remember(relayConfig.pairingCode) {
            generateQrBitmap(relayConfig.pairingCode, 512)
        }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("QR Pairing (${relayConfig.roomId})") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Pairing",
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(8.dp)
                        )
                    }
                    Text(
                        text = relayConfig.pairingCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(relayConfig.pairingCode))
                    Toast.makeText(context, "Kode disalin", Toast.LENGTH_SHORT).show()
                    showQrDialog = false
                }) {
                    Text("Salin & Tutup")
                }
            }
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
    var selectedRule by remember { mutableStateOf(activeRules.first()) }
    var expanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("25000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simulasi Pembayaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Uji suara bel & TTS atau pengiriman ke HP Speaker (nominal simulasi tidak disimpan).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedRule.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Merchant") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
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
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toLongOrNull()?.takeIf { it > 0 } ?: 25000L
                    onSimulate(selectedRule, amount)
                    onDismiss()
                }
            ) {
                Text("Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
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
