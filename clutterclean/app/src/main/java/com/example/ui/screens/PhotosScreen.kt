package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DuplicateGroup
import com.example.data.model.ScannedFile
import com.example.data.scanner.FormatUtils
import com.example.ui.components.AllCleanEmptyState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.TidyUiState

@Composable
fun PhotosScreen(
    uiState: TidyUiState,
    initialTab: Int = 0,
    onToggleExtra: (String) -> Unit,
    onSelectAllExtras: () -> Unit,
    onClearExtraSelection: () -> Unit,
    onChangeKeepItem: (String, String) -> Unit,
    onIgnoreGroup: (String) -> Unit,
    onCleanSelected: (useSafeBin: Boolean) -> Unit,
    onGatherUnique: () -> Unit,
    onAddFolder: () -> Unit,
    onQuickPhotoCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }

    val summary = uiState.scanSummary
    val useSafeBin = uiState.preferences.safeBinByDefault
    val selectedExtrasCount = uiState.selectedExtraUris.size
    val selectedExtrasBytes by remember(summary, uiState.selectedExtraUris) {
        derivedStateOf {
            summary.duplicateGroups
                .flatMap { it.extras }
                .filter { it.uriString in uiState.selectedExtraUris }
                .sumOf { it.sizeBytes }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header + Segmented control
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Pictures",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("photos_tab_duplicates"),
                ) {
                    Text(
                        text = "Duplicates (${summary.duplicateExtraCount})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("photos_tab_unique"),
                ) {
                    Text(
                        text = "All Unique (${summary.uniquePhotos.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (selectedTab == 0) {
            DuplicatesTabContent(
                groups = summary.duplicateGroups,
                selectedExtraUris = uiState.selectedExtraUris,
                hasFolders = uiState.watchedFolders.isNotEmpty(),
                hasScanned = summary.scannedAtMillis > 0L,
                isBusy = uiState.isActionRunning,
                useSafeBin = useSafeBin,
                selectedExtrasCount = selectedExtrasCount,
                selectedExtrasBytes = selectedExtrasBytes,
                onToggleExtra = onToggleExtra,
                onSelectAllExtras = onSelectAllExtras,
                onClearExtraSelection = onClearExtraSelection,
                onChangeKeepItem = onChangeKeepItem,
                onIgnoreGroup = onIgnoreGroup,
                onActionClick = {
                    if (useSafeBin) {
                        onCleanSelected(true)
                    } else {
                        showConfirmDeleteDialog = true
                    }
                },
                onAddFolder = onAddFolder,
                onQuickPhotoCheck = onQuickPhotoCheck,
                modifier = Modifier.weight(1f),
            )
        } else {
            UniquePhotosTabContent(
                photos = summary.uniquePhotos,
                isBusy = uiState.isActionRunning,
                onGatherUnique = onGatherUnique,
                onAddFolder = onAddFolder,
                onQuickPhotoCheck = onQuickPhotoCheck,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showConfirmDeleteDialog) {
        ConfirmActionDialog(
            title = "Delete $selectedExtrasCount duplicate copies?",
            body = "This will permanently remove ${FormatUtils.formatBytes(selectedExtrasBytes)} of extra copies from your folders. Your marked originals will be kept safe.",
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                showConfirmDeleteDialog = false
                onCleanSelected(false)
            },
            onDismiss = { showConfirmDeleteDialog = false },
        )
    }
}

@Composable
private fun DuplicatesTabContent(
    groups: List<DuplicateGroup>,
    selectedExtraUris: Set<String>,
    hasFolders: Boolean,
    hasScanned: Boolean,
    isBusy: Boolean,
    useSafeBin: Boolean,
    selectedExtrasCount: Int,
    selectedExtrasBytes: Long,
    onToggleExtra: (String) -> Unit,
    onSelectAllExtras: () -> Unit,
    onClearExtraSelection: () -> Unit,
    onChangeKeepItem: (String, String) -> Unit,
    onIgnoreGroup: (String) -> Unit,
    onActionClick: () -> Unit,
    onAddFolder: () -> Unit,
    onQuickPhotoCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (groups.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (!hasFolders && !hasScanned) {
                AllCleanEmptyState(
                    title = stringResource(R.string.empty_photos_title),
                    description = stringResource(R.string.empty_photos_desc),
                    actionLabel = stringResource(R.string.action_add_folder),
                    onAction = onAddFolder,
                    actionTestTag = "photos_empty_add_folder",
                )
            } else {
                AllCleanEmptyState(
                    title = stringResource(R.string.empty_duplicates_title),
                    description = stringResource(R.string.empty_duplicates_desc),
                    actionLabel = stringResource(R.string.action_quick_photo_check),
                    onAction = onQuickPhotoCheck,
                    actionTestTag = "photos_empty_quick_check",
                )
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Select all / Clear row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${groups.size} duplicate ${if (groups.size == 1) "group" else "groups"}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onSelectAllExtras,
                    modifier = Modifier.testTag("select_all_extras_button"),
                ) {
                    Text("Select extras")
                }
                if (selectedExtrasCount > 0) {
                    TextButton(
                        onClick = onClearExtraSelection,
                        modifier = Modifier.testTag("clear_extras_button"),
                    ) {
                        Text("Clear")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(groups, key = { it.groupKey }) { group ->
                DuplicateGroupCard(
                    group = group,
                    selectedExtraUris = selectedExtraUris,
                    onToggleExtra = onToggleExtra,
                    onSetKeep = { uri -> onChangeKeepItem(group.groupKey, uri) },
                    onIgnore = { onIgnoreGroup(group.groupKey) },
                )
            }
        }

        // Sticky Bottom Action Bar
        if (selectedExtrasCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$selectedExtrasCount extras selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${FormatUtils.formatBytes(selectedExtrasBytes)} · ${if (useSafeBin) "Reversible bin" else "Permanent delete"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onActionClick,
                        enabled = !isBusy,
                        colors = if (useSafeBin) {
                            ButtonDefaults.buttonColors()
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            )
                        },
                        modifier = Modifier.testTag("clean_duplicates_button"),
                    ) {
                        Icon(
                            imageVector = if (useSafeBin) Icons.Outlined.DriveFileMove else Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (useSafeBin) "Move to Bin" else "Delete Extras")
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    selectedExtraUris: Set<String>,
    onToggleExtra: (String) -> Unit,
    onSetKeep: (String) -> Unit,
    onIgnore: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    StatusPill(
                        text = group.matchType.badgeLabel,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        icon = Icons.Outlined.FilterNone,
                    )
                    Text(
                        text = "Save ${FormatUtils.formatBytes(group.reclaimableBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(
                    onClick = onIgnore,
                    modifier = Modifier.testTag("ignore_group_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_ignore))
                }
            }

            group.items.forEach { file ->
                val isKeep = file.uriString == group.keepUriString
                val isSelected = file.uriString in selectedExtraUris
                DuplicateFileRow(
                    file = file,
                    isKeep = isKeep,
                    isSelected = isSelected,
                    onClick = {
                        if (isKeep) {
                            // Tapping the original keeps it safe
                        } else {
                            onToggleExtra(file.uriString)
                        }
                    },
                    onMakeOriginal = { onSetKeep(file.uriString) },
                )
            }
        }
    }
}

@Composable
private fun DuplicateFileRow(
    file: ScannedFile,
    isKeep: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onMakeOriginal: () -> Unit,
) {
    val bgColor = when {
        isKeep -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        isSelected -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(if (isKeep) "dup_keep_row" else "dup_extra_row"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = Uri.parse(file.uriString),
                contentDescription = stringResource(R.string.cd_photo_thumbnail),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(file.folderLabel)
                        append(" · ")
                        append(FormatUtils.formatBytes(file.sizeBytes))
                        if (file.resolutionLabel.isNotBlank()) {
                            append(" · ")
                            append(file.resolutionLabel)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isKeep) {
                    Text(
                        text = "Original · Keeping",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = if (isSelected) "Extra copy · Selected" else "Extra copy · Tap to select",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (isKeep) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.cd_duplicate_keep),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = stringResource(R.string.cd_duplicate_extra),
                        tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(24.dp),
                    )
                    TextButton(
                        onClick = onMakeOriginal,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("keep_this_copy_button"),
                    ) {
                        Text(
                            text = "Keep",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UniquePhotosTabContent(
    photos: List<ScannedFile>,
    isBusy: Boolean,
    onGatherUnique: () -> Unit,
    onAddFolder: () -> Unit,
    onQuickPhotoCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (photos.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AllCleanEmptyState(
                title = stringResource(R.string.empty_photos_title),
                description = stringResource(R.string.empty_photos_desc),
                actionLabel = stringResource(R.string.action_add_folder),
                onAction = onAddFolder,
                actionTestTag = "unique_empty_add_folder",
            )
        }
        return
    }

    val folderNames by remember(photos) {
        derivedStateOf { listOf("All") + photos.map { it.folderLabel }.distinct().sorted() }
    }
    var selectedFolder by remember { mutableStateOf("All") }
    val filteredPhotos by remember(photos, selectedFolder) {
        derivedStateOf {
            if (selectedFolder == "All") photos else photos.filter { it.folderLabel == selectedFolder }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Folder filter pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(folderNames) { folder ->
                FilterChip(
                    selected = selectedFolder == folder,
                    onClick = { selectedFolder = folder },
                    label = {
                        Text(
                            text = if (folder == "All") "All (${photos.size})" else folder,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.testTag("folder_chip_${folder.lowercase().replace(" ", "_")}"),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Unified photo grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filteredPhotos, key = { it.uriString }) { photo ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    AsyncImage(
                        model = Uri.parse(photo.uriString),
                        contentDescription = stringResource(R.string.cd_photo_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = photo.folderLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        // Gather Unique action bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${photos.size} unique pictures",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Copy together without duplicate extras",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onGatherUnique,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("gather_unique_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CollectionsBookmark,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_gather_unique))
                }
            }
        }
    }
}
