package com.gustirafi.gopaysoundlistener.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.gustirafi.gopaysoundlistener.ui.theme.CleanSwitch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gustirafi.gopaysoundlistener.data.FilterMode
import com.gustirafi.gopaysoundlistener.data.MerchantCategory
import com.gustirafi.gopaysoundlistener.data.MerchantRule
import com.gustirafi.gopaysoundlistener.parser.InstalledAppInfo
import com.gustirafi.gopaysoundlistener.parser.InstalledAppsHelper
import com.gustirafi.gopaysoundlistener.parser.ParseResult
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.ui.components.MerchantLogo
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.EmptyStateView
import com.gustirafi.gopaysoundlistener.ui.theme.GreenSuccess

private enum class AppFilterTab(val label: String) {
    ALL("Semua"),
    INSTALLED("Terpasang"),
    EWALLET("E-Wallet"),
    BANK("Bank & QRIS"),
    CUSTOM("Kustom")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    rules: List<MerchantRule>,
    parser: PaymentNotificationParser,
    onToggleRule: (String, Boolean) -> Unit,
    onUpdateRule: (MerchantRule) -> Unit,
    onAddCustomApp: (String, String) -> Unit,
    onRemoveCustomRule: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(AppFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<MerchantRule?>(null) }

    val installedMap = remember(rules) {
        rules.associate { rule ->
            rule.id to InstalledAppsHelper.isAnyPackageInstalled(context, rule.packageNames)
        }
    }

    val iconMap = remember(rules) {
        rules.associate { rule ->
            rule.id to InstalledAppsHelper.loadIconForPackages(context, rule.packageNames)
        }
    }

    val filteredRules = remember(rules, selectedTab, searchQuery, installedMap) {
        rules.filter { rule ->
            if (rule.packageNames.isEmpty() && !rule.isCustom) return@filter false
            val tabMatch = when (selectedTab) {
                AppFilterTab.ALL -> true
                AppFilterTab.INSTALLED -> installedMap[rule.id] == true
                AppFilterTab.EWALLET -> rule.category == MerchantCategory.EWALLET
                AppFilterTab.BANK -> rule.category == MerchantCategory.BANK
                AppFilterTab.CUSTOM -> rule.isCustom
            }
            val queryMatch = searchQuery.isBlank() ||
                rule.displayName.contains(searchQuery, ignoreCase = true) ||
                rule.packageNames.any { it.contains(searchQuery, ignoreCase = true) }
            tabMatch && queryMatch
        }.sortedByDescending { installedMap[it.id] == true }
    }

