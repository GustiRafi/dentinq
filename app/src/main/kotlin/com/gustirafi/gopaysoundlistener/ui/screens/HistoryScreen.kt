package com.gustirafi.gopaysoundlistener.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.gopaysoundlistener.NotificationLog
import com.gustirafi.gopaysoundlistener.R
import com.gustirafi.gopaysoundlistener.audio.PlaybackState
import com.gustirafi.gopaysoundlistener.data.DeliveryStatus
import com.gustirafi.gopaysoundlistener.data.PaymentEvent
import com.gustirafi.gopaysoundlistener.parser.PaymentNotificationParser
import com.gustirafi.gopaysoundlistener.ui.components.MerchantLogo
import com.gustirafi.gopaysoundlistener.ui.theme.CleanCard
import com.gustirafi.gopaysoundlistener.ui.theme.EmptyStateView
import com.gustirafi.gopaysoundlistener.ui.theme.LocalPaySoundExtraColors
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
    val extraColors = LocalPaySoundExtraColors.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var txQuery by remember { mutableStateOf("") }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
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
        // Header + Clear pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.history_title),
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
                            text = if (tabIndex == 0) {
                                stringResource(R.string.action_delete)
                            } else {
                                stringResource(R.string.action_clear)
                            },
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
                listOf(
                    stringResource(R.string.history_tab_transactions, events.size),
                    stringResource(R.string.history_tab_logs, rawLogs.size)
                ).forEachIndexed { idx, label ->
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
            // Today Total Summary Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer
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
                            text = stringResource(R.string.history_today_total),
                            style = MaterialTheme.typography.labelSmall,
                            color = extraColors.positiveAmount,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = PaymentNotificationParser.formatRupiah(todayTotalAmount),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.history_today_incoming, todayCount),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            SoftSearchBar(
                value = txQuery,
                onValueChange = { txQuery = it },
                placeholder = stringResource(R.string.history_search_tx)
            )

            if (filteredEvents.isEmpty()) {
                EmptyStateView(
                    icon = if (txQuery.isNotBlank()) Icons.Outlined.SearchOff else Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = if (txQuery.isNotBlank()) {
                        stringResource(R.string.history_empty_search_title)
                    } else {
                        stringResource(R.string.history_empty_title)
                    },
                    subtitle = if (txQuery.isNotBlank()) {
                        stringResource(R.string.history_empty_search_subtitle, txQuery)
                    } else {
                        stringResource(R.string.history_empty_subtitle)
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
                            text = stringResource(R.string.history_section_today),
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
                    placeholder = stringResource(R.string.history_search_logs)
                )

                if (filteredLogs.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.NotificationsNone,
                        title = stringResource(R.string.history_logs_empty_title),
                        subtitle = stringResource(R.string.history_logs_empty_subtitle),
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
                                                color = extraColors.successColor.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = merchant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extraColors.successColor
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
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.history_pkg_added, entry.pkg),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.history_monitor_this_app))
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
    val extraColors = LocalPaySoundExtraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else Color.Transparent
            )
            .clickable { onReplaySound() }
            .padding(vertical = 8.dp, horizontal = if (isPlaying) 8.dp else 0.dp),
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
                val statusWord = when {
                    isPlaying -> stringResource(R.string.home_playing)
                    event.deliveryStatus == DeliveryStatus.FAILED -> stringResource(R.string.history_status_failed)
                    event.deliveryStatus == DeliveryStatus.PENDING -> stringResource(R.string.history_status_sending)
                    event.deliveryStatus == DeliveryStatus.RECEIVED_REMOTE -> stringResource(R.string.history_status_from_listener)
                    else -> stringResource(R.string.home_status_spoken)
                }
                val sub = "$timeLabel • $statusWord"
                val subColor = when {
                    isPlaying -> MaterialTheme.colorScheme.primary
                    event.deliveryStatus == DeliveryStatus.FAILED -> extraColors.errorColor
                    event.deliveryStatus == DeliveryStatus.PENDING -> extraColors.warningColor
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
            color = extraColors.positiveAmount
        )

        Surface(
            onClick = onReplaySound,
            shape = RoundedCornerShape(10.dp),
            color = if (isPlaying) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.history_replay_cd),
                    tint = if (isPlaying) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
