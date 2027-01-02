package com.example.data.scanner

import android.content.ContentResolver
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.TidyBinItemEntity
import com.example.data.db.WatchedFolderEntity
import com.example.data.model.DocCategory
import com.example.data.model.FileKind
import com.example.data.model.ScanProgress
import com.example.data.model.ScanSummary
import com.example.data.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

class FolderScanner(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver
    private val binDir: File
        get() = File(context.filesDir, "tidy_bin").apply { if (!exists()) mkdirs() }

    suspend fun scanWatchedFolders(
        folders: List<WatchedFolderEntity>,
        includeSubfolders: Boolean,
        detectCopyNames: Boolean,
        ignoredGroupKeys: Set<String>,
        onProgress: (ScanProgress) -> Unit = {},
    ): Pair<ScanSummary, Map<String, Int>> = withContext(Dispatchers.IO) {
        val allFiles = mutableListOf<ScannedFile>()
        val perFolderCounts = mutableMapOf<String, Int>()

        for (folder in folders) {
            val treeUri = runCatching { Uri.parse(folder.treeUriString) }.getOrNull() ?: continue
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: continue
            if (!rootDoc.canRead()) continue

            onProgress(
                ScanProgress(
                    isScanning = true,
                    currentFolder = folder.displayName,
                    filesChecked = allFiles.size,
                    phaseLabel = "Searching folders…",
                ),
            )

            var folderCount = 0
            traverseDocument(
                doc = rootDoc,
                rootLabel = folder.displayName,
                treeUriString = folder.treeUriString,
                currentRelative = "",
                includeSubfolders = includeSubfolders,
                maxDepth = 5,
                depth = 0,
                collector = allFiles,
                onFileSeen = {
                    folderCount++
                    if (allFiles.size % 15 == 0) {
                        onProgress(
                            ScanProgress(
                                isScanning = true,
                                currentFolder = folder.displayName,
                                filesChecked = allFiles.size,
                                phaseLabel = "Searching ${folder.displayName}…",
                            ),
                        )
                    }
                },
            )
            perFolderCounts[folder.treeUriString] = folderCount
        }

        // Only compute SHA-256 hashes for images whose size collides OR that might match another image
        // to keep scanning super lightweight and battery-friendly!
        onProgress(
            ScanProgress(
                isScanning = true,
                currentFolder = "Comparing photos",
                filesChecked = allFiles.size,
                phaseLabel = "Checking for duplicate copies…",
            ),
        )
        val hashedFiles = computeCandidateHashes(allFiles)
        val summary = DeduplicationEngine.buildSummary(
            files = hashedFiles,
            ignoredGroupKeys = ignoredGroupKeys,
            detectCopyNames = detectCopyNames,
            isQuickPickerScan = false,
        )
        summary to perFolderCounts
    }

    suspend fun scanQuickPickedUris(
        uris: List<Uri>,
        detectCopyNames: Boolean,
        ignoredGroupKeys: Set<String>,
        onProgress: (ScanProgress) -> Unit = {},
    ): ScanSummary = withContext(Dispatchers.IO) {
        val collected = mutableListOf<ScannedFile>()
        uris.forEachIndexed { index, uri ->
            val meta = querySingleUriMetadata(uri)
            if (meta != null) {
                collected.add(meta)
            }
            onProgress(
                ScanProgress(
                    isScanning = true,
                    currentFolder = "Selected photos",
                    filesChecked = index + 1,
                    phaseLabel = "Checking selected photos…",
                ),
            )
        }
        val hashed = computeCandidateHashes(collected)
        DeduplicationEngine.buildSummary(
            files = hashed,
            ignoredGroupKeys = ignoredGroupKeys,
            detectCopyNames = detectCopyNames,
            isQuickPickerScan = true,
        )
    }

    private fun traverseDocument(
        doc: DocumentFile,
        rootLabel: String,
        treeUriString: String,
        currentRelative: String,
        includeSubfolders: Boolean,
        maxDepth: Int,
        depth: Int,
        collector: MutableList<ScannedFile>,
        onFileSeen: () -> Unit,
    ) {
        val children = runCatching { doc.listFiles() }.getOrNull() ?: return
        for (child in children) {
            val name = child.name ?: continue
            // Skip our own generated sorted folder so we don't keep re-listing sorted docs as loose
            if (child.isDirectory) {
                if (name == SORTED_DOCS_FOLDER_NAME || name == GATHERED_PHOTOS_FOLDER_NAME) continue
                if (includeSubfolders && depth < maxDepth) {
                    val nextRel = if (currentRelative.isEmpty()) name else "$currentRelative/$name"
                    traverseDocument(
                        doc = child,
                        rootLabel = rootLabel,
                        treeUriString = treeUriString,
                        currentRelative = nextRel,
                        includeSubfolders = true,
                        maxDepth = maxDepth,
                        depth = depth + 1,
                        collector = collector,
                        onFileSeen = onFileSeen,
                    )
                }
            } else if (child.isFile) {
                val mime = child.type ?: ""
                val relativePath = if (currentRelative.isEmpty()) name else "$currentRelative/$name"
                val (kind, docCategory) = DeduplicationEngine.classifyFile(name, mime, relativePath)
                val size = child.length().coerceAtLeast(0L)
                val modified = child.lastModified().coerceAtLeast(0L)
                val folderLabel = if (currentRelative.isEmpty()) rootLabel else currentRelative.substringAfterLast('/')
                collector.add(
                    ScannedFile(
                        uriString = child.uri.toString(),
                        name = name,
                        mimeType = mime.ifBlank { guessMimeType(name) },
                        sizeBytes = size,
                        lastModifiedMillis = modified,
                        folderLabel = folderLabel,
                        relativePath = "$rootLabel/$relativePath",
                        treeUriString = treeUriString,
                        kind = kind,
                        docCategory = docCategory,
                    ),
                )
                onFileSeen()
            }
        }
    }

    private fun computeCandidateHashes(files: List<ScannedFile>): List<ScannedFile> {
        val imageSizeGroups = files
            .filter { it.kind == FileKind.IMAGE && it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }

        val candidateUris = imageSizeGroups.values
            .filter { it.size > 1 }
            .flatten()
            .map { it.uriString }
            .toSet()

        return files.map { file ->
            if (file.uriString in candidateUris) {
                val uri = Uri.parse(file.uriString)
                val hash = computeSha256(uri)
                val (w, h) = readImageBounds(uri)
                file.copy(sha256 = hash, widthPx = w, heightPx = h)
            } else {
                file
            }
        }
    }

    private fun querySingleUriMetadata(uri: Uri): ScannedFile? {
        var name = "photo_${uri.lastPathSegment ?: System.currentTimeMillis()}"
        var size = 0L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
        }
        val mime = resolver.getType(uri) ?: guessMimeType(name)
        val (kind, category) = DeduplicationEngine.classifyFile(name, mime, name)
        val (w, h) = if (kind == FileKind.IMAGE) readImageBounds(uri) else (0 to 0)
        return ScannedFile(
            uriString = uri.toString(),
            name = name,
            mimeType = mime,
            sizeBytes = size,
            lastModifiedMillis = System.currentTimeMillis(),
            folderLabel = "Selected",
            relativePath = "Selected/$name",
            treeUriString = "",
            kind = kind,
            docCategory = category,
            widthPx = w,
            heightPx = h,
        )
    }

    private fun computeSha256(uri: Uri): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    private fun readImageBounds(uri: Uri): Pair<Int, Int> {
        return runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            }
            options.outWidth.coerceAtLeast(0) to options.outHeight.coerceAtLeast(0)
        }.getOrDefault(0 to 0)
    }

    suspend fun moveToTidyBin(file: ScannedFile): TidyBinItemEntity? = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(file.uriString) }.getOrNull() ?: return@withContext null
        val id = UUID.randomUUID().toString()
        val safeName = file.name.replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
        val destFile = File(binDir, "${id}_$safeName")

        // First copy into app's local reversible bin
        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)

        if (!copied) {
            destFile.delete()
            return@withContext null
        }

        // Then remove the original SAF document
        val deleted = deleteSafUri(uri)
        if (!deleted) {
            // Keep app tidy: if we couldn't delete the source (e.g. read-only picker URI), clean up temp copy
            destFile.delete()
            return@withContext null
        }

        TidyBinItemEntity(
            id = id,
            originalUriString = file.uriString,
            binFilePath = destFile.absolutePath,
            fileName = file.name,
            mimeType = file.mimeType,
            sizeBytes = destFile.length().takeIf { it > 0L } ?: file.sizeBytes,
            originalFolderLabel = file.folderLabel,
            originalTreeUriString = file.treeUriString,
            trashedAtMillis = System.currentTimeMillis(),
        )
    }

    suspend fun restoreFromTidyBin(item: TidyBinItemEntity): Boolean = withContext(Dispatchers.IO) {
        val sourceFile = File(item.binFilePath)
        if (!sourceFile.exists()) return@withContext false
        val treeUri = runCatching { Uri.parse(item.originalTreeUriString) }.getOrNull() ?: return@withContext false
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext false
        val targetName = uniqueFileName(rootDoc, item.fileName)
        val created = rootDoc.createFile(item.mimeType.ifBlank { "application/octet-stream" }, targetName)
            ?: return@withContext false

        val restored = runCatching {
            resolver.openOutputStream(created.uri)?.use { output ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)

        if (restored) {
            sourceFile.delete()
        }
        restored
    }

    suspend fun deleteBinFilePermanently(item: TidyBinItemEntity): Boolean = withContext(Dispatchers.IO) {
        val file = File(item.binFilePath)
        !file.exists() || file.delete()
    }

    suspend fun deleteSafFile(uriString: String): Boolean = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext false
        deleteSafUri(uri)
    }

    private fun deleteSafUri(uri: Uri): Boolean {
        return runCatching {
            val doc = DocumentFile.fromSingleUri(context, uri)
            doc?.delete() == true
        }.getOrDefault(false)
    }

    /**
     * Copies all unique photos into a clean destination folder chosen by the user via SAF.
     */
    suspend fun gatherUniquePhotosToFolder(
        uniquePhotos: List<ScannedFile>,
        destinationTreeUri: Uri,
    ): Int = withContext(Dispatchers.IO) {
        val destRoot = DocumentFile.fromTreeUri(context, destinationTreeUri) ?: return@withContext 0
        val targetFolder = destRoot.findFile(GATHERED_PHOTOS_FOLDER_NAME)?.takeIf { it.isDirectory }
            ?: destRoot.createDirectory(GATHERED_PHOTOS_FOLDER_NAME)
            ?: return@withContext 0

        var copiedCount = 0
        for (photo in uniquePhotos) {
            val srcUri = runCatching { Uri.parse(photo.uriString) }.getOrNull() ?: continue
            // Skip if file with same name & size already exists in destination
            val existing = targetFolder.findFile(photo.name)
            if (existing != null && existing.length() == photo.sizeBytes) continue

            val newName = uniqueFileName(targetFolder, photo.name)
            val destDoc = targetFolder.createFile(photo.mimeType.ifBlank { "image/jpeg" }, newName) ?: continue
            val ok = runCatching {
                resolver.openInputStream(srcUri)?.use { input ->
                    resolver.openOutputStream(destDoc.uri)?.use { output ->
                        input.copyTo(output)
                    }
                } != null
            }.getOrDefault(false)
            if (ok) copiedCount++
        }
        copiedCount
    }

    /**
     * Organizes loose documents into clean category subfolders inside the destination tree.
     */
    suspend fun straightenDocsToFolder(
        docs: List<ScannedFile>,
        destinationTreeUri: Uri,
    ): Int = withContext(Dispatchers.IO) {
        val destRoot = DocumentFile.fromTreeUri(context, destinationTreeUri) ?: return@withContext 0
        val sortedRoot = destRoot.findFile(SORTED_DOCS_FOLDER_NAME)?.takeIf { it.isDirectory }
            ?: destRoot.createDirectory(SORTED_DOCS_FOLDER_NAME)
            ?: return@withContext 0

        val categoryCache = mutableMapOf<DocCategory, DocumentFile>()
        var sortedCount = 0
        for (doc in docs) {
            val category = doc.docCategory ?: DocCategory.OTHER
            val categoryDir = categoryCache.getOrPut(category) {
                sortedRoot.findFile(category.folderName)?.takeIf { it.isDirectory }
                    ?: sortedRoot.createDirectory(category.folderName)
                    ?: sortedRoot
            }
            val srcUri = runCatching { Uri.parse(doc.uriString) }.getOrNull() ?: continue
            val existing = categoryDir.findFile(doc.name)
            if (existing != null && existing.length() == doc.sizeBytes) continue

            val newName = uniqueFileName(categoryDir, doc.name)
            val targetDoc = categoryDir.createFile(doc.mimeType.ifBlank { "application/octet-stream" }, newName)
                ?: continue
            val ok = runCatching {
                resolver.openInputStream(srcUri)?.use { input ->
                    resolver.openOutputStream(targetDoc.uri)?.use { output ->
                        input.copyTo(output)
                    }
                } != null
            }.getOrDefault(false)
            if (ok) sortedCount++
        }
        sortedCount
    }

    private fun uniqueFileName(folder: DocumentFile, desiredName: String): String {
        if (folder.findFile(desiredName) == null) return desiredName
        val dot = desiredName.lastIndexOf('.')
        val stem = if (dot > 0) desiredName.substring(0, dot) else desiredName
        val ext = if (dot > 0) desiredName.substring(dot) else ""
        var counter = 2
        while (counter < 200) {
            val candidate = "$stem ($counter)$ext"
            if (folder.findFile(candidate) == null) return candidate
            counter++
        }
        return "${stem}_${System.currentTimeMillis()}$ext"
    }

    private fun guessMimeType(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic", "heif" -> "image/heic"
            "pdf" -> "application/pdf"
            "txt", "md" -> "text/plain"
            "csv" -> "text/csv"
            "zip" -> "application/zip"
            else -> "application/octet-stream"
        }
    }

    companion object {
        const val SORTED_DOCS_FOLDER_NAME = "TidySweep Sorted Docs"
        const val GATHERED_PHOTOS_FOLDER_NAME = "TidySweep Unique Photos"
    }
}
