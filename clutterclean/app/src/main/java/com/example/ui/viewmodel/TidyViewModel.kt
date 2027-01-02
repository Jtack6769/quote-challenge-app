package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.TidySweepApp
import com.example.data.db.SweepHistoryEntity
import com.example.data.db.TidyBinItemEntity
import com.example.data.db.WatchedFolderEntity
import com.example.data.model.AppPreferences
import com.example.data.model.ScanProgress
import com.example.data.model.ScanSummary
import com.example.data.model.ScannedFile
import com.example.data.model.ScheduleMode
import com.example.data.scanner.FormatUtils
import com.example.data.worker.SweepScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TidyUiState(
    val watchedFolders: List<WatchedFolderEntity> = emptyList(),
    val sweepHistory: List<SweepHistoryEntity> = emptyList(),
    val tidyBinItems: List<TidyBinItemEntity> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val scanSummary: ScanSummary = ScanSummary(),
    val scanProgress: ScanProgress = ScanProgress(),
    val selectedExtraUris: Set<String> = emptySet(),
    val isActionRunning: Boolean = false,
) {
    val overdueBinItems: List<TidyBinItemEntity>
        get() = tidyBinItems.filter {
            FormatUtils.ageInDays(it.trashedAtMillis) >= preferences.trashMaxAgeDays
        }

    val totalTrashCount: Int
        get() = tidyBinItems.size + scanSummary.foundTrashFiles.size

    val totalTrashBytes: Long
        get() = tidyBinItems.sumOf { it.sizeBytes } + scanSummary.foundTrashBytes
}

class TidyViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TidySweepApp
    private val localRepo = app.container.localRepository
    private val prefsRepo = app.container.preferencesRepository
    private val scanner = app.container.folderScanner

    private val _scanSummary = MutableStateFlow(ScanSummary())
    private val _scanProgress = MutableStateFlow(ScanProgress())
    private val _selectedExtraUris = MutableStateFlow<Set<String>>(emptySet())
    private val _isActionRunning = MutableStateFlow(false)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<TidyUiState> = combine(
        combine(
            localRepo.watchedFolders,
            localRepo.sweepHistory,
            localRepo.tidyBinItems,
            prefsRepo.preferences,
        ) { folders, history, bin, prefs ->
            PersistedSlice(folders, history, bin, prefs)
        },
        combine(
            _scanSummary,
            _scanProgress,
            _selectedExtraUris,
            _isActionRunning,
        ) { summary, progress, selected, busy ->
            RuntimeSlice(summary, progress, selected, busy)
        },
    ) { persisted, runtime ->
        TidyUiState(
            watchedFolders = persisted.folders,
            sweepHistory = persisted.history,
            tidyBinItems = persisted.bin,
            preferences = persisted.prefs,
            scanSummary = runtime.summary,
            scanProgress = runtime.progress,
            selectedExtraUris = runtime.selected,
            isActionRunning = runtime.busy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TidyUiState(),
    )

    private data class PersistedSlice(
        val folders: List<WatchedFolderEntity>,
        val history: List<SweepHistoryEntity>,
        val bin: List<TidyBinItemEntity>,
        val prefs: AppPreferences,
    )

    private data class RuntimeSlice(
        val summary: ScanSummary,
        val progress: ScanProgress,
        val selected: Set<String>,
        val busy: Boolean,
    )

    fun addWatchedFolder(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                app.contentResolver.takePersistableUriPermission(treeUri, flags)
            }.onFailure {
                // Fallback to read-only persistable grant if provider doesn't allow write flag
                runCatching {
                    app.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }

            // Use the folder's real name (allowed for folders the user picked), else a cleaned-up fallback
            val displayName = runCatching {
                androidx.documentfile.provider.DocumentFile.fromTreeUri(app, treeUri)?.name
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: FormatUtils.readableFolderName(treeUri)
            localRepo.upsertFolder(
                WatchedFolderEntity(
                    treeUriString = treeUri.toString(),
                    displayName = displayName,
                ),
            )
            emitMessage("Added \"$displayName\" — sweeping now…")
            runTidySweep()
        }
    }

    fun removeWatchedFolder(folder: WatchedFolderEntity) {
        viewModelScope.launch {
            runCatching {
                val uri = Uri.parse(folder.treeUriString)
                app.contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            localRepo.deleteFolder(folder.treeUriString)
            emitMessage("Stopped watching \"${folder.displayName}\"")
        }
    }

    fun runTidySweep() {
        if (_scanProgress.value.isScanning) return
        viewModelScope.launch {
            val folders = localRepo.getWatchedFoldersOnce()
            if (folders.isEmpty()) {
                emitMessage("Add a folder first so TidySweep knows where to look.")
                return@launch
            }
            val prefs = prefsRepo.getOnce()
            val ignored = localRepo.getIgnoredGroupKeysOnce()

            _scanProgress.value = ScanProgress(
                isScanning = true,
                currentFolder = folders.first().displayName,
                phaseLabel = "Starting quick sweep…",
            )
            val (summary, perFolderCounts) = scanner.scanWatchedFolders(
                folders = folders,
                includeSubfolders = prefs.includeSubfolders,
                detectCopyNames = prefs.detectCopyNames,
                ignoredGroupKeys = ignored,
                onProgress = { progress -> _scanProgress.value = progress },
            )
            val now = System.currentTimeMillis()
            perFolderCounts.forEach { (uri, count) ->
                localRepo.updateFolderStats(uri, now, count)
            }

            val binCount = localRepo.getTidyBinOnce().size
            localRepo.recordSweep(
                SweepHistoryEntity(
                    timestampMillis = now,
                    triggerType = "Manual",
                    filesScanned = summary.totalFilesScanned,
                    duplicatesFound = summary.duplicateExtraCount,
                    extrasCleaned = 0,
                    docsFound = summary.looseDocs.size,
                    docsSorted = 0,
                    trashFound = summary.foundTrashFiles.size + binCount,
                    bytesReclaimed = 0L,
                ),
            )

            _scanSummary.value = summary
            _selectedExtraUris.value = summary.duplicateGroups
                .flatMap { it.extras.map { file -> file.uriString } }
                .toSet()
            _scanProgress.value = ScanProgress(isScanning = false)

            val extras = summary.duplicateExtraCount
            val docs = summary.looseDocs.size
            val msg = if (extras == 0 && docs == 0 && summary.foundTrashFiles.isEmpty()) {
                "All tidy! Scanned ${summary.totalFilesScanned} files."
            } else {
                "Found $extras ${if (extras == 1) "copy" else "copies"}, $docs loose docs, and ${summary.foundTrashFiles.size} trash items."
            }
            emitMessage(msg)
        }
    }

    fun runQuickPhotoPickerScan(uris: List<Uri>) {
        if (uris.isEmpty() || _scanProgress.value.isScanning) return
        viewModelScope.launch {
            val prefs = prefsRepo.getOnce()
            val ignored = localRepo.getIgnoredGroupKeysOnce()
            _scanProgress.value = ScanProgress(
                isScanning = true,
                currentFolder = "Selected photos",
                phaseLabel = "Checking ${uris.size} selected photos…",
            )
            val summary = scanner.scanQuickPickedUris(
                uris = uris,
                detectCopyNames = prefs.detectCopyNames,
                ignoredGroupKeys = ignored,
                onProgress = { progress -> _scanProgress.value = progress },
            )
            _scanSummary.value = summary
            _selectedExtraUris.value = summary.duplicateGroups
                .flatMap { it.extras.map { file -> file.uriString } }
                .toSet()
            _scanProgress.value = ScanProgress(isScanning = false)
            localRepo.recordSweep(
                SweepHistoryEntity(
                    timestampMillis = System.currentTimeMillis(),
                    triggerType = "Quick Check",
                    filesScanned = summary.totalFilesScanned,
                    duplicatesFound = summary.duplicateExtraCount,
                    extrasCleaned = 0,
                    docsFound = 0,
                    docsSorted = 0,
                    trashFound = 0,
                    bytesReclaimed = 0L,
                ),
            )
            emitMessage("Checked ${uris.size} photos — ${summary.duplicateExtraCount} duplicate copies found.")
        }
    }

    fun toggleExtraSelection(uriString: String) {
        val current = _selectedExtraUris.value.toMutableSet()
        if (uriString in current) current.remove(uriString) else current.add(uriString)
        _selectedExtraUris.value = current
    }

    fun selectAllExtras() {
        _selectedExtraUris.value = _scanSummary.value.duplicateGroups
            .flatMap { it.extras.map { f -> f.uriString } }
            .toSet()
    }

    fun clearExtraSelection() {
        _selectedExtraUris.value = emptySet()
    }

    fun setGroupKeepItem(groupKey: String, newKeepUri: String) {
        val summary = _scanSummary.value
        val updatedGroups = summary.duplicateGroups.map { group ->
            if (group.groupKey == groupKey) {
                group.copy(keepUriString = newKeepUri)
            } else {
                group
            }
        }
        val selected = _selectedExtraUris.value.toMutableSet()
        // Never keep the chosen original marked for removal
        selected.remove(newKeepUri)
        updatedGroups.firstOrNull { it.groupKey == groupKey }?.extras?.forEach {
            selected.add(it.uriString)
        }
        _scanSummary.value = summary.copy(duplicateGroups = updatedGroups)
        _selectedExtraUris.value = selected
    }

    fun ignoreDuplicateGroup(groupKey: String) {
        viewModelScope.launch {
            localRepo.ignoreGroup(groupKey)
            val summary = _scanSummary.value
            val removedGroup = summary.duplicateGroups.firstOrNull { it.groupKey == groupKey }
            val updatedGroups = summary.duplicateGroups.filterNot { it.groupKey == groupKey }
            val selected = _selectedExtraUris.value.toMutableSet()
            removedGroup?.items?.forEach { selected.remove(it.uriString) }
            _scanSummary.value = summary.copy(duplicateGroups = updatedGroups)
            _selectedExtraUris.value = selected
            emitMessage("Group ignored — kept all copies.")
        }
    }

    fun resetIgnoredGroups() {
        viewModelScope.launch {
            localRepo.resetIgnoredGroups()
            emitMessage("Ignored duplicate groups reset.")
        }
    }

    fun cleanSelectedExtras(useSafeBin: Boolean) {
        val selectedUris = _selectedExtraUris.value
        if (selectedUris.isEmpty() || _isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            val currentSummary = _scanSummary.value
            val allExtras = currentSummary.duplicateGroups.flatMap { it.extras }
            val targets = allExtras.filter { it.uriString in selectedUris }

            var cleanedCount = 0
            var reclaimedBytes = 0L
            val removedUris = mutableSetOf<String>()

            for (file in targets) {
                if (useSafeBin && file.treeUriString.isNotBlank()) {
                    val binItem = scanner.moveToTidyBin(file)
                    if (binItem != null) {
                        localRepo.addToTidyBin(binItem)
                        cleanedCount++
                        reclaimedBytes += file.sizeBytes
                        removedUris.add(file.uriString)
                    }
                } else {
                    val deleted = scanner.deleteSafFile(file.uriString)
                    if (deleted) {
                        cleanedCount++
                        reclaimedBytes += file.sizeBytes
                        removedUris.add(file.uriString)
                    }
                }
            }

            if (cleanedCount > 0) {
                val updatedGroups = currentSummary.duplicateGroups
                    .mapNotNull { group ->
                        val remaining = group.items.filterNot { it.uriString in removedUris }
                        if (remaining.size <= 1) null else group.copy(items = remaining)
                    }
                _scanSummary.value = currentSummary.copy(
                    duplicateGroups = updatedGroups,
                    uniquePhotos = currentSummary.uniquePhotos.filterNot { it.uriString in removedUris },
                )
                _selectedExtraUris.value = _selectedExtraUris.value - removedUris

                localRepo.recordSweep(
                    SweepHistoryEntity(
                        timestampMillis = System.currentTimeMillis(),
                        triggerType = if (useSafeBin) "Moved to Bin" else "Deleted Copies",
                        filesScanned = currentSummary.totalFilesScanned,
                        duplicatesFound = currentSummary.duplicateExtraCount,
                        extrasCleaned = cleanedCount,
                        docsFound = currentSummary.looseDocs.size,
                        docsSorted = 0,
                        trashFound = currentSummary.foundTrashFiles.size,
                        bytesReclaimed = reclaimedBytes,
                    ),
                )
                val verb = if (useSafeBin) "Moved" else "Deleted"
                val dest = if (useSafeBin) " to Tidy Bin" else ""
                emitMessage("$verb $cleanedCount duplicate ${if (cleanedCount == 1) "copy" else "copies"}$dest (${FormatUtils.formatBytes(reclaimedBytes)}).")
            } else {
                emitMessage("Could not remove those items. Add their folder via Add Folder to allow edits.")
            }
            _isActionRunning.value = false
        }
    }

    fun gatherUniquePhotosTo(destinationTreeUri: Uri) {
        val photos = _scanSummary.value.uniquePhotos
        if (photos.isEmpty() || _isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            val copied = scanner.gatherUniquePhotosToFolder(photos, destinationTreeUri)
            _isActionRunning.value = false
            emitMessage(
                if (copied > 0) {
                    "Gathered $copied unique ${if (copied == 1) "photo" else "photos"} into ${FolderScannerName.GATHERED}."
                } else {
                    "All unique photos are already gathered in that folder."
                },
            )
        }
    }

    fun straightenDocsTo(destinationTreeUri: Uri) {
        val docs = _scanSummary.value.looseDocs
        if (docs.isEmpty() || _isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            val sorted = scanner.straightenDocsToFolder(docs, destinationTreeUri)
            if (sorted > 0) {
                localRepo.recordSweep(
                    SweepHistoryEntity(
                        timestampMillis = System.currentTimeMillis(),
                        triggerType = "Sorted Docs",
                        filesScanned = _scanSummary.value.totalFilesScanned,
                        duplicatesFound = _scanSummary.value.duplicateExtraCount,
                        extrasCleaned = 0,
                        docsFound = docs.size,
                        docsSorted = sorted,
                        trashFound = _scanSummary.value.foundTrashFiles.size,
                        bytesReclaimed = 0L,
                    ),
                )
            }
            _isActionRunning.value = false
            emitMessage(
                if (sorted > 0) {
                    "Organized $sorted ${if (sorted == 1) "doc" else "docs"} into clean category folders."
                } else {
                    "Documents were already organized in that folder."
                },
            )
        }
    }

    fun restoreBinItem(item: TidyBinItemEntity) {
        if (_isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            val restored = scanner.restoreFromTidyBin(item)
            if (restored) {
                localRepo.removeFromTidyBin(item.id)
                emitMessage("Restored \"${item.fileName}\" to ${item.originalFolderLabel}.")
            } else {
                emitMessage("Could not restore \"${item.fileName}\" — check folder access.")
            }
            _isActionRunning.value = false
        }
    }

    fun deleteBinItemPermanently(item: TidyBinItemEntity) {
        viewModelScope.launch {
            if (scanner.deleteBinFilePermanently(item)) {
                localRepo.removeFromTidyBin(item.id)
                emitMessage("Deleted \"${item.fileName}\" (${FormatUtils.formatBytes(item.sizeBytes)} freed).")
            }
        }
    }

    fun emptyTidyBin(onlyOverdue: Boolean) {
        if (_isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            val maxAge = prefsRepo.getOnce().trashMaxAgeDays
            val all = localRepo.getTidyBinOnce()
            val targets = if (onlyOverdue) {
                all.filter { FormatUtils.ageInDays(it.trashedAtMillis) >= maxAge }
            } else {
                all
            }
            var freed = 0L
            var count = 0
            for (item in targets) {
                if (scanner.deleteBinFilePermanently(item)) {
                    localRepo.removeFromTidyBin(item.id)
                    freed += item.sizeBytes
                    count++
                }
            }
            _isActionRunning.value = false
            if (count > 0) {
                emitMessage("Cleared $count bin ${if (count == 1) "item" else "items"} (${FormatUtils.formatBytes(freed)} freed).")
            } else {
                emitMessage("No bin items needed clearing.")
            }
        }
    }

    fun deleteFoundTrashFile(file: ScannedFile) {
        viewModelScope.launch {
            val ok = scanner.deleteSafFile(file.uriString)
            if (ok) {
                val summary = _scanSummary.value
                _scanSummary.value = summary.copy(
                    foundTrashFiles = summary.foundTrashFiles.filterNot { it.uriString == file.uriString },
                )
                emitMessage("Removed leftover file \"${file.name}\".")
            } else {
                emitMessage("Could not remove \"${file.name}\" from this folder.")
            }
        }
    }

    fun clearAllFoundTrashFiles() {
        val targets = _scanSummary.value.foundTrashFiles
        if (targets.isEmpty() || _isActionRunning.value) return
        viewModelScope.launch {
            _isActionRunning.value = true
            var removed = 0
            var freed = 0L
            val removedUris = mutableSetOf<String>()
            for (file in targets) {
                if (scanner.deleteSafFile(file.uriString)) {
                    removed++
                    freed += file.sizeBytes
                    removedUris.add(file.uriString)
                }
            }
            val summary = _scanSummary.value
            _scanSummary.value = summary.copy(
                foundTrashFiles = summary.foundTrashFiles.filterNot { it.uriString in removedUris },
            )
            _isActionRunning.value = false
            emitMessage(
                if (removed > 0) {
                    "Cleared $removed leftover trash ${if (removed == 1) "file" else "files"} (${FormatUtils.formatBytes(freed)})."
                } else {
                    "No leftover files could be deleted."
                },
            )
        }
    }

    fun updateScheduleMode(mode: ScheduleMode) {
        viewModelScope.launch {
            prefsRepo.setScheduleMode(mode)
            val prefs = prefsRepo.getOnce()
            SweepScheduler.applySchedule(app, mode, prefs.nightlyHour)
            val label = when (mode) {
                ScheduleMode.MANUAL -> "Manual only — TidySweep will run only when you tap Tidy Now."
                ScheduleMode.NIGHTLY -> "Scheduled nightly around ${FormatUtils.formatHour(prefs.nightlyHour)}."
                ScheduleMode.CHARGING -> "Scheduled to check when your phone is plugged in."
                ScheduleMode.NIGHTLY_AND_CHARGING -> "Scheduled nightly around ${FormatUtils.formatHour(prefs.nightlyHour)} while plugged in."
            }
            emitMessage(label)
        }
    }

    fun updateNightlyHour(hour: Int) {
        viewModelScope.launch {
            prefsRepo.setNightlyHour(hour)
            val prefs = prefsRepo.getOnce()
            if (prefs.scheduleMode == ScheduleMode.NIGHTLY || prefs.scheduleMode == ScheduleMode.NIGHTLY_AND_CHARGING) {
                SweepScheduler.applySchedule(app, prefs.scheduleMode, hour)
            }
        }
    }

    fun updateTrashMaxAgeDays(days: Int) {
        viewModelScope.launch {
            prefsRepo.setTrashMaxAgeDays(days)
        }
    }

    fun setRemindOnStaleTrash(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setRemindOnStaleTrash(enabled) }
    }

    fun setSafeBinByDefault(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSafeBinByDefault(enabled) }
    }

    fun setIncludeSubfolders(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setIncludeSubfolders(enabled) }
    }

    fun setDetectCopyNames(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDetectCopyNames(enabled) }
    }

    fun setNotifyAfterSweep(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNotifyAfterSweep(enabled) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            localRepo.clearHistory()
            emitMessage("Sweep history cleared.")
        }
    }

    private suspend fun emitMessage(message: String) {
        _snackbarEvents.emit(message)
    }

    private object FolderScannerName {
        const val GATHERED = com.example.data.scanner.FolderScanner.GATHERED_PHOTOS_FOLDER_NAME
    }
}
