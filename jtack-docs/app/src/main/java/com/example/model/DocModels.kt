package com.example.model

import androidx.compose.runtime.Immutable

enum class DocCategory(val label: String) {
    ALL("All"),
    KOTLIN("Kotlin"),
    COMPOSE("Compose"),
    ARCHITECTURE("Architecture"),
    NETWORKING("HTTP & API"),
    GIT("Git & CLI"),
}

enum class DocDifficulty(val label: String) {
    FOUNDATION("Foundation"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced"),
}

enum class CalloutType(val label: String) {
    NOTE("NOTE"),
    TIP("BEST PRACTICE"),
    WARNING("GOTCHA"),
}

enum class ReferenceGroup(val label: String) {
    HTTP("HTTP Status"),
    GIT("Git Commands"),
    COMPOSE("Compose UI"),
    COROUTINES("Coroutines"),
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ReaderFontScale(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.90f),
    DEFAULT("Default", 1.0f),
    LARGE("Large", 1.15f),
}

sealed interface DocBlock {
    data class Paragraph(val text: String) : DocBlock

    data class Code(
        val language: String,
        val code: String,
        val caption: String? = null,
    ) : DocBlock

    data class Callout(
        val type: CalloutType,
        val title: String,
        val body: String,
    ) : DocBlock

    data class SpecTable(
        val keyHeader: String,
        val valueHeader: String,
        val rows: List<Pair<String, String>>,
    ) : DocBlock

    data class Checklist(
        val title: String,
        val items: List<String>,
    ) : DocBlock
}

@Immutable
data class DocSection(
    val id: String,
    val title: String,
    val blocks: List<DocBlock>,
)

@Immutable
data class TechDoc(
    val id: String,
    val title: String,
    val summary: String,
    val category: DocCategory,
    val difficulty: DocDifficulty,
    val readTimeMinutes: Int,
    val versionTag: String,
    val lastUpdated: String,
    val tags: List<String>,
    val featured: Boolean = false,
    val sections: List<DocSection>,
)

@Immutable
data class ReferenceEntry(
    val id: String,
    val group: ReferenceGroup,
    val token: String,
    val title: String,
    val description: String,
    val example: String? = null,
    val badge: String? = null,
)

@Immutable
data class UserPrefs(
    val bookmarkedIds: Set<String> = emptySet(),
    val completedIds: Set<String> = emptySet(),
    val progressByDocId: Map<String, Float> = emptyMap(),
    val lastReadDocId: String? = null,
    val recentSearches: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val readerFontScale: ReaderFontScale = ReaderFontScale.DEFAULT,
    val showLineNumbers: Boolean = true,
    val dynamicColor: Boolean = false,
)
