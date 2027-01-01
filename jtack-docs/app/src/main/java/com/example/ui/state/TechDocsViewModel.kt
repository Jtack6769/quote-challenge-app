package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocCatalog
import com.example.data.ReferenceCatalog
import com.example.data.UserPreferencesRepository
import com.example.model.DocCategory
import com.example.model.ReaderFontScale
import com.example.model.ReferenceEntry
import com.example.model.ReferenceGroup
import com.example.model.TechDoc
import com.example.model.ThemeMode
import com.example.model.UserPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TechDocsUiState(
    val allDocs: List<TechDoc> = DocCatalog.allGuides,
    val filteredDocs: List<TechDoc> = DocCatalog.allGuides,
    val selectedCategory: DocCategory = DocCategory.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedRefGroup: ReferenceGroup = ReferenceGroup.HTTP,
    val refSearchQuery: String = "",
    val filteredReferences: List<ReferenceEntry> = ReferenceCatalog.entries.filter {
        it.group == ReferenceGroup.HTTP
    },
    val prefs: UserPrefs = UserPrefs(),
) {
    val lastReadDoc: TechDoc?
        get() = prefs.lastReadDocId?.let { id -> allDocs.firstOrNull { it.id == id } }

    val bookmarkedDocs: List<TechDoc>
        get() = allDocs.filter { it.id in prefs.bookmarkedIds }

    val completedDocs: List<TechDoc>
        get() = allDocs.filter { it.id in prefs.completedIds }
}

private data class FilterState(
    val category: DocCategory = DocCategory.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val refGroup: ReferenceGroup = ReferenceGroup.HTTP,
    val refQuery: String = "",
)

class TechDocsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = UserPreferencesRepository(application.applicationContext)

    private val filters = MutableStateFlow(FilterState())

    val uiState: StateFlow<TechDocsUiState> = combine(
        prefsRepo.userPrefsFlow,
        filters,
    ) { prefs, filter ->
        val filteredDocs = filterDocs(
            docs = DocCatalog.allGuides,
            category = filter.category,
            query = filter.searchQuery,
        )
        val filteredRefs = filterReferences(
            entries = ReferenceCatalog.entries,
            group = filter.refGroup,
            query = filter.refQuery,
        )

        TechDocsUiState(
            allDocs = DocCatalog.allGuides,
            filteredDocs = filteredDocs,
            selectedCategory = filter.category,
            searchQuery = filter.searchQuery,
            isSearchActive = filter.isSearchActive,
            selectedRefGroup = filter.refGroup,
            refSearchQuery = filter.refQuery,
            filteredReferences = filteredRefs,
            prefs = prefs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TechDocsUiState(),
    )

    fun selectCategory(category: DocCategory) {
        filters.value = filters.value.copy(category = category)
    }

    fun setSearchActive(active: Boolean) {
        filters.value = filters.value.copy(
            isSearchActive = active,
            searchQuery = if (active) filters.value.searchQuery else "",
        )
    }

    fun updateSearchQuery(query: String) {
        filters.value = filters.value.copy(searchQuery = query)
    }

    fun submitSearch(query: String) {
        filters.value = filters.value.copy(searchQuery = query, isSearchActive = true)
        viewModelScope.launch { prefsRepo.addRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { prefsRepo.clearRecentSearches() }
    }

    fun selectReferenceGroup(group: ReferenceGroup) {
        filters.value = filters.value.copy(refGroup = group)
    }

    fun updateReferenceQuery(query: String) {
        filters.value = filters.value.copy(refQuery = query)
    }

    fun toggleBookmark(docId: String) {
        viewModelScope.launch { prefsRepo.toggleBookmark(docId) }
    }

    fun toggleCompleted(docId: String) {
        viewModelScope.launch { prefsRepo.toggleCompleted(docId) }
    }

    fun updateReadingProgress(docId: String, progress: Float) {
        viewModelScope.launch { prefsRepo.updateReadingProgress(docId, progress) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setReaderFontScale(scale: ReaderFontScale) {
        viewModelScope.launch { prefsRepo.setReaderFontScale(scale) }
    }

    fun setShowLineNumbers(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowLineNumbers(show) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    }

    fun resetHistory() {
        viewModelScope.launch { prefsRepo.resetHistory() }
    }

    private fun filterDocs(
        docs: List<TechDoc>,
        category: DocCategory,
        query: String,
    ): List<TechDoc> {
        val q = query.trim().lowercase()
        return docs.filter { doc ->
            val matchesCategory = category == DocCategory.ALL || doc.category == category
            if (!matchesCategory) return@filter false
            if (q.isEmpty()) return@filter true

            doc.title.lowercase().contains(q) ||
                doc.summary.lowercase().contains(q) ||
                doc.category.label.lowercase().contains(q) ||
                doc.tags.any { it.lowercase().contains(q) } ||
                doc.sections.any { section ->
                    section.title.lowercase().contains(q) ||
                        section.blocks.any { block ->
                            when (block) {
                                is com.example.model.DocBlock.Paragraph -> block.text.lowercase().contains(q)
                                is com.example.model.DocBlock.Code -> block.code.lowercase().contains(q)
                                is com.example.model.DocBlock.Callout -> {
                                    block.title.lowercase().contains(q) || block.body.lowercase().contains(q)
                                }
                                is com.example.model.DocBlock.SpecTable -> {
                                    block.rows.any { (k, v) ->
                                        k.lowercase().contains(q) || v.lowercase().contains(q)
                                    }
                                }
                                is com.example.model.DocBlock.Checklist -> {
                                    block.items.any { it.lowercase().contains(q) }
                                }
                            }
                        }
                }
        }
    }

    private fun filterReferences(
        entries: List<ReferenceEntry>,
        group: ReferenceGroup,
        query: String,
    ): List<ReferenceEntry> {
        val q = query.trim().lowercase()
        return entries.filter { entry ->
            val matchesGroup = q.isNotEmpty() || entry.group == group
            if (!matchesGroup) return@filter false
            if (q.isEmpty()) return@filter true
            entry.token.lowercase().contains(q) ||
                entry.title.lowercase().contains(q) ||
                entry.description.lowercase().contains(q) ||
                entry.group.label.lowercase().contains(q) ||
                (entry.example?.lowercase()?.contains(q) == true)
        }
    }
}
