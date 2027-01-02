package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watched_folders")
data class WatchedFolderEntity(
    @PrimaryKey val treeUriString: String,
    val displayName: String,
    val addedAtMillis: Long = System.currentTimeMillis(),
    val lastScannedAtMillis: Long = 0L,
    val lastFileCount: Int = 0,
)

@Entity(tableName = "sweep_history")
data class SweepHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val triggerType: String, // "Manual", "Nightly", "Charging", "Quick Check"
    val filesScanned: Int,
    val duplicatesFound: Int,
    val extrasCleaned: Int,
    val docsFound: Int,
    val docsSorted: Int,
    val trashFound: Int,
    val bytesReclaimed: Long,
)

@Entity(tableName = "tidy_bin_items")
data class TidyBinItemEntity(
    @PrimaryKey val id: String,
    val originalUriString: String,
    val binFilePath: String, // Local reversible copy inside app filesDir/tidy_bin
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val originalFolderLabel: String,
    val originalTreeUriString: String,
    val trashedAtMillis: Long,
)

@Entity(tableName = "ignored_duplicate_groups")
data class IgnoredGroupEntity(
    @PrimaryKey val groupKey: String,
    val ignoredAtMillis: Long = System.currentTimeMillis(),
)
