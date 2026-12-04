package com.gustirafi.dentiq.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.dentiq.R
import com.gustirafi.dentiq.audio.PlaybackState
import com.gustirafi.dentiq.data.DeliveryStatus
import com.gustirafi.dentiq.data.PaymentEvent
import com.gustirafi.dentiq.parser.InstalledAppsHelper
import com.gustirafi.dentiq.parser.PaymentNotificationParser
import com.gustirafi.dentiq.ui.components.MerchantLogo
import com.gustirafi.dentiq.ui.theme.CleanDialog
import com.gustirafi.dentiq.ui.theme.EmptyStateView
import com.gustirafi.dentiq.ui.theme.LocalPaySoundExtraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    events: List<PaymentEvent>,
    todayCount: Int,
    todayTotalAmount: Long,
    playbackState: PlaybackState,
    onReplaySound: (PaymentEvent) -> Unit,
    onClearHistory: () -> Unit
) {
    val extraColors = LocalPaySoundExtraColors.current
    var txQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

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
            if (events.isNotEmpty()) {
                Surface(
                    onClick = { showClearConfirm = true },
                    shape = RoundedCornerShape(999.dp),
                    color = extraColors.errorColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = null,
                            tint = extraColors.errorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_delete),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = extraColors.errorColor
                        )
                    }
                }
            }
        }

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
    }

    if (showClearConfirm) {
        CleanDialog(
            onDismissRequest = { showClearConfirm = false },
            title = stringResource(R.string.history_clear_confirm_title),
            icon = Icons.Default.DeleteSweep,
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extraColors.errorColor,
                        contentColor = Color.White
                    ),
                    onClick = {
                        showClearConfirm = false
                        onClearHistory()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            Text(
                text = stringResource(R.string.history_clear_confirm_desc, events.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    val context = LocalContext.current
    val eventIcon = remember(event.packageName) {
        InstalledAppsHelper.loadIconForPackages(context, listOf(event.packageName))
    }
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
            iconBitmap = eventIcon,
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
                val senderPart = event.senderName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                val sub = "$timeLabel$senderPart • $statusWord"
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
