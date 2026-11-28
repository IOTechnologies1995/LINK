package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.CallHistoryItem
import com.example.data.model.HistoryFilter
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    items: List<CallHistoryItem>,
    selectedFilter: HistoryFilter,
    hasCallLogPermission: Boolean,
    onRequestCallLogPermission: () -> Unit,
    onFilterSelected: (HistoryFilter) -> Unit,
    onRedial: (CallHistoryItem) -> Unit,
    onDeleteItem: (CallHistoryItem) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearConfirm by remember { mutableStateOf(false) }
    val linkColors = LocalLinkColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp),
        ) {
            // Filter Chips + Clear Logs Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HistoryFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        val label = when (filter) {
                            HistoryFilter.ALL -> stringResource(R.string.filter_all)
                            HistoryFilter.OUTGOING -> stringResource(R.string.filter_outgoing)
                            HistoryFilter.INCOMING -> stringResource(R.string.filter_incoming)
                            HistoryFilter.MISSED -> stringResource(R.string.filter_missed)
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CarbonPanel,
                                labelColor = SilverGrey,
                                selectedContainerColor = linkColors.accent,
                                selectedLabelColor = linkColors.onAccent,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GraphiteBorder,
                                selectedBorderColor = linkColors.accent,
                            ),
                        )
                    }
                }

                if (items.isNotEmpty()) {
                    TextButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.testTag("clear_history_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.history_clear_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAlert,
                        )
                    }
                }
            }

            if (!hasCallLogPermission) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, linkColors.accentBorderGlow),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.history_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.history_permission_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverGrey,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onRequestCallLogPermission,
                            shape = RectangleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = linkColors.accent,
                                contentColor = linkColors.onAccent,
                            ),
                            modifier = Modifier.testTag("grant_call_log_button"),
                        ) {
                            Text(
                                text = "ALLOW",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CarbonPanel,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.size(72.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = linkColors.accent,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.history_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverGrey,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                ) {
                    items(items, key = { "${it.isSystemLog}_${it.id}" }) { item ->
                        HistoryRowCard(
                            item = item,
                            onRedial = { onRedial(item) },
                            onDelete = { onDeleteItem(item) },
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = ObsidianSurface,
            titleContentColor = PureWhite,
            textContentColor = SilverGrey,
            title = {
                Text(
                    text = "CLEAR TRANSMISSION LOGS?",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "This removes call history entries on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                ) {
                    Text("CLEAR", color = CrimsonAlert, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("CANCEL", color = linkColors.accent, style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }
}

@Composable
private fun HistoryRowCard(
    item: CallHistoryItem,
    onRedial: () -> Unit,
    onDelete: () -> Unit,
) {
    val linkColors = LocalLinkColors.current
    val isOutgoing = item.direction == CallDirection.OUTGOING
    val isMissed = item.direction == CallDirection.MISSED
    val formattedTime = remember(item.timestampMillis) {
        SimpleDateFormat("MMM dd • HH:mm", Locale.getDefault()).format(Date(item.timestampMillis))
    }

    val dirIcon = when (item.direction) {
        CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
        CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
        CallDirection.MISSED -> Icons.AutoMirrored.Rounded.CallMissed
    }
    val dirTint = when (item.direction) {
        CallDirection.OUTGOING -> linkColors.accent
        CallDirection.INCOMING -> PureWhite
        CallDirection.MISSED -> CrimsonAlert
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, if (isMissed) CrimsonAlert.copy(alpha = 0.45f) else GraphiteBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRedial)
            .testTag("history_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = ElevatedCarbon,
                border = BorderStroke(1.dp, dirTint.copy(alpha = 0.55f)),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = dirIcon,
                        contentDescription = item.statusLabel,
                        tint = dirTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.contactName ?: item.phoneNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isMissed) CrimsonAlert else PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (item.contactName != null) item.phoneNumber else item.statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = SilverGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "• $formattedTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateGrey,
                        maxLines = 1,
                    )
                }
                if (item.durationSeconds > 0 || item.contactName != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val durationText = if (item.durationSeconds > 0) {
                        " • ${item.durationSeconds}s"
                    } else ""
                    Text(
                        text = "${item.statusLabel}$durationText",
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isMissed -> CrimsonAlert.copy(alpha = 0.9f)
                            isOutgoing -> linkColors.accent.copy(alpha = 0.85f)
                            else -> SilverGrey
                        },
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("delete_history_${item.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete log entry",
                    tint = SlateGrey,
                    modifier = Modifier.size(20.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = linkColors.accentContainer,
                border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.7f)),
            ) {
                IconButton(
                    onClick = onRedial,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .testTag("redial_history_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call ${item.contactName ?: item.phoneNumber}",
                        tint = linkColors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
