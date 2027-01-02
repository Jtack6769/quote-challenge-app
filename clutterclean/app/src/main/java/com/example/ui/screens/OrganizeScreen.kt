package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.TidyBinItemEntity
import com.example.data.model.DocCategory
import com.example.data.model.ScannedFile
import com.example.data.scanner.FormatUtils
import com.example.ui.components.AllCleanEmptyState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.TidyUiState

@Composable
fun OrganizeScreen(
    uiState: TidyUiState,
    onStraightenDocs: () -> Unit,
    onRestoreBinItem: (TidyBinItemEntity) -> Unit,
    onDeleteBinItem: (TidyBinItemEntity) -> Unit,
    onEmptyBin: (onlyOverdue: Boolean) -> Unit,
    onDeleteFoundTrash: (ScannedFile) -> Unit,
    onClearAllFoundTrash: () -> Unit,
    onOpenSystemStorage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = uiState.scanSummary
    val prefs = uiState.preferences
    val docsByCategory by remember(summary.looseDocs) {
        derivedStateOf {
            summary.looseDocs
                .groupBy { it.docCategory ?: DocCategory.OTHER }
                .entries
                .sortedByDescending { it.value.size }
        }
    }

    var confirmEmptyAll by remember { mutableStateOf(false) }
    var confirmClearFoundTrash by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Docs & Trash Bin",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Straighten loose documents into folders and keep trash from sitting full.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // LOOSE DOCUMENTS SECTION
        item {
            SectionHeader(
                title = "Loose documents (${summary.looseDocs.size})",
                trailing = {
                    if (summary.looseDocs.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = onStraightenDocs,
                            enabled = !uiState.isActionRunning,
                            modifier = Modifier.testTag("straighten_docs_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_straighten_docs))
                        }
                    }
                },
            )
        }

        if (docsByCategory.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AllCleanEmptyState(
                        title = stringResource(R.string.empty_docs_title),
                        description = stringResource(R.string.empty_docs_desc),
                        showIllustration = false,
                    )
                }
            }
        } else {
            items(docsByCategory, key = { it.key.name }) { (category, files) ->
                DocCategoryCard(
                    category = category,
                    count = files.size,
                    totalBytes = files.sumOf { it.sizeBytes },
                    sampleNames = files.take(2).map { it.name },
                )
            }
        }

        // TRASH BIN WATCH SECTION
        item {
            SectionHeader(
                title = "Trash bin watch",
                trailing = {
                    StatusPill(
                        text = "Limit: ${prefs.trashMaxAgeDays}d",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }

        // Overdue banner if trash has been sitting too long
        if (uiState.overdueBinItems.isNotEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${uiState.overdueBinItems.size} items sitting past ${prefs.trashMaxAgeDays} days",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Free ${FormatUtils.formatBytes(uiState.overdueBinItems.sumOf { it.sizeBytes })} by clearing overdue bin items.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Button(
                            onClick = { onEmptyBin(true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            modifier = Modifier.testTag("clear_overdue_bin_button"),
                        ) {
                            Text(stringResource(R.string.action_empty_overdue))
                        }
                    }
                }
            }
        }

        // Reversible Tidy Bin items
        if (uiState.tidyBinItems.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Tidy Bin (${uiState.tidyBinItems.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { confirmEmptyAll = true },
                        modifier = Modifier.testTag("empty_all_bin_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_empty_bin),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            items(uiState.tidyBinItems, key = { it.id }) { binItem ->
                val ageDays = FormatUtils.ageInDays(binItem.trashedAtMillis)
                val isOverdue = ageDays >= prefs.trashMaxAgeDays
                TidyBinRow(
                    item = binItem,
                    isOverdue = isOverdue,
                    onRestore = { onRestoreBinItem(binItem) },
                    onDelete = { onDeleteBinItem(binItem) },
                )
            }
        }

        // Leftover / Hidden .trash & .tmp files found in watched folders
        if (summary.foundTrashFiles.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Leftover & temp files (${summary.foundTrashFiles.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { confirmClearFoundTrash = true },
                        modifier = Modifier.testTag("clear_found_trash_button"),
                    ) {
                        Text(
                            text = "Clear All",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            items(summary.foundTrashFiles, key = { it.uriString }) { file ->
                FoundTrashRow(
                    file = file,
                    onDelete = { onDeleteFoundTrash(file) },
                )
            }
        }

        if (uiState.tidyBinItems.isEmpty() && summary.foundTrashFiles.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AllCleanEmptyState(
                        title = stringResource(R.string.empty_bin_title),
                        description = stringResource(R.string.empty_bin_desc),
                        showIllustration = false,
                    )
                }
            }
        }

        // Direct link to Android System Storage / Gallery Trash
        item {
            OutlinedButton(
                onClick = onOpenSystemStorage,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_system_storage_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_open_system_storage))
            }
        }
    }

    if (confirmEmptyAll) {
        ConfirmActionDialog(
            title = "Empty Tidy Bin?",
            body = "This permanently deletes ${uiState.tidyBinItems.size} items (${FormatUtils.formatBytes(uiState.tidyBinItems.sumOf { it.sizeBytes })}) from TidySweep's bin. This cannot be undone.",
            confirmLabel = stringResource(R.string.action_empty_bin),
            isDestructive = true,
            onConfirm = {
                confirmEmptyAll = false
                onEmptyBin(false)
            },
            onDismiss = { confirmEmptyAll = false },
        )
    }

    if (confirmClearFoundTrash) {
        ConfirmActionDialog(
            title = "Clear leftover trash files?",
            body = "This removes ${summary.foundTrashFiles.size} temporary/trashed files (${FormatUtils.formatBytes(summary.foundTrashBytes)}) discovered in your watched folders.",
            confirmLabel = "Clear All",
            isDestructive = true,
            onConfirm = {
                confirmClearFoundTrash = false
                onClearAllFoundTrash()
            },
            onDismiss = { confirmClearFoundTrash = false },
        )
    }
}

