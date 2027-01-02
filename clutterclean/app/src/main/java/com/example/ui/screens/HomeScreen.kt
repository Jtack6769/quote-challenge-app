package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.SweepHistoryEntity
import com.example.data.db.WatchedFolderEntity
import com.example.data.model.ScheduleMode
import com.example.data.scanner.FormatUtils
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PrivacyFooterBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.TidyUiState

@Composable
fun HomeScreen(
    uiState: TidyUiState,
    onTidyNow: () -> Unit,
    onAddFolder: () -> Unit,
    onRemoveFolder: (WatchedFolderEntity) -> Unit,
    onQuickPhotoCheck: () -> Unit,
    onNavigateToPhotosDuplicates: () -> Unit,
    onNavigateToPhotosUnique: () -> Unit,
    onNavigateToOrganize: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = uiState.scanSummary
    val prefs = uiState.preferences

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero Header Card
        item {
            HeroBannerCard(
                scheduleMode = prefs.scheduleMode,
                nightlyHour = prefs.nightlyHour,
                isScanning = uiState.scanProgress.isScanning,
                lastScanMillis = summary.scannedAtMillis,
                hasFolders = uiState.watchedFolders.isNotEmpty(),
                onTidyNow = onTidyNow,
                onScheduleClick = onNavigateToSchedule,
            )
        }

        // Animated Live Progress Banner
        item {
            AnimatedVisibility(
                visible = uiState.scanProgress.isScanning,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = uiState.scanProgress.phaseLabel.ifBlank { "Sweeping…" },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${uiState.scanProgress.filesChecked} files",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                        )
                    }
                }
            }
        }

        // Quick 2x2 Summary Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricStatCard(
                        label = "Unique pictures",
                        value = summary.uniquePhotos.size.toString(),
                        subtitle = if (summary.isQuickPickerScan) "Selected" else "Gathered",
                        icon = Icons.Outlined.PhotoLibrary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onNavigateToPhotosUnique,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_unique_photos",
                    )
                    MetricStatCard(
                        label = "Duplicate copies",
                        value = summary.duplicateExtraCount.toString(),
                        subtitle = FormatUtils.formatBytes(summary.duplicateExtraBytes),
                        icon = Icons.Outlined.FilterNone,
                        containerColor = if (summary.duplicateExtraCount > 0) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        contentColor = if (summary.duplicateExtraCount > 0) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = onNavigateToPhotosDuplicates,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_duplicate_copies",
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricStatCard(
                        label = "Loose docs",
                        value = summary.looseDocs.size.toString(),
                        subtitle = FormatUtils.formatBytes(summary.looseDocsBytes),
                        icon = Icons.Outlined.Description,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onNavigateToOrganize,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_loose_docs",
                    )
                    MetricStatCard(
                        label = "Trash waiting",
                        value = uiState.totalTrashCount.toString(),
                        subtitle = if (uiState.overdueBinItems.isNotEmpty()) {
                            "${uiState.overdueBinItems.size} overdue"
                        } else {
                            FormatUtils.formatBytes(uiState.totalTrashBytes)
                        },
                        icon = Icons.Outlined.DeleteSweep,
                        containerColor = if (uiState.overdueBinItems.isNotEmpty() || uiState.scanSummary.foundTrashFiles.isNotEmpty()) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        contentColor = if (uiState.overdueBinItems.isNotEmpty() || uiState.scanSummary.foundTrashFiles.isNotEmpty()) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        onClick = onNavigateToOrganize,
                        modifier = Modifier.weight(1f),
                        testTag = "stat_trash_waiting",
                    )
                }
            }
        }

        // Watched Folders Section
        item {
            SectionHeader(
                title = "Watched folders",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalButton(
                            onClick = onAddFolder,
                            modifier = Modifier.testTag("add_folder_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = stringResource(R.string.cd_add_folder),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_folder))
                        }
                    }
                },
            )
        }

        if (uiState.watchedFolders.isEmpty()) {
            item {
                OnboardingFoldersCard(
                    onAddFolder = onAddFolder,
                    onQuickPhotoCheck = onQuickPhotoCheck,
                )
            }
        } else {
            items(uiState.watchedFolders, key = { it.treeUriString }) { folder ->
                WatchedFolderRow(
                    folder = folder,
                    onRemove = { onRemoveFolder(folder) },
                )
            }
            item {
                OutlinedButton(
                    onClick = onQuickPhotoCheck,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_photo_check_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_quick_photo_check),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Quick Photo Check (Pick photos)")
                }
            }
        }

        // Recent Sweeps Log
        if (uiState.sweepHistory.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent sweeps",
                    trailing = {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_history_button"),
                        ) {
                            Text("Clear")
                        }
                    },
                )
            }
            items(uiState.sweepHistory.take(5), key = { it.id }) { entry ->
                SweepHistoryRow(entry)
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                PrivacyFooterBadge()
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    scheduleMode: ScheduleMode,
    nightlyHour: Int,
    isScanning: Boolean,
    lastScanMillis: Long,
    hasFolders: Boolean,
    onTidyNow: () -> Unit,
    onScheduleClick: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sweep_hero)
    } else {
        null
    }

    val schedulePillText = when (scheduleMode) {
        ScheduleMode.MANUAL -> "Manual only"
        ScheduleMode.NIGHTLY -> "Nightly · ${FormatUtils.formatHour(nightlyHour)}"
        ScheduleMode.CHARGING -> "When plugged in"
        ScheduleMode.NIGHTLY_AND_CHARGING -> "Nightly · Plugged in"
    }
    val scheduleIcon = when (scheduleMode) {
        ScheduleMode.MANUAL -> Icons.Outlined.TouchApp
        ScheduleMode.NIGHTLY -> Icons.Outlined.Nightlight
        ScheduleMode.CHARGING -> Icons.Outlined.BatteryChargingFull
        ScheduleMode.NIGHTLY_AND_CHARGING -> Icons.Outlined.BatteryChargingFull
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle background editorial banner image
            AsyncImage(
                model = R.drawable.img_sweep_hero,
                contentDescription = stringResource(R.string.cd_hero_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .align(Alignment.TopCenter),
            )
            // Readability gradient overlay matching current surface
            val surfaceTint = MaterialTheme.colorScheme.surface
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to surfaceTint.copy(alpha = 0.94f),
                                0.56f to surfaceTint.copy(alpha = 0.86f),
                                1.0f to surfaceTint.copy(alpha = 0.25f),
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to surfaceTint.copy(alpha = 0.1f),
                                0.68f to surfaceTint.copy(alpha = 0.82f),
                                1.0f to surfaceTint,
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        onClick = onScheduleClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("hero_schedule_chip"),
                    ) {
                        StatusPill(
                            text = schedulePillText,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = scheduleIcon,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    modifier = Modifier.fillMaxWidth(0.76f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onTidyNow,
                        enabled = !isScanning,
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("tidy_now_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isScanning) {
                                stringResource(R.string.action_scanning)
                            } else if (hasFolders) {
                                stringResource(R.string.action_tidy_now)
                            } else {
                                "Pick Folder"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    if (lastScanMillis > 0L) {
                        Text(
                            text = "Checked ${FormatUtils.formatRelativeAge(lastScanMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingFoldersCard(
    onAddFolder: () -> Unit,
    onQuickPhotoCheck: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = stringResource(R.string.cd_folder_icon),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.empty_folders_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Private folder picker — zero broad permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.empty_folders_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAddFolder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_add_folder_button"),
                ) {
                    Text(stringResource(R.string.action_add_folder))
                }
                OutlinedButton(
                    onClick = onQuickPhotoCheck,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_quick_check_button"),
                ) {
                    Text(stringResource(R.string.action_quick_photo_check))
                }
            }
        }
    }
}

@Composable
private fun WatchedFolderRow(
    folder: WatchedFolderEntity,
    onRemove: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = stringResource(R.string.cd_folder_icon),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = if (folder.lastScannedAtMillis > 0L) {
                    "${folder.lastFileCount} files · ${FormatUtils.formatRelativeAge(folder.lastScannedAtMillis)}"
                } else {
                    "Ready to sweep"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("remove_folder_${folder.displayName.lowercase().replace(" ", "_")}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_remove_folder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun SweepHistoryRow(entry: SweepHistoryEntity) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.triggerType,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val detail = buildString {
                    append("${entry.filesScanned} scanned")
                    if (entry.extrasCleaned > 0) append(" · ${entry.extrasCleaned} cleared")
                    else if (entry.duplicatesFound > 0) append(" · ${entry.duplicatesFound} copies")
                    if (entry.docsSorted > 0) append(" · ${entry.docsSorted} docs sorted")
                    else if (entry.docsFound > 0) append(" · ${entry.docsFound} docs")
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (entry.bytesReclaimed > 0L) {
                    Text(
                        text = FormatUtils.formatBytes(entry.bytesReclaimed),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = FormatUtils.formatTimestamp(entry.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
