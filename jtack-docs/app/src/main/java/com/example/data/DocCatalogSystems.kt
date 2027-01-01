package com.example.data

import com.example.model.CalloutType
import com.example.model.DocBlock
import com.example.model.DocCategory
import com.example.model.DocDifficulty
import com.example.model.DocSection
import com.example.model.TechDoc

object DocCatalogSystems {
    val guides: List<TechDoc> = listOf(
        TechDoc(
            id = "clean-mvvm-architecture",
            title = "MVVM & Offline-First Architecture",
            summary = "Structure Android apps with clear UI, ViewModel, and Repository boundaries using a single source of truth.",
            category = DocCategory.ARCHITECTURE,
            difficulty = DocDifficulty.INTERMEDIATE,
            readTimeMinutes = 9,
            versionTag = "Guide 2026",
            lastUpdated = "Dec 2026",
            tags = listOf("architecture", "mvvm", "repository", "offline", "datastore"),
            featured = true,
            sections = listOf(
                DocSection(
                    id = "layers",
                    title = "1. Three Focused Layers",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Good architecture minimizes the blast radius of change. Keep Compose screens strictly focused on rendering state, ViewModels focused on combining flows into screen snapshots, and Repositories responsible for persistence and networking."
                        ),
                        DocBlock.SpecTable(
                            keyHeader = "Layer",
                            valueHeader = "Responsibility",
                            rows = listOf(
                                "UI (Compose)" to "Renders immutable state; forwards taps and text input upward.",
                                "ViewModel" to "Holds screen logic, filters, and `StateFlow` exposed to UI.",
                                "Repository" to "Single source of truth over DataStore, Room, or remote APIs.",
                                "Model" to "Pure Kotlin `@Immutable` data classes and sealed contracts.",
                            ),
                        ),
                    ),
                ),
                DocSection(
                    id = "unidirectional-flow",
                    title = "2. Single Source of Truth",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "When mutating a bookmark or theme preference, write directly to DataStore and let the UI update automatically from the observed `Flow`. Avoid duplicating mutable copies inside ViewModel fields."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Reactive combine inside ViewModel",
                            code = """
val uiState: StateFlow<HomeUiState> = combine(
    userPrefsRepo.userPrefsFlow,
    selectedCategory,
    searchQuery,
) { prefs, category, query ->
    HomeUiState(
        docs = filterDocs(allDocs, category, query),
        bookmarkedIds = prefs.bookmarkedIds,
        selectedCategory = category,
        query = query,
    )
}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
""".trimIndent(),
                        ),
                    ),
                ),
            ),
        ),
        TechDoc(
            id = "http-rest-design",
            title = "REST API Design & HTTP Semantics",
            summary = "Practical conventions for resource naming, idempotent mutations, pagination, caching headers, and structured error envelopes.",
            category = DocCategory.NETWORKING,
            difficulty = DocDifficulty.FOUNDATION,
            readTimeMinutes = 7,
            versionTag = "HTTP/2 + RFC 9110",
            lastUpdated = "Nov 2026",
            tags = listOf("http", "rest", "api", "caching", "etag", "status"),
            sections = listOf(
                DocSection(
                    id = "methods-idempotency",
                    title = "1. Safe & Idempotent Verbs",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Respecting HTTP verb semantics allows mobile clients and CDNs to retry transient network failures safely without duplicating side effects."
                        ),
                        DocBlock.SpecTable(
                            keyHeader = "Method",
                            valueHeader = "Idempotent & Purpose",
                            rows = listOf(
                                "GET" to "Yes (Safe) — Retrieve a resource representation.",
                                "PUT" to "Yes — Replace the target resource completely.",
                                "DELETE" to "Yes — Remove a resource; repeat calls stay removed.",
                                "POST" to "No — Create resources or trigger non-idempotent actions.",
                                "PATCH" to "Conditional — Apply a partial modification.",
                            ),
                        ),
                    ),
                ),
                DocSection(
                    id = "conditional-caching",
                    title = "2. Save Bandwidth with ETag",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Include an `ETag` validator on GET responses. On subsequent syncs the client sends `If-None-Match`, letting the server reply with an empty `304 Not Modified`."
                        ),
                        DocBlock.Code(
                            language = "http",
                            caption = "Conditional revalidation exchange",
                            code = """
GET /v1/guides/kotlin-flow HTTP/1.1
Host: api.docs.example
If-None-Match: "v12-9a8f31c"

HTTP/1.1 304 Not Modified
Cache-Control: max-age=300, must-revalidate
ETag: "v12-9a8f31c"
""".trimIndent(),
                        ),
                        DocBlock.Callout(
                            type = CalloutType.TIP,
                            title = "Use Problem Details (RFC 9457)",
                            body = "Return machine-readable JSON errors with `type`, `title`, `status`, and `detail` fields so client apps can map failures cleanly without parsing free-form prose."
                        ),
                    ),
                ),
            ),
        ),
        TechDoc(
            id = "git-workflows-rebase",
            title = "Clean Git History & Safe Recovery",
            summary = "Master interactive rebase, bisect, stash worktrees, and recovery via reflog so you never lose local commits.",
            category = DocCategory.GIT,
            difficulty = DocDifficulty.INTERMEDIATE,
            readTimeMinutes = 6,
            versionTag = "Git 2.48",
            lastUpdated = "Dec 2026",
            tags = listOf("git", "rebase", "reflog", "bisect", "cli"),
            sections = listOf(
                DocSection(
                    id = "linear-history",
                    title = "1. Rebase Before Review",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Keep feature branches linear and concise by rebasing onto `main` and pushing with `--force-with-lease` instead of blind `--force`."
                        ),
                        DocBlock.Code(
                            language = "bash",
                            caption = "Update branch safely without clobbering teammates",
                            code = """
git fetch origin
git rebase origin/main
git push --force-with-lease origin feat/reader-theme
""".trimIndent(),
                        ),
                        DocBlock.Callout(
                            type = CalloutType.WARNING,
                            title = "Never Rebase Shared Main",
                            body = "Only rewrite commits on personal or feature branches. Rebasing shared branches breaks commit SHAs for everyone else."
                        ),
                    ),
                ),
                DocSection(
                    id = "reflog-recovery",
                    title = "2. Undo Almost Anything with Reflog",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Even after an accidental `reset --hard`, Git retains unreferenced commits for weeks in the local reflog."
                        ),
                        DocBlock.Code(
                            language = "bash",
                            caption = "Inspect HEAD history and restore a dropped commit",
                            code = """
git reflog -n 10
git checkout -b rescue-branch HEAD@{2}
""".trimIndent(),
                        ),
                    ),
                ),
            ),
        ),
        TechDoc(
            id = "testing-coroutines-robolectric",
            title = "Deterministic Unit & Coroutine Testing",
            summary = "Write fast, flake-free JVM tests with runTest, virtual time dispatchers, fakes over mocks, and flow assertion patterns.",
            category = DocCategory.ARCHITECTURE,
            difficulty = DocDifficulty.ADVANCED,
            readTimeMinutes = 7,
            versionTag = "JUnit 4 + Test",
            lastUpdated = "Dec 2026",
            tags = listOf("testing", "junit", "coroutines", "runtest", "architecture"),
            sections = listOf(
                DocSection(
                    id = "virtual-time",
                    title = "1. Control Time with runTest",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Avoid real `Thread.sleep()` or flaky timing windows in tests. `runTest` executes coroutines on a `TestScheduler` where delays like `debounce(200)` advance instantaneously."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Advancing debounce window deterministically",
                            code = """
@Test
fun searchDebouncesRapidTyping() = runTest {
    val vm = SearchViewModel(FakeDocsRepository())
    vm.onQueryChange("f")
    vm.onQueryChange("flow")
    advanceTimeBy(250)
    runCurrent()

    assertEquals(1, vm.results.value.size)
}
""".trimIndent(),
                        ),
                        DocBlock.Checklist(
                            title = "High-Signal Test Habits",
                            items = listOf(
                                "Prefer lightweight in-memory fake repositories over brittle mock setups.",
                                "Assert observable UI state outputs rather than private method invocations.",
                                "Name tests after the user behavior and expected outcome.",
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )
}

object DocCatalog {
    val allGuides: List<TechDoc> = DocCatalogCore.guides + DocCatalogSystems.guides

    fun findById(id: String): TechDoc? = allGuides.firstOrNull { it.id == id }

    fun neighbors(id: String): Pair<TechDoc?, TechDoc?> {
        val index = allGuides.indexOfFirst { it.id == id }
        if (index == -1) return null to null
        val prev = allGuides.getOrNull(index - 1)
        val next = allGuides.getOrNull(index + 1)
        return prev to next
    }
}
