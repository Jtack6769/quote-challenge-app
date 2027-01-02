package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TidyDao {
    // Watched Folders
    @Query("SELECT * FROM watched_folders ORDER BY addedAtMillis ASC")
    fun observeWatchedFolders(): Flow<List<WatchedFolderEntity>>

    @Query("SELECT * FROM watched_folders ORDER BY addedAtMillis ASC")
    suspend fun getWatchedFoldersOnce(): List<WatchedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: WatchedFolderEntity)

    @Query("UPDATE watched_folders SET lastScannedAtMillis = :scannedAt, lastFileCount = :count WHERE treeUriString = :uri")
    suspend fun updateFolderStats(uri: String, scannedAt: Long, count: Int)

    @Query("DELETE FROM watched_folders WHERE treeUriString = :uri")
    suspend fun deleteFolder(uri: String)

    // Sweep History
    @Query("SELECT * FROM sweep_history ORDER BY timestampMillis DESC LIMIT 30")
    fun observeSweepHistory(): Flow<List<SweepHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSweepHistory(entry: SweepHistoryEntity)

    @Query("DELETE FROM sweep_history")
    suspend fun clearSweepHistory()

    // Tidy Bin (Reversible)
    @Query("SELECT * FROM tidy_bin_items ORDER BY trashedAtMillis ASC")
    fun observeTidyBinItems(): Flow<List<TidyBinItemEntity>>

    @Query("SELECT * FROM tidy_bin_items ORDER BY trashedAtMillis ASC")
    suspend fun getTidyBinItemsOnce(): List<TidyBinItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTidyBinItem(item: TidyBinItemEntity)

    @Query("DELETE FROM tidy_bin_items WHERE id = :id")
    suspend fun deleteTidyBinItem(id: String)

    @Query("DELETE FROM tidy_bin_items")
    suspend fun clearTidyBin()

    // Ignored Duplicate Groups
    @Query("SELECT groupKey FROM ignored_duplicate_groups")
    fun observeIgnoredGroupKeys(): Flow<List<String>>

    @Query("SELECT groupKey FROM ignored_duplicate_groups")
    suspend fun getIgnoredGroupKeysOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun ignoreGroup(entity: IgnoredGroupEntity)

    @Query("DELETE FROM ignored_duplicate_groups")
    suspend fun clearIgnoredGroups()
}