@Composable
private fun DocCategoryCard(
    category: DocCategory,
    count: Int,
    totalBytes: Long,
    sampleNames: List<String>,
) {
    val icon: ImageVector = when (category) {
        DocCategory.PDF -> Icons.Outlined.PictureAsPdf
        DocCategory.DOCUMENT -> Icons.Outlined.Description
        DocCategory.SPREADSHEET -> Icons.Outlined.TableChart
        DocCategory.PRESENTATION -> Icons.Outlined.Slideshow
        DocCategory.ARCHIVE -> Icons.Outlined.Archive
        DocCategory.TEXT -> Icons.Outlined.Article
        DocCategory.OTHER -> Icons.Outlined.InsertDriveFile
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_doc_category),
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = sampleNames.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$count ${if (count == 1) "file" else "files"}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = FormatUtils.formatBytes(totalBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TidyBinRow(
    item: TidyBinItemEntity,
    isOverdue: Boolean,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isOverdue) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOverdue) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = stringResource(R.string.cd_trash_item),
                    tint = if (isOverdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${FormatUtils.formatBytes(item.sizeBytes)} · ${FormatUtils.formatRelativeAge(item.trashedAtMillis)}${if (isOverdue) " · Overdue" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onRestore,
                modifier = Modifier.testTag("restore_bin_item_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestoreFromTrash,
                    contentDescription = stringResource(R.string.action_restore),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_bin_item_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun FoundTrashRow(
    file: ScannedFile,
    onDelete: () -> Unit,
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.CleaningServices,
                contentDescription = stringResource(R.string.cd_trash_item),
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${file.folderLabel} · ${FormatUtils.formatBytes(file.sizeBytes)} · ${FormatUtils.formatRelativeAge(file.lastModifiedMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_found_trash_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
