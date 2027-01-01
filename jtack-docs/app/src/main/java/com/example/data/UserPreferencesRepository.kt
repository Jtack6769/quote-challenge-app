package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ReaderFontScale
import com.example.model.ThemeMode
import com.example.model.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.techDocsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tech_docs_prefs",
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val BOOKMARKS = stringSetPreferencesKey("bookmarks")
        val COMPLETED = stringSetPreferencesKey("completed")
        val PROGRESS_MAP = stringPreferencesKey("progress_map")
        val LAST_READ_DOC_ID = stringPreferencesKey("last_read_doc_id")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val READER_FONT_SCALE = stringPreferencesKey("reader_font_scale")
        val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }

    val userPrefsFlow: Flow<UserPrefs> = context.techDocsDataStore.data.map { prefs ->
        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        val fontScale = prefs[Keys.READER_FONT_SCALE]
            ?.let { runCatching { ReaderFontScale.valueOf(it) }.getOrNull() }
            ?: ReaderFontScale.DEFAULT

        UserPrefs(
            bookmarkedIds = prefs[Keys.BOOKMARKS] ?: emptySet(),
            completedIds = prefs[Keys.COMPLETED] ?: emptySet(),
            progressByDocId = decodeProgressMap(prefs[Keys.PROGRESS_MAP].orEmpty()),
            lastReadDocId = prefs[Keys.LAST_READ_DOC_ID]?.takeIf { it.isNotBlank() },
            recentSearches = prefs[Keys.RECENT_SEARCHES]
                ?.split(SEARCH_DELIMITER)
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList(),
            themeMode = themeMode,
            readerFontScale = fontScale,
            showLineNumbers = prefs[Keys.SHOW_LINE_NUMBERS] ?: true,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
        )
    }

    suspend fun toggleBookmark(docId: String) {
        context.techDocsDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(docId)) {
                current.remove(docId)
            }
            prefs[Keys.BOOKMARKS] = current
        }
    }

    suspend fun toggleCompleted(docId: String) {
        context.techDocsDataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED]?.toMutableSet() ?: mutableSetOf()
            val added = current.add(docId)
            if (!added) {
                current.remove(docId)
            }
            prefs[Keys.COMPLETED] = current
            if (added) {
                val map = decodeProgressMap(prefs[Keys.PROGRESS_MAP].orEmpty()).toMutableMap()
                map[docId] = 1f
                prefs[Keys.PROGRESS_MAP] = encodeProgressMap(map)
            }
        }
    }

    suspend fun updateReadingProgress(docId: String, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        context.techDocsDataStore.edit { prefs ->
            val map = decodeProgressMap(prefs[Keys.PROGRESS_MAP].orEmpty()).toMutableMap()
            val existing = map[docId] ?: 0f
            if (clamped > existing) {
                map[docId] = clamped
                prefs[Keys.PROGRESS_MAP] = encodeProgressMap(map)
            }
            prefs[Keys.LAST_READ_DOC_ID] = docId
        }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        context.techDocsDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                ?.split(SEARCH_DELIMITER)
                ?.filter { it.isNotBlank() && !it.equals(trimmed, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(trimmed) + current).take(MAX_RECENT_SEARCHES)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString(SEARCH_DELIMITER)
        }
    }

    suspend fun clearRecentSearches() {
        context.techDocsDataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.techDocsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setReaderFontScale(scale: ReaderFontScale) {
        context.techDocsDataStore.edit { prefs ->
            prefs[Keys.READER_FONT_SCALE] = scale.name
        }
    }

    suspend fun setShowLineNumbers(show: Boolean) {
        context.techDocsDataStore.edit { prefs ->
            prefs[Keys.SHOW_LINE_NUMBERS] = show
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.techDocsDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun resetHistory() {
        context.techDocsDataStore.edit { prefs ->
            prefs.remove(Keys.COMPLETED)
            prefs.remove(Keys.PROGRESS_MAP)
            prefs.remove(Keys.LAST_READ_DOC_ID)
            prefs.remove(Keys.RECENT_SEARCHES)
        }
    }

    private fun decodeProgressMap(raw: String): Map<String, Float> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val value = parts[1].toFloatOrNull()
                if (value != null) parts[0] to value.coerceIn(0f, 1f) else null
            } else {
                null
            }
        }.toMap()
    }

    private fun encodeProgressMap(map: Map<String, Float>): String {
        return map.entries.joinToString(";") { (id, progress) ->
            "$id=${"%.2f".format(java.util.Locale.US, progress)}"
        }
    }

    private companion object {
        const val SEARCH_DELIMITER = "\u001F"
        const val MAX_RECENT_SEARCHES = 6
    }
}
