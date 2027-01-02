package com.example

import com.example.data.model.DocCategory
import com.example.data.model.DuplicateMatchType
import com.example.data.model.FileKind
import com.example.data.model.ScannedFile
import com.example.data.scanner.DeduplicationEngine
import com.example.data.scanner.FormatUtils
import com.example.data.worker.SweepScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TidySweepLogicTest {

    private fun sampleFile(
        uri: String,
        name: String,
        size: Long = 1024L,
        modified: Long = 1000L,
        sha256: String? = null,
        width: Int = 1000,
        height: Int = 1000,
        kind: FileKind = FileKind.IMAGE,
        docCategory: DocCategory? = null,
    ) = ScannedFile(
        uriString = uri,
        name = name,
        mimeType = if (kind == FileKind.IMAGE) "image/jpeg" else "application/pdf",
        sizeBytes = size,
        lastModifiedMillis = modified,
        folderLabel = "Camera",
        relativePath = "DCIM/Camera/$name",
        treeUriString = "content://tree/dcim",
        kind = kind,
        docCategory = docCategory,
        sha256 = sha256,
        widthPx = width,
        heightPx = height,
    )

    @Test
    fun classifyFile_identifiesImagesDocsAndTrash() {
        val img = DeduplicationEngine.classifyFile("sunset.JPG", "image/jpeg", "DCIM/sunset.JPG")
        assertEquals(FileKind.IMAGE, img.first)

        val pdf = DeduplicationEngine.classifyFile("invoice.pdf", "application/pdf", "Download/invoice.pdf")
        assertEquals(FileKind.DOCUMENT, pdf.first)
        assertEquals(DocCategory.PDF, pdf.second)

        val sheet = DeduplicationEngine.classifyFile("budget.xlsx", "application/octet-stream", "Docs/budget.xlsx")
        assertEquals(DocCategory.SPREADSHEET, sheet.second)

        val trashed = DeduplicationEngine.classifyFile(".trashed-123-photo.jpg", "image/jpeg", "DCIM/.trashed-123-photo.jpg")
        assertEquals(FileKind.TRASH_OR_TEMP, trashed.first)

        val tmp = DeduplicationEngine.classifyFile("partial.tmp", "application/octet-stream", "Download/partial.tmp")
        assertEquals(FileKind.TRASH_OR_TEMP, tmp.first)
    }

    @Test
    fun normalizedBaseName_stripsCopyMarkers() {
        assertEquals("img_1234.jpg", DeduplicationEngine.normalizedBaseName("IMG_1234 (1).jpg"))
        assertEquals("vacation.png", DeduplicationEngine.normalizedBaseName("Vacation_copy.png"))
        assertEquals("beach.jpg", DeduplicationEngine.normalizedBaseName("beach - copy 2.jpg"))
        assertTrue(DeduplicationEngine.isLikelyCopyName("photo (2).jpg"))
        assertFalse(DeduplicationEngine.isLikelyCopyName("photo.jpg"))
    }

    @Test
    fun buildSummary_groupsExactDuplicatesAndKeepsOriginal() {
        val original = sampleFile("u1", "IMG_1001.jpg", size = 5000L, modified = 100L, sha256 = "abc123")
        val copy = sampleFile("u2", "IMG_1001 (1).jpg", size = 5000L, modified = 200L, sha256 = "abc123")
        val unique = sampleFile("u3", "IMG_2002.jpg", size = 7000L, modified = 300L, sha256 = "xyz789")
        val doc = sampleFile("u4", "notes.pdf", size = 2048L, kind = FileKind.DOCUMENT, docCategory = DocCategory.PDF)

        val summary = DeduplicationEngine.buildSummary(
            files = listOf(copy, original, unique, doc),
            ignoredGroupKeys = emptySet(),
            detectCopyNames = true,
        )

        assertEquals(1, summary.duplicateGroups.size)
        val group = summary.duplicateGroups.first()
        assertEquals(DuplicateMatchType.EXACT_HASH, group.matchType)
        assertEquals("u1", group.keepUriString)
        assertEquals(1, group.extras.size)
        assertEquals("u2", group.extras.first().uriString)
        assertEquals(5000L, summary.duplicateExtraBytes)
        assertEquals(2, summary.uniquePhotos.size) // original + unique
        assertEquals(1, summary.looseDocs.size)
    }

    @Test
    fun buildSummary_respectsIgnoredGroupKeys() {
        val a = sampleFile("u1", "photo.jpg", size = 1000L, sha256 = "same")
        val b = sampleFile("u2", "photo_copy.jpg", size = 1000L, sha256 = "same")
        val summary = DeduplicationEngine.buildSummary(
            files = listOf(a, b),
            ignoredGroupKeys = setOf("hash:same"),
            detectCopyNames = true,
        )
        assertTrue(summary.duplicateGroups.isEmpty())
    }

    @Test
    fun formatUtils_formatsSizesAndHours() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("1.5 KB", FormatUtils.formatBytes(1536L))
        assertEquals("2 MB", FormatUtils.formatBytes(2L * 1024L * 1024L))
        assertEquals("12:00 AM", FormatUtils.formatHour(0))
        assertEquals("2:00 AM", FormatUtils.formatHour(2))
        assertEquals("11:00 PM", FormatUtils.formatHour(23))
    }

    @Test
    fun minutesUntilNextHour_calculatesFutureDelay() {
        val cal = Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 1, 23, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val minutes = SweepScheduler.minutesUntilNextHour(2, cal.timeInMillis)
        assertEquals(180L, minutes)
    }
}
