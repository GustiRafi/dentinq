package com.gustirafi.dentiq.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.data.BranchChannel
import com.gustirafi.dentiq.data.MerchantRule
import com.gustirafi.dentiq.ui.theme.CleanBottomSheet
import com.gustirafi.dentiq.ui.theme.CleanDialog
import com.gustirafi.dentiq.ui.theme.CleanTextField
import com.gustirafi.dentiq.ui.theme.LocalPaySoundExtraColors

@Composable
fun BranchManagementSheet(
    branches: List<BranchChannel>,
    branchSpeakers: Map<String, Map<String, String>>,
    merchantRules: List<MerchantRule>,
    onAddBranch: (name: String, keywords: List<String>, merchantRuleIds: List<String>) -> Unit,
    onUpdateBranch: (BranchChannel) -> Unit,
    onRegenerateBranchCode: (String) -> Unit,
    onRemoveBranch: (String) -> Unit,
    onTestBranchSound: (BranchChannel) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extraColors = LocalPaySoundExtraColors.current

    var showEditorFor by remember { mutableStateOf<BranchChannel?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var qrBranch by remember { mutableStateOf<BranchChannel?>(null) }

    CleanBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.branch_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.branch_sheet_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (branches.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.branch_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(branches, key = { it.id }) { branch ->
                        val onlineMap = branchSpeakers[branch.id].orEmpty()
                        val onlineCount = onlineMap.size
                        val onlineNames = onlineMap.values.joinToString(", ")

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = branch.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = {
                                                isCreatingNew = false
                                                showEditorFor = branch
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onRemoveBranch(branch.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Live online/offline speaker indicator
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (onlineCount > 0) extraColors.successColor else extraColors.warningColor)
                                    )
                                    Text(
                                        text = if (onlineCount > 0) {
                                            stringResource(R.string.branch_online_speakers, onlineCount, onlineNames)
                                        } else {
                                            stringResource(R.string.branch_offline_speakers)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (onlineCount > 0) extraColors.successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Pairing code row
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = branch.pairingCode,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(branch.pairingCode))
                                                    Toast.makeText(context, context.getString(R.string.pairing_code_copied), Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                                            }
                                            IconButton(
                                                onClick = { qrBranch = branch },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    onRegenerateBranchCode(branch.id)
                                                    Toast.makeText(context, context.getString(R.string.pairing_new_generated), Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }

                                // Routing summary + Test Branch Sound button
                                val appNames = branch.merchantRuleIds.mapNotNull { id ->
                                    merchantRules.find { it.id == id }?.displayName
                                }
                                val routingSummary = buildList {
                                    if (branch.keywords.isNotEmpty()) add("Kata: ${branch.keywords.joinToString(", ")}")
                                    if (appNames.isNotEmpty()) add("App: ${appNames.joinToString(", ")}")
                                }.joinToString(" • ").ifBlank { stringResource(R.string.branch_routing_none) }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = routingSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            onTestBranchSound(branch)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.branch_test_sent, branch.name),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.branch_test_sound),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    isCreatingNew = true
                    showEditorFor = null
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.branch_add_btn), fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (isCreatingNew || showEditorFor != null) {
        BranchEditorDialog(
            initial = showEditorFor,
            merchantRules = merchantRules,
            onSave = { name, keywords, ruleIds ->
                val editing = showEditorFor
                if (editing != null) {
                    onUpdateBranch(
                        editing.copy(
                            name = name,
                            keywords = keywords,
                            merchantRuleIds = ruleIds
                        )
                    )
                } else {
                    onAddBranch(name, keywords, ruleIds)
                }
                isCreatingNew = false
                showEditorFor = null
            },
            onDismiss = {
                isCreatingNew = false
                showEditorFor = null
            }
        )
    }

    qrBranch?.let { branch ->
        BranchQrDialog(
            branch = branch,
            onDismiss = { qrBranch = null }
        )
    }
}

@Composable
private fun BranchQrDialog(
    branch: BranchChannel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val qrBitmap = remember(branch.pairingCode) {
        runCatching {
            val size = 512
            val bits = com.google.zxing.qrcode.QRCodeWriter().encode(
                branch.pairingCode,
                com.google.zxing.BarcodeFormat.QR_CODE,
                size,
                size
            )
            val pixels = IntArray(size * size) { idx ->
                val x = idx % size
                val y = idx / size
                if (bits[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
            android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    CleanDialog(
        onDismissRequest = onDismiss,
        title = "${branch.name} (${branch.roomId})",
        confirmButton = {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(branch.pairingCode))
                    Toast.makeText(context, context.getString(R.string.pairing_code_copied), Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.action_copy_and_close))
            }
        }
    ) {
        if (qrBitmap != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = branch.pairingCode,
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
        }
        Text(
            text = branch.pairingCode,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun BranchEditorDialog(
    initial: BranchChannel?,
    merchantRules: List<MerchantRule>,
    onSave: (name: String, keywords: List<String>, merchantRuleIds: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var keywordsText by remember(initial) { mutableStateOf(initial?.keywords?.joinToString(", ").orEmpty()) }
    var selectedRuleIds by remember(initial) { mutableStateOf(initial?.merchantRuleIds?.toSet() ?: emptySet()) }

    CleanDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (initial == null) R.string.branch_editor_add_title else R.string.branch_editor_edit_title),
        confirmButton = {
            Button(
                onClick = {
                    val kws = keywordsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(name.trim().ifBlank { "Cabang" }, kws, selectedRuleIds.toList())
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    ) {
        CleanTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.branch_name_label),
            placeholder = stringResource(R.string.branch_name_placeholder),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        CleanTextField(
            value = keywordsText,
            onValueChange = { keywordsText = it },
            label = stringResource(R.string.branch_keywords_label),
            placeholder = stringResource(R.string.branch_keywords_placeholder),
            singleLine = false,
            modifier = Modifier.fillMaxWidth()
        )

        if (merchantRules.isNotEmpty()) {
            Text(
                text = stringResource(R.string.branch_apps_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                merchantRules.forEach { rule ->
                    val selected = rule.id in selectedRuleIds
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedRuleIds = if (selected) selectedRuleIds - rule.id else selectedRuleIds + rule.id
                        },
                        label = { Text(rule.displayName, maxLines = 1) }
                    )
                }
            }
        }
    }
}
