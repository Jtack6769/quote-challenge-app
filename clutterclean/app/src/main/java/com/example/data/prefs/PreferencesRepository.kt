package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.ScheduleMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tidyDataStore: DataStore<Preferences> by preferencesDataStore(name = "tidysweep_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SCHEDULE_MODE = stringPreferencesKey("schedule_mode")
        val NIGHTLY_HOUR = intPreferencesKey("nightly_hour")
        val TRASH_MAX_AGE_DAYS = intPreferencesKey("trash_max_age_days")
        val REMIND_ON_STALE_TRASH = booleanPreferencesKey("remind_on_stale_trash")
        val SAFE_BIN_BY_DEFAULT = booleanPreferencesKey("safe_bin_by_default")
        val INCLUDE_SUBFOLDERS = booleanPreferencesKey("include_subfolders")
        val DETECT_COPY_NAMES = booleanPreferencesKey("detect_copy_names")
        val NOTIFY_AFTER_SWEEP = booleanPreferencesKey("notify_after_sweep")
        val LAST_SCHEDULED_RUN = longPreferencesKey("last_scheduled_run")
    }

    val preferences: Flow<AppPreferences> = context.tidyDataStore.data.map { prefs ->
        val modeName = prefs[Keys.SCHEDULE_MODE] ?: ScheduleMode.MANUAL.name
        val mode = runCatching { ScheduleMode.valueOf(modeName) }.getOrDefault(ScheduleMode.MANUAL)
        AppPreferences(
            scheduleMode = mode,
            nightlyHour = prefs[Keys.NIGHTLY_HOUR] ?: 2,
            trashMaxAgeDays = prefs[Keys.TRASH_MAX_AGE_DAYS] ?: 14,
            remindOnStaleTrash = prefs[Keys.REMIND_ON_STALE_TRASH] ?: true,
            safeBinByDefault = prefs[Keys.SAFE_BIN_BY_DEFAULT] ?: true,
            includeSubfolders = prefs[Keys.INCLUDE_SUBFOLDERS] ?: true,
            detectCopyNames = prefs[Keys.DETECT_COPY_NAMES] ?: true,
            notifyAfterSweep = prefs[Keys.NOTIFY_AFTER_SWEEP] ?: true,
            lastScheduledRunMillis = prefs[Keys.LAST_SCHEDULED_RUN] ?: 0L,
        )
    }

    suspend fun getOnce(): AppPreferences = preferences.first()

    suspend fun setScheduleMode(mode: ScheduleMode) {
        context.tidyDataStore.edit { it[Keys.SCHEDULE_MODE] = mode.name }
    }

    suspend fun setNightlyHour(hour: Int) {
        context.tidyDataStore.edit { it[Keys.NIGHTLY_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setTrashMaxAgeDays(days: Int) {
        context.tidyDataStore.edit { it[Keys.TRASH_MAX_AGE_DAYS] = days.coerceIn(1, 180) }
    }

    suspend fun setRemindOnStaleTrash(enabled: Boolean) {
        context.tidyDataStore.edit { it[Keys.REMIND_ON_STALE_TRASH] = enabled }
    }

    suspend fun setSafeBinByDefault(enabled: Boolean) {
        context.tidyDataStore.edit { it[Keys.SAFE_BIN_BY_DEFAULT] = enabled }
    }

    suspend fun setIncludeSubfolders(enabled: Boolean) {
        context.tidyDataStore.edit { it[Keys.INCLUDE_SUBFOLDERS] = enabled }
    }

    suspend fun setDetectCopyNames(enabled: Boolean) {
        context.tidyDataStore.edit { it[Keys.DETECT_COPY_NAMES] = enabled }
    }

    suspend fun setNotifyAfterSweep(enabled: Boolean) {
        context.tidyDataStore.edit { it[Keys.NOTIFY_AFTER_SWEEP] = enabled }
    }

    suspend fun recordLastScheduledRun(timestampMillis: Long) {
        context.tidyDataStore.edit { it[Keys.LAST_SCHEDULED_RUN] = timestampMillis }
    }
}
