package com.example.data

import com.example.model.CalloutType
import com.example.model.DocBlock
import com.example.model.DocCategory
import com.example.model.DocDifficulty
import com.example.model.DocSection
import com.example.model.TechDoc

object DocCatalogCore {
    val guides: List<TechDoc> = listOf(
        TechDoc(
            id = "kotlin-coroutines-flow",
            title = "Structured Concurrency & Flow",
            summary = "Design leak-free async pipelines using CoroutineScope, StateFlow, SharedFlow, and lifecycle-aware collection.",
            category = DocCategory.KOTLIN,
            difficulty = DocDifficulty.INTERMEDIATE,
            readTimeMinutes = 8,
            versionTag = "Coroutines 1.10",
            lastUpdated = "Dec 2026",
            tags = listOf("kotlin", "coroutines", "flow", "stateflow", "async"),
            featured = true,
            sections = listOf(
                DocSection(
                    id = "structured-scopes",
                    title = "1. Scopes & Cancellation",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Every coroutine must run inside a well-defined `CoroutineScope`. When a scope cancels, every child job cancels cooperatively—eliminating orphaned work and memory leaks across configuration changes."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Cancelling in-flight requests safely with viewModelScope",
                            code = """
class SearchViewModel(
    private val repo: DocsRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    val results: StateFlow<List<Doc>> = query
        .debounce(200)
        .mapLatest { term -> repo.search(term) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )
}
""".trimIndent(),
                        ),
                        DocBlock.Callout(
                            type = CalloutType.TIP,
                            title = "Use WhileSubscribed(5_000)",
                            body = "Keeping upstream flows active for 5 seconds after the last subscriber detaches avoids restarting expensive queries during quick screen rotations while still freeing resources when the app goes to background."
                        ),
                    ),
                ),
                DocSection(
                    id = "stateflow-vs-sharedflow",
                    title = "2. StateFlow vs. SharedFlow",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Choose `StateFlow` for durable UI state that always has a latest snapshot. Choose `SharedFlow` or a `Channel` for one-shot events like snackbars or navigation signals."
                        ),
                        DocBlock.SpecTable(
                            keyHeader = "Primitive",
                            valueHeader = "Best suited for",
                            rows = listOf(
                                "StateFlow<T>" to "Conflated, hot screen state with an initial value and equality checks.",
                                "SharedFlow<T>" to "Broadcast streams with configurable replay and buffer overflow.",
                                "Channel<T>" to "One-time point-to-point events delivered to a single collector.",
                                "Flow<T>" to "Cold async streams created fresh for each collector.",
                            ),
                        ),
                    ),
                ),
                DocSection(
                    id = "exception-handling",
                    title = "3. Never Swallow Cancellation",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Catching `Exception` inside a suspending function accidentally traps `CancellationException`, breaking parent-child cancellation propagation."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Always rethrow CancellationException",
                            code = """
suspend fun loadGuide(id: String): Result<Guide> = try {
    Result.success(api.fetchGuide(id))
} catch (ce: CancellationException) {
    throw ce
} catch (e: IOException) {
    Result.failure(e)
}
""".trimIndent(),
                        ),
                        DocBlock.Callout(
                            type = CalloutType.WARNING,
                            title = "runCatching Gotcha",
                            body = "Standard `runCatching { ... }` catches `CancellationException`. Inside coroutines, prefer explicit try/catch that rethrows cancellation or check `coroutineContext.ensureActive()`."
                        ),
                    ),
                ),
            ),
        ),
        TechDoc(
            id = "compose-state-recomposition",
            title = "Jetpack Compose State & Performance",
            summary = "Understand composition phases, state hoisting, stability rules, derivedStateOf, and smooth 120Hz scrolling lists.",
            category = DocCategory.COMPOSE,
            difficulty = DocDifficulty.INTERMEDIATE,
            readTimeMinutes = 7,
            versionTag = "Compose 2026",
            lastUpdated = "Dec 2026",
            tags = listOf("compose", "state", "recomposition", "performance", "lazycolumn"),
            featured = true,
            sections = listOf(
                DocSection(
                    id = "state-hoisting",
                    title = "1. Unidirectional State Hoisting",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Keep composables stateless whenever they represent reusable UI. Pass immutable state down and emit event lambdas up so previews, tests, and view models stay decoupled."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Stateless search field with hoisted callbacks",
                            code = """
@Composable
fun SearchBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}
""".trimIndent(),
                        ),
                    ),
                ),
                DocSection(
                    id = "derived-state",
                    title = "2. Throttle Fast-Changing Reads",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "When reading scroll offsets (`listState.firstVisibleItemIndex`) or high-frequency animations, wrap derived booleans in `derivedStateOf` so consumers only recompose when the boolean flips."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Show scroll-to-top button only after scrolling past header",
                            code = """
val showJumpToTop by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 1 }
}

AnimatedVisibility(visible = showJumpToTop) {
    FloatingActionButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) {
        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Scroll to top")
    }
}
""".trimIndent(),
                        ),
                        DocBlock.Checklist(
                            title = "Pre-release Compose Checklist",
                            items = listOf(
                                "Provide stable `key` lambdas on every `LazyColumn` / `LazyRow` item.",
                                "Mark UI state classes `@Immutable` when backed by read-only collections.",
                                "Collect flows with `collectAsStateWithLifecycle()` in UI screens.",
                                "Defer animated offsets into `Modifier.graphicsLayer { }` to skip layout.",
                            ),
                        ),
                    ),
                ),
            ),
        ),
        TechDoc(
            id = "kotlin-null-safety-sealed",
            title = "Type-Safe Modeling with Sealed Hierarchies",
            summary = "Eliminate impossible UI states using sealed interfaces, value classes, exhaustive when expressions, and smart casts.",
            category = DocCategory.KOTLIN,
            difficulty = DocDifficulty.FOUNDATION,
            readTimeMinutes = 5,
            versionTag = "Kotlin 2.4",
            lastUpdated = "Nov 2026",
            tags = listOf("kotlin", "sealed", "types", "null-safety", "modeling"),
            sections = listOf(
                DocSection(
                    id = "modeling-ui-state",
                    title = "1. Replace Boolean Soup",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Separate booleans like `isLoading`, `hasError`, and `items` allow contradictory combinations (such as showing a spinner alongside stale errors). A `sealed interface` guarantees exactly one valid mode."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Mutually exclusive screen state",
                            code = """
sealed interface DocUiState {
    data object Loading : DocUiState
    data class Content(
        val doc: TechDoc,
        val isBookmarked: Boolean,
    ) : DocUiState
    data class Missing(val requestedId: String) : DocUiState
}
""".trimIndent(),
                        ),
                    ),
                ),
                DocSection(
                    id = "inline-value-classes",
                    title = "2. Zero-Cost Domain Identifiers",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Wrap raw strings in `@JvmInline value class` types to prevent accidentally swapping a `DocId` with a `SectionId` at call sites with zero runtime allocation overhead."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Distinct ID types with zero wrapper allocation",
                            code = """
@JvmInline
value class DocId(val value: String)

@JvmInline
value class SectionId(val value: String)
""".trimIndent(),
                        ),
                        DocBlock.Callout(
                            type = CalloutType.NOTE,
                            title = "Sealed Interface vs. Sealed Class",
                            body = "Prefer `sealed interface` when subtypes share no mutable constructor state. A class can implement multiple sealed interfaces, giving you flexible domain modeling."
                        ),
                    ),
                ),
            ),
        ),
        TechDoc(
            id = "compose-theming-edge",
            title = "Material 3 Theming & Adaptive Layouts",
            summary = "Build crisp light/dark palettes, edge-to-edge WindowInsets, 48dp accessible targets, and tablet-ready NavigationRail scaffolds.",
            category = DocCategory.COMPOSE,
            difficulty = DocDifficulty.FOUNDATION,
            readTimeMinutes = 6,
            versionTag = "Material 3",
            lastUpdated = "Dec 2026",
            tags = listOf("material3", "dark-mode", "theming", "insets", "adaptive"),
            sections = listOf(
                DocSection(
                    id = "semantic-tokens",
                    title = "1. Semantic Color Roles",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Never hardcode hex colors inside screens. Map all backgrounds, cards, hairlines, and status badges to `MaterialTheme.colorScheme` or a `CompositionLocal` extended palette so light and dark mode switch instantly."
                        ),
                        DocBlock.Code(
                            language = "kotlin",
                            caption = "Switching themes reactively at the root",
                            code = """
val isDark = when (prefs.themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
TechDocsTheme(
    darkTheme = isDark,
    dynamicColor = prefs.dynamicColor,
) {
    TechDocsApp()
}
""".trimIndent(),
                        ),
                    ),
                ),
                DocSection(
                    id = "adaptive-navigation",
                    title = "2. Compact vs. Expanded Chrome",
                    blocks = listOf(
                        DocBlock.Paragraph(
                            "Use `BoxWithConstraints` at the app shell level to inspect `maxWidth`. Show a bottom `NavigationBar` on phones (`< 600.dp`) and pivot smoothly to a left `NavigationRail` on tablets and foldables."
                        ),
                        DocBlock.SpecTable(
                            keyHeader = "Window Width",
                            valueHeader = "Navigation Pattern",
                            rows = listOf(
                                "< 600.dp (Compact)" to "Bottom NavigationBar with 3–5 destinations.",
                                "600..839.dp (Medium)" to "Side NavigationRail + centered reading column.",
                                ">= 840.dp (Expanded)" to "NavigationRail + max-width content or list-detail split.",
                            ),
                        ),
                        DocBlock.Callout(
                            type = CalloutType.TIP,
                            title = "Line Length for Readability",
                            body = "Constrain long-form documentation readers to roughly `widthIn(max = 760.dp)` centered horizontally so lines stay around 60–80 characters on wide tablets."
                        ),
                    ),
                ),
            ),
        ),
    )
}
