package com.gustirafi.gopaysoundlistener.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.gopaysoundlistener.NotificationLog
import com.gustirafi.gopaysoundlistener.audio.PlaybackState
import com.gustirafi.gopaysoundlistener.data.DeliveryStatus
import com.gustirafi.gopaysoundlistener.data.PaymentEvent
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.ui.components.MerchantLogo
import com.gustirafi.gopaysoundlistener.ui.theme.AmberWarning
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.EmptyStateView
import com.gustirafi.gopaysoundlistener.ui.theme.GreenSuccess
import com.gustirafi.gopaysoundlistener.ui.theme.LimeDeep
import com.gustirafi.gopaysoundlistener.ui.theme.LimeHero
import com.gustirafi.gopaysoundlistener.ui.theme.LimeSoft
import com.gustirafi.gopaysoundlistener.ui.theme.PositiveGreen
import com.gustirafi.gopaysoundlistener.ui.theme.RedError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    events: List<PaymentEvent>,
    rawLogs: List<NotificationLog.Entry>,
    todayCount: Int,
    todayTotalAmount: Long,
    monitoredPackages: Set<String>,
    playbackState: PlaybackState,
    onReplaySound: (PaymentEvent) -> Unit,
    onClearHistory: () -> Unit,
    onClearRawLogs: () -> Unit,
    onMonitorPackage: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var txQuery by remember { mutableStateOf("") }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale("id", "ID")) }
    val rawTimeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val filteredEvents = remember(events, txQuery) {
        if (txQuery.isBlank()) events
        else events.filter {
            it.merchantName.contains(txQuery, ignoreCase = true) ||
                it.formattedAmount.contains(txQuery, ignoreCase = true) ||
                it.rawText.contains(txQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Hapus pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Riwayat",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            val canClear = (tabIndex == 0 && events.isNotEmpty()) || (tabIndex == 1 && rawLogs.isNotEmpty())
            if (canClear) {
                Surface(
                    onClick = { if (tabIndex == 0) onClearHistory() else onClearRawLogs() },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (tabIndex == 0) "Hapus" else "Bersihkan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Soft Segmented Tab Switcher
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
                listOf("Transaksi (${events.size})", "Log Notifikasi (${rawLogs.size})").forEachIndexed { idx, label ->
                    val selected = tabIndex == idx
                    Surface(
                        onClick = { tabIndex = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (tabIndex == 0) {
            // Total Hari Ini Lime Summary Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = LimeSoft
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total Hari Ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = PositiveGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = PaymentNotificationParser.formatRupiah(todayTotalAmount),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111827)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = LimeHero
                    ) {
                        Text(
                            text = "$todayCount Masuk",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = LimeDeep
                        )
                    }
                }
            }

            SoftSearchBar(
                value = txQuery,
                onValueChange = { txQuery = it },
                placeholder = "Cari riwayat transaksi..."
            )

            if (filteredEvents.isEmpty()) {
                EmptyStateView(
                    icon = if (txQuery.isNotBlank()) Icons.Outlined.SearchOff else Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = if (txQuery.isNotBlank()) "Transaksi Tidak Ditemukan" else "Belum Ada Pembayaran",
                    subtitle = if (txQuery.isNotBlank()) {
                        "Tidak ada transaksi yang cocok dengan '$txQuery'."
                    } else {
                        "Transaksi yang terdeteksi atau diterima dari HP Listener akan tampil di sini."
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "Hari Ini",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                        )
                    }
                    items(filteredEvents, key = { it.eventId }) { event ->
                        val isPlayingThis = playbackState is PlaybackState.Playing &&
                            playbackState.eventId == event.eventId
                        PaymentEventRow(
                            event = event,
                            timeLabel = timeFmt.format(Date(event.timestamp)),
                            isPlaying = isPlayingThis,
                            onReplaySound = { onReplaySound(event) }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        } else {
            val context = LocalContext.current
            var pkgFilter by remember { mutableStateOf("") }
            val filteredLogs = remember(rawLogs, pkgFilter) {
                if (pkgFilter.isBlank()) rawLogs
                else rawLogs.filter {
                    it.pkg.contains(pkgFilter, ignoreCase = true) ||
                        it.title.orEmpty().contains(pkgFilter, ignoreCase = true) ||
                        it.text.orEmpty().contains(pkgFilter, ignoreCase = true)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftSearchBar(
                    value = pkgFilter,
                    onValueChange = { pkgFilter = it },
                    placeholder = "Cari aplikasi atau isi notifikasi..."
                )

                if (filteredLogs.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.NotificationsNone,
                        title = "Belum Ada Notifikasi Masuk",
                        subtitle = "Semua notifikasi yang masuk ke HP akan tercatat di sini supaya Anda bisa mengecek teksnya atau menambahkannya ke aplikasi terpantau.",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLogs) { entry ->
                            val alreadyMonitored = entry.pkg in monitoredPackages
                            CleanCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "[${rawTimeFmt.format(Date(entry.timestamp))}] ${entry.pkg}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        entry.matchedMerchant?.let { merchant ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = GreenSuccess.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = merchant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GreenSuccess
                                                )
                                            }
                                        }
                                    }
                                    entry.title?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    }
                                    (entry.bigText ?: entry.text)?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!alreadyMonitored) {
                                        OutlinedButton(
                                            onClick = {
                                                onMonitorPackage(entry.pkg)
                                                Toast.makeText(context, "${entry.pkg} ditambahkan", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Pantau App Ini")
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
}

@Composable
private fun PaymentEventRow(
    event: PaymentEvent,
    timeLabel: String,
    isPlaying: Boolean,
    onReplaySound: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isPlaying) LimeSoft.copy(alpha = 0.7f) else Color.Transparent)
            .padding(vertical = 6.dp, horizontal = if (isPlaying) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MerchantLogo(
            merchantId = event.merchantId,
            displayName = event.merchantName,
            size = 42.dp,
            cornerRadius = 999.dp
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = event.merchantName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val sub = buildString {
                    append(timeLabel)
                    append(" • ")
                    append(
                        when {
                            isPlaying -> "Memutar..."
                            event.deliveryStatus == DeliveryStatus.FAILED -> "Gagal Kirim"
                            event.deliveryStatus == DeliveryStatus.PENDING -> "Mengirim..."
                            event.deliveryStatus == DeliveryStatus.RECEIVED_REMOTE -> "Dari Listener"
                            else -> "Dibacakan"
                        }
                    )
                }
                val subColor = when {
                    isPlaying -> MaterialTheme.colorScheme.primary
                    event.deliveryStatus == DeliveryStatus.FAILED -> RedError
                    event.deliveryStatus == DeliveryStatus.PENDING -> AmberWarning
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }

        Text(
            text = event.formattedAmount.takeIf { it.isNotBlank() }?.let { "+$it" } ?: "-",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = PositiveGreen
        )

        IconButton(
            onClick = onReplaySound,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isPlaying) LimeHero else MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                contentDescription = "Putar Ulang Suara",
                tint = if (isPlaying) LimeDeep else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
