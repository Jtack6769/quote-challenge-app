package com.example.data.scanner

import android.net.Uri
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {
    private val oneDecimal = DecimalFormat("0.#")
    private val shortDateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> "${oneDecimal.format(bytes / gb)} GB"
            bytes >= mb -> "${oneDecimal.format(bytes / mb)} MB"
            bytes >= kb -> "${oneDecimal.format(bytes / kb)} KB"
            else -> "$bytes B"
        }
    }

    fun formatHour(hour24: Int): String {
        val h = hour24.coerceIn(0, 23)
        return when {
            h == 0 -> "12:00 AM"
            h < 12 -> "$h:00 AM"
            h == 12 -> "12:00 PM"
            else -> "${h - 12}:00 PM"
        }
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Never"
        return shortDateFormat.format(Date(millis))
    }

    fun formatRelativeAge(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (millis <= 0L) return "Unknown"
        val diff = (nowMillis - millis).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "1 day old"
            else -> "$days days old"
        }
    }

    fun ageInDays(millis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        if (millis <= 0L) return 0
        val diff = (nowMillis - millis).coerceAtLeast(0L)
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }

    fun readableFolderName(treeUri: Uri): String {
        val last = treeUri.lastPathSegment ?: return "Folder"
        // e.g. "primary:DCIM/Camera" -> "DCIM/Camera"
        val cleaned = last.substringAfter(':', last)
            .trim('/')
            .ifBlank { "Phone Folder" }
        // Cloud/encoded providers give unreadable ids; show something friendly instead
        if (cleaned.contains("encoded=") || cleaned.contains(";")) return "Picked Folder"
        return cleaned
    }
}
