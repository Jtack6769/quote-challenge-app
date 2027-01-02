package com.example.data.model

enum class ScheduleMode(val label: String, val subtitle: String) {
    MANUAL(
        label = "Only when I tell it to",
        subtitle = "No background runs — tap Tidy Now whenever you want.",
    ),
    NIGHTLY(
        label = "At night",
        subtitle = "Runs quietly once every night around your chosen hour.",
    ),
    CHARGING(
        label = "When plugged in",
        subtitle = "Runs automatically whenever your phone is charging.",
    ),
    NIGHTLY_AND_CHARGING(
        label = "Nightly & plugged in",
        subtitle = "Best balance — sweeps overnight only while on power.",
    ),
}

enum class FileKind {
    IMAGE,
    DOCUMENT,
    TRASH_OR_TEMP,
}

enum class DocCategory(val displayName: String, val folderName: String) {
    PDF("PDFs", "PDFs"),
    DOCUMENT("Documents", "Documents"),
    SPREADSHEET("Spreadsheets", "Spreadsheets"),
    PRESENTATION("Presentations", "Presentations"),
    ARCHIVE("Archives", "Archives"),
    TEXT("Text & Notes", "Text Notes"),
    OTHER("Other Files", "Other"),
}

enum class DuplicateMatchType(val badgeLabel: String) {
    EXACT_HASH("Exact copy"),
    COPY_NAME("Copy name"),
}

data class ScannedFile(
    val uriString: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val folderLabel: String,
    val relativePath: String,
    val treeUriString: String,
    val kind: FileKind,
    val docCategory: DocCategory? = null,
    val sha256: String? = null,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
) {
    val isImage: Boolean get() = kind == FileKind.IMAGE
    val resolutionLabel: String
        get() = if (widthPx > 0 && heightPx > 0) "${widthPx}×${heightPx}" else ""
}

data class DuplicateGroup(
    val groupKey: String,
    val matchType: DuplicateMatchType,
    val keepUriString: String,
    val items: List<ScannedFile>,
) {
    val extras: List<ScannedFile>
        get() = items.filter { it.uriString != keepUriString }

    val reclaimableBytes: Long
        get() = extras.sumOf { it.sizeBytes }
}

data class ScanSummary(
    val scannedAtMillis: Long = 0L,
    val totalFilesScanned: Int = 0,
    val uniquePhotos: List<ScannedFile> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val looseDocs: List<ScannedFile> = emptyList(),
    val foundTrashFiles: List<ScannedFile> = emptyList(),
    val isQuickPickerScan: Boolean = false,
) {
    val duplicateExtraCount: Int
        get() = duplicateGroups.sumOf { it.extras.size }

    val duplicateExtraBytes: Long
        get() = duplicateGroups.sumOf { it.reclaimableBytes }

    val looseDocsBytes: Long
        get() = looseDocs.sumOf { it.sizeBytes }

    val foundTrashBytes: Long
        get() = foundTrashFiles.sumOf { it.sizeBytes }
}

data class ScanProgress(
    val isScanning: Boolean = false,
    val currentFolder: String = "",
    val filesChecked: Int = 0,
    val phaseLabel: String = "",
)

data class AppPreferences(
    val scheduleMode: ScheduleMode = ScheduleMode.MANUAL,
    val nightlyHour: Int = 2,
    val trashMaxAgeDays: Int = 14,
    val remindOnStaleTrash: Boolean = true,
    val safeBinByDefault: Boolean = true,
    val includeSubfolders: Boolean = true,
    val detectCopyNames: Boolean = true,
    val notifyAfterSweep: Boolean = true,
    val lastScheduledRunMillis: Long = 0L,
)
