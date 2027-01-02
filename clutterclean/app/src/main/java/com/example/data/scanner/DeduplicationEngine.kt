package com.example.data.scanner

import com.example.data.model.DocCategory
import com.example.data.model.DuplicateGroup
import com.example.data.model.DuplicateMatchType
import com.example.data.model.FileKind
import com.example.data.model.ScanSummary
import com.example.data.model.ScannedFile
import java.util.Locale

object DeduplicationEngine {

    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "avif",
    )

    private val trashExtensions = setOf("tmp", "temp", "bak", "part", "crdownload")

    private val copySuffixRegex = Regex(
        pattern = """(?i)(\s*[\(\[]\d+[\)\]]|[\s_-]+copy(\s*\d+)?|[\s_-]+duplicate(\s*\d+)?|-edited)$""",
    )

    fun classifyFile(name: String, mimeType: String, relativePath: String): Pair<FileKind, DocCategory?> {
        val lowerName = name.lowercase(Locale.US)
        val lowerPath = relativePath.lowercase(Locale.US)
        val ext = lowerName.substringAfterLast('.', "")

        if (lowerPath.contains("/.trash") ||
            lowerPath.startsWith(".trash") ||
            lowerName.startsWith(".trashed-") ||
            lowerName.startsWith(".pending-") ||
            ext in trashExtensions
        ) {
            return FileKind.TRASH_OR_TEMP to null
        }

        if (mimeType.startsWith("image/") || ext in imageExtensions) {
            return FileKind.IMAGE to null
        }

        val category = when (ext) {
            "pdf" -> DocCategory.PDF
            "doc", "docx", "odt", "rtf", "pages" -> DocCategory.DOCUMENT
            "xls", "xlsx", "ods", "csv", "numbers" -> DocCategory.SPREADSHEET
            "ppt", "pptx", "odp", "key" -> DocCategory.PRESENTATION
            "zip", "rar", "7z", "tar", "gz" -> DocCategory.ARCHIVE
            "txt", "md", "log", "json", "xml" -> DocCategory.TEXT
            else -> when {
                mimeType == "application/pdf" -> DocCategory.PDF
                mimeType.startsWith("text/") -> DocCategory.TEXT
                else -> DocCategory.OTHER
            }
        }
        return FileKind.DOCUMENT to category
    }

    /**
     * Strips trailing copy markers like " (1)", "_copy", "-copy 2", "-edited" from the filename stem.
     */
    fun normalizedBaseName(fileName: String): String {
        val dotIndex = fileName.lastIndexOf('.')
        val stem = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        val ext = if (dotIndex > 0) fileName.substring(dotIndex + 1).lowercase(Locale.US) else ""
        var current = stem.trim()
        // Peel repeated suffixes like "photo (1) (2)"
        repeat(3) {
            val stripped = copySuffixRegex.replace(current, "").trim()
            if (stripped.isNotBlank() && stripped != current) {
                current = stripped
            }
        }
        val normalizedStem = current.lowercase(Locale.US)
        return if (ext.isNotEmpty()) "$normalizedStem.$ext" else normalizedStem
    }

    fun isLikelyCopyName(fileName: String): Boolean {
        val dotIndex = fileName.lastIndexOf('.')
        val stem = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
        return copySuffixRegex.containsMatchIn(stem.trim())
    }

    /**
     * Picks the best original file to keep:
     * 1. Non-copy filename preferred over "(1)" / "_copy"
     * 2. Larger pixel resolution preferred
     * 3. Larger file size preferred (less compressed)
     * 4. Older modification timestamp preferred (original capture)
     */
    fun chooseBestOriginal(files: List<ScannedFile>): ScannedFile {
        return files.minWithOrNull(
            compareBy<ScannedFile> { if (isLikelyCopyName(it.name)) 1 else 0 }
                .thenByDescending { it.widthPx.toLong() * it.heightPx.toLong() }
                .thenByDescending { it.sizeBytes }
                .thenBy { if (it.lastModifiedMillis > 0L) it.lastModifiedMillis else Long.MAX_VALUE }
                .thenBy { it.name.length },
        ) ?: files.first()
    }

    fun buildSummary(
        files: List<ScannedFile>,
        ignoredGroupKeys: Set<String>,
        detectCopyNames: Boolean,
        isQuickPickerScan: Boolean = false,
        scannedAtMillis: Long = System.currentTimeMillis(),
    ): ScanSummary {
        val images = files.filter { it.kind == FileKind.IMAGE }
        val docs = files.filter { it.kind == FileKind.DOCUMENT }
        val trash = files.filter { it.kind == FileKind.TRASH_OR_TEMP }

        val assignedUris = mutableSetOf<String>()
        val groups = mutableListOf<DuplicateGroup>()

        // Pass 1: Exact SHA-256 content duplicates among images
        images
            .filter { !it.sha256.isNullOrBlank() && it.sizeBytes > 0L }
            .groupBy { it.sha256!! }
            .forEach { (hash, matches) ->
                if (matches.size > 1) {
                    val key = "hash:$hash"
                    if (key !in ignoredGroupKeys) {
                        val best = chooseBestOriginal(matches)
                        groups.add(
                            DuplicateGroup(
                                groupKey = key,
                                matchType = DuplicateMatchType.EXACT_HASH,
                                keepUriString = best.uriString,
                                items = matches.sortedBy { if (it.uriString == best.uriString) 0 else 1 },
                            ),
                        )
                        assignedUris.addAll(matches.map { it.uriString })
                    } else {
                        // Still treat the group's extra items gracefully if ignored
                        assignedUris.addAll(matches.map { it.uriString })
                    }
                }
            }

        // Pass 2: Copy/extra filename matches among remaining images (e.g. photo.jpg & photo (1).jpg)
        if (detectCopyNames) {
            images
                .filter { it.uriString !in assignedUris }
                .groupBy { normalizedBaseName(it.name) }
                .forEach { (baseName, matches) ->
                    val hasCopyMarker = matches.any { isLikelyCopyName(it.name) }
                    if (matches.size > 1 && hasCopyMarker) {
                        val key = "name:$baseName"
                        if (key !in ignoredGroupKeys) {
                            val best = chooseBestOriginal(matches)
                            groups.add(
                                DuplicateGroup(
                                    groupKey = key,
                                    matchType = DuplicateMatchType.COPY_NAME,
                                    keepUriString = best.uriString,
                                    items = matches.sortedBy { if (it.uriString == best.uriString) 0 else 1 },
                                ),
                            )
                            assignedUris.addAll(matches.map { it.uriString })
                        }
                    }
                }
        }

        // Build unified unique photos list: every non-duplicate image + the kept original from each group
        val extraUris = groups.flatMap { group -> group.extras.map { it.uriString } }.toSet()
        val uniquePhotos = images
            .filter { it.uriString !in extraUris }
            .sortedByDescending { it.lastModifiedMillis }

        return ScanSummary(
            scannedAtMillis = scannedAtMillis,
            totalFilesScanned = files.size,
            uniquePhotos = uniquePhotos,
            duplicateGroups = groups.sortedByDescending { it.reclaimableBytes },
            looseDocs = docs.sortedByDescending { it.lastModifiedMillis },
            foundTrashFiles = trash.sortedBy { it.lastModifiedMillis },
            isQuickPickerScan = isQuickPickerScan,
        )
    }
}
