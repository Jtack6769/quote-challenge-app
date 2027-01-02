package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ScheduleMode
import com.example.data.scanner.FormatUtils
import com.example.ui.components.PrivacyFooterBadge
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.TidyUiState

@Composable
fun ScheduleScreen(
    uiState: TidyUiState,
    onSelectMode: (ScheduleMode) -> Unit,
    onSelectNightlyHour: (Int) -> Unit,
    onSelectTrashMaxAgeDays: (Int) -> Unit,
    onToggleRemindStaleTrash: (Boolean) -> Unit,
    onToggleSafeBin: (Boolean) -> Unit,
    onToggleSubfolders: (Boolean) -> Unit,
    onToggleCopyNames: (Boolean) -> Unit,
    onToggleNotifyAfterSweep: (Boolean) -> Unit,
    onResetIgnoredGroups: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = uiState.preferences
    val showNightlyHours = prefs.scheduleMode == ScheduleMode.NIGHTLY ||
        prefs.scheduleMode == ScheduleMode.NIGHTLY_AND_CHARGING

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Run Schedule",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Run only when you tell it to, quietly at night, or while plugged in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Schedule Mode Cards
        items(ScheduleMode.entries) { mode ->
            val selected = prefs.scheduleMode == mode
            val icon: ImageVector = when (mode) {
                ScheduleMode.MANUAL -> Icons.Outlined.TouchApp
                ScheduleMode.NIGHTLY -> Icons.Outlined.Nightlight
                ScheduleMode.CHARGING -> Icons.Outlined.BatteryChargingFull
                ScheduleMode.NIGHTLY_AND_CHARGING -> Icons.Outlined.Bedtime
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMode(mode) }
                    .testTag("schedule_mode_${mode.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Nightly hour picker
        if (showNightlyHours) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Preferred nightly hour",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(22, 23, 0, 1, 2, 3, 4, 5)) { hour ->
                                FilterChip(
                                    selected = prefs.nightlyHour == hour,
                                    onClick = { onSelectNightlyHour(hour) },
                                    label = { Text(FormatUtils.formatHour(hour)) },
                                    modifier = Modifier.testTag("nightly_hour_$hour"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Trash Bin Retention
        item {
            SectionHeader(title = "Trash bin rule")
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Flag trash sitting longer than",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(7, 14, 30, 60)) { days ->
                            FilterChip(
                                selected = prefs.trashMaxAgeDays == days,
                                onClick = { onSelectTrashMaxAgeDays(days) },
                                label = { Text("$days days") },
                                modifier = Modifier.testTag("trash_days_$days"),
                            )
                        }
                    }
                    PreferenceSwitchRow(
                        title = "Remind when trash sits past limit",
                        subtitle = "Highlights overdue bin items on your dashboard",
                        checked = prefs.remindOnStaleTrash,
                        onCheckedChange = onToggleRemindStaleTrash,
                        testTag = "switch_remind_trash",
                    )
                }
            }
        }

        // Safety & Sweep Behavior
        item {
            SectionHeader(title = "Safety & behavior")
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PreferenceSwitchRow(
                        title = "Safe Tidy Bin by default",
                        subtitle = "Move duplicate extras to a reversible bin before deleting",
                        checked = prefs.safeBinByDefault,
                        onCheckedChange = onToggleSafeBin,
                        testTag = "switch_safe_bin",
                    )
                    PreferenceSwitchRow(
                        title = "Search subfolders",
                        subtitle = "Look inside nested albums inside watched folders",
                        checked = prefs.includeSubfolders,
                        onCheckedChange = onToggleSubfolders,
                        testTag = "switch_subfolders",
                    )
                    PreferenceSwitchRow(
                        title = "Catch copy names like (1)",
                        subtitle = "Flag IMG_1234 (1).jpg & _copy alongside exact matches",
                        checked = prefs.detectCopyNames,
                        onCheckedChange = onToggleCopyNames,
                        testTag = "switch_copy_names",
                    )
                    PreferenceSwitchRow(
                        title = "Notify after scheduled sweeps",
                        subtitle = "Quiet summary when nightly or charging runs finish",
                        checked = prefs.notifyAfterSweep,
                        onCheckedChange = onToggleNotifyAfterSweep,
                        testTag = "switch_notify_sweep",
                    )
                }
            }
        }

        // Live status + reset ignored
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.lastScheduledRunMillis > 0L) {
                                "Last automatic run: ${FormatUtils.formatTimestamp(prefs.lastScheduledRunMillis)}"
                            } else {
                                "No automatic run yet"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Background checks only look for extras & stale trash — they never delete originals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TextButton(
                    onClick = onResetIgnoredGroups,
                    modifier = Modifier.testTag("reset_ignored_groups_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Reset ignored duplicate groups",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                PrivacyFooterBadge()
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