    val activeCount = rules.count { it.enabled && it.packageNames.isNotEmpty() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aplikasi Terpantau",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "$activeCount aktif • Ketuk kartu untuk atur filter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showAppPicker = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah App")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari merchant atau package...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFilterTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }

        if (filteredRules.isEmpty()) {
            item {
                EmptyStateView(
                    icon = if (searchQuery.isNotBlank()) Icons.Outlined.SearchOff else Icons.Outlined.Apps,
                    title = if (searchQuery.isNotBlank()) "Aplikasi Tidak Ditemukan" else "Belum Ada Aplikasi di Kategori Ini",
                    subtitle = if (searchQuery.isNotBlank()) {
                        "Coba kata kunci lain atau ketuk '+ Tambah App' untuk memilih dari aplikasi terpasang."
                    } else {
                        "Ketuk '+ Tambah App' untuk menambahkan aplikasi pembayaran lainnya."
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                )
            }
        } else {
            items(filteredRules, key = { it.id }) { rule ->
                MerchantRuleCard(
                    rule = rule,
                    isInstalled = installedMap[rule.id] == true,
                    iconBitmap = iconMap[rule.id],
                    onToggle = { enabled -> onToggleRule(rule.id, enabled) },
                    onEdit = { editingRule = rule }
                )
            }
        }
    }

    if (showAppPicker) {
        InstalledAppPickerSheet(
            alreadyMonitoredPackages = rules.flatMap { it.packageNames }.toSet(),
            onDismiss = { showAppPicker = false },
            onSelectApp = { app ->
                onAddCustomApp(app.appName, app.packageName)
                showAppPicker = false
            }
        )
    }

    editingRule?.let { rule ->
        MerchantRuleEditorDialog(
            rule = rule,
            parser = parser,
            onDismiss = { editingRule = null },
            onSave = { updated ->
                onUpdateRule(updated)
                editingRule = null
            },
            onDeleteCustom = if (rule.isCustom) {
                {
                    onRemoveCustomRule(rule.id)
                    editingRule = null
                }
            } else null
        )
    }
}

@Composable
private fun MerchantRuleCard(
    rule: MerchantRule,
    isInstalled: Boolean,
    iconBitmap: Bitmap?,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    CleanCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MerchantLogo(
                merchantId = rule.id,
                displayName = rule.displayName,
                iconBitmap = iconBitmap,
                size = 44.dp,
                cornerRadius = 12.dp
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = rule.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isInstalled) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GreenSuccess.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "Terpasang",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenSuccess,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Text(
                    text = if (rule.isCustom) {
                        rule.packageNames.firstOrNull().orEmpty()
                    } else {
                        "${rule.category.label} • ${rule.filterMode.label}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            CleanSwitch(
                checked = rule.enabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstalledAppPickerSheet(
    alreadyMonitoredPackages: Set<String>,
    onDismiss: () -> Unit,
    onSelectApp: (InstalledAppInfo) -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = InstalledAppsHelper.loadLauncherApps(context)
        loading = false
    }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter {
            it.appName.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Pilih Aplikasi Terpasang",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari nama aplikasi atau package...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.SearchOff,
                    title = "Aplikasi Tidak Ditemukan",
                    subtitle = "Tidak ada aplikasi yang cocok dengan pencarian '$query'.",
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isMonitored = app.packageName in alreadyMonitoredPackages
                        CleanCard(
                            onClick = { onSelectApp(app) },
                            cornerRadius = 14.dp,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap.asImageBitmap(),
                                        contentDescription = app.appName,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (isMonitored) "Aktifkan" else "Tambah",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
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
private fun MerchantRuleEditorDialog(
    rule: MerchantRule,
    parser: PaymentNotificationParser,
    onDismiss: () -> Unit,
    onSave: (MerchantRule) -> Unit,
    onDeleteCustom: (() -> Unit)?
) {
    var displayName by remember { mutableStateOf(rule.displayName) }
    var packagesText by remember { mutableStateOf(rule.packageNames.joinToString(", ")) }
    var positiveText by remember { mutableStateOf(rule.positiveKeywords.joinToString(", ")) }
    var negativeText by remember { mutableStateOf(rule.negativeKeywords.joinToString(", ")) }
    var filterMode by remember { mutableStateOf(rule.filterMode) }
    var sampleNotif by remember { mutableStateOf("Pembayaran QRIS sebesar Rp 35.000 telah diterima") }
    var testResultText by remember { mutableStateOf<String?>(null) }

    fun buildCandidate(): MerchantRule = rule.copy(
        displayName = displayName.trim().ifBlank { rule.displayName },
        packageNames = packagesText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        positiveKeywords = positiveText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        negativeKeywords = negativeText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        filterMode = filterMode
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Atur ${rule.displayName}", modifier = Modifier.weight(1f))
                if (onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Nama Merchant di Suara") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = packagesText,
                        onValueChange = { packagesText = it },
                        label = { Text("Package Name (pisah koma)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Mode Filter Notifikasi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FilterMode.entries.forEach { modeOption ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = filterMode == modeOption,
                                onClick = { filterMode = modeOption }
                            )
                            Column {
                                Text(modeOption.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    modeOption.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = positiveText,
                        onValueChange = { positiveText = it },
                        label = { Text("Kata Kunci Masuk (pisah koma)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = negativeText,
                        onValueChange = { negativeText = it },
                        label = { Text("Kata Kunci Diabaikan (pisah koma)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = sampleNotif,
                        onValueChange = { sampleNotif = it },
                        label = { Text("Uji Teks Notifikasi") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val candidate = buildCandidate().copy(enabled = true)
                            val pkg = candidate.packageNames.firstOrNull() ?: "com.test.app"
                            testResultText = when (val res = parser.previewParse(
                                packageName = pkg,
                                title = candidate.displayName,
                                text = sampleNotif,
                                rules = listOf(candidate)
                            )) {
                                is ParseResult.Matched -> "COCOK: ${res.event.merchantName} • ${res.event.formattedAmount}"
                                is ParseResult.Ignored -> "DIABAIKAN: ${res.reason}"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Uji Parser")
                    }
                    testResultText?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (msg.startsWith("COCOK")) GreenSuccess else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(buildCandidate()) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
