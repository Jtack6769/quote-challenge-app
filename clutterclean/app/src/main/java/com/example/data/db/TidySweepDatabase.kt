package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [
        WatchedFolderEntity::class,
        SweepHistoryEntity::class,
        TidyBinItemEntity::class,
        IgnoredGroupEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TidySweepDatabase : RoomDatabase() {
    abstract fun tidyDao(): TidyDao

    companion object {
        @Volatile
        private var instance: TidySweepDatabase? = null

        fun getInstance(context: Context): TidySweepDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TidySweepDatabase::class.java,
                    "tidysweep.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}

class TidyLocalRepository(private val dao: TidyDao) {
    val watchedFolders: Flow<List<WatchedFolderEntity>> = dao.observeWatchedFolders()
    val sweepHistory: Flow<List<SweepHistoryEntity>> = dao.observeSweepHistory()
    val tidyBinItems: Flow<List<TidyBinItemEntity>> = dao.observeTidyBinItems()
    val ignoredGroupKeys: Flow<List<String>> = dao.observeIgnoredGroupKeys()

    suspend fun getWatchedFoldersOnce(): List<WatchedFolderEntity> = dao.getWatchedFoldersOnce()
    suspend fun upsertFolder(folder: WatchedFolderEntity) = dao.upsertFolder(folder)
    suspend fun updateFolderStats(uri: String, scannedAt: Long, count: Int) =
        dao.updateFolderStats(uri, scannedAt, count)
    suspend fun deleteFolder(uri: String) = dao.deleteFolder(uri)

    suspend fun recordSweep(entry: SweepHistoryEntity) = dao.insertSweepHistory(entry)
    suspend fun clearHistory() = dao.clearSweepHistory()

    suspend fun getTidyBinOnce(): List<TidyBinItemEntity> = dao.getTidyBinItemsOnce()
    suspend fun addToTidyBin(item: TidyBinItemEntity) = dao.insertTidyBinItem(item)
    suspend fun removeFromTidyBin(id: String) = dao.deleteTidyBinItem(id)
    suspend fun clearTidyBin() = dao.clearTidyBin()

    suspend fun getIgnoredGroupKeysOnce(): Set<String> = dao.getIgnoredGroupKeysOnce().toSet()
    suspend fun ignoreGroup(groupKey: String) = dao.ignoreGroup(IgnoredGroupEntity(groupKey))
    suspend fun resetIgnoredGroups() = dao.clearIgnoredGroups()
}
