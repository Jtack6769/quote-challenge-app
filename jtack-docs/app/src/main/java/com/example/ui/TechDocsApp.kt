package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.ReferenceScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.state.TechDocsViewModel
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_REFERENCE = "reference"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_READER = "reader/{docId}"

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topLevelTabs = listOf(
    TopLevelTab(
        route = ROUTE_HOME,
        labelRes = R.string.nav_docs,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_tab_docs",
    ),
    TopLevelTab(
        route = ROUTE_REFERENCE,
        labelRes = R.string.nav_reference,
        selectedIcon = Icons.Rounded.Code,
        unselectedIcon = Icons.Outlined.Code,
        testTag = "nav_tab_reference",
    ),
    TopLevelTab(
        route = ROUTE_SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Rounded.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_tab_saved",
    ),
)

@Composable
fun TechDocsApp(
    viewModel: TechDocsViewModel,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isReaderRoute = currentDestination?.route == ROUTE_READER

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showSettingsSheet by remember { mutableStateOf(false) }
    val resetDoneMsg = stringResource(R.string.settings_reset_done)

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && !isReaderRoute

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isReaderRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = if (isReaderRoute) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                },
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                    modifier = Modifier.weight(1f),
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            uiState = uiState,
                            isDark = isDark,
                            onToggleTheme = { viewModel.toggleDarkMode(isDark) },
                            onOpenSettings = { showSettingsSheet = true },
                            onSelectCategory = viewModel::selectCategory,
                            onSetSearchActive = viewModel::setSearchActive,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSubmitSearch = viewModel::submitSearch,
                            onClearRecentSearches = viewModel::clearRecentSearches,
                            onOpenDoc = { docId -> navController.navigate("reader/$docId") },
                            onToggleBookmark = viewModel::toggleBookmark,
                        )
                    }

                    composable(ROUTE_REFERENCE) {
                        ReferenceScreen(
                            uiState = uiState,
                            onSelectGroup = viewModel::selectReferenceGroup,
                            onQueryChange = viewModel::updateReferenceQuery,
                            onShowMessage = showMessage,
                        )
                    }

                    composable(ROUTE_SAVED) {
                        SavedScreen(
                            uiState = uiState,
                            onOpenDoc = { docId -> navController.navigate("reader/$docId") },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onBrowseDocs = { navigateToTab(ROUTE_HOME) },
                        )
                    }

                    composable(
                        route = ROUTE_READER,
                        arguments = listOf(navArgument("docId") { type = NavType.StringType }),
                    ) { entry ->
                        val docId = entry.arguments?.getString("docId").orEmpty()
                        ReaderScreen(
                            docId = docId,
                            prefs = uiState.prefs,
                            onBack = { navController.popBackStack() },
                            onOpenDoc = { nextId ->
                                navController.navigate("reader/$nextId") {
                                    popUpTo(ROUTE_READER) { inclusive = true }
                                }
                            },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onToggleCompleted = viewModel::toggleCompleted,
                            onUpdateProgress = viewModel::updateReadingProgress,
                            onChangeFontScale = viewModel::setReaderFontScale,
                            onShowMessage = showMessage,
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            prefs = uiState.prefs,
            onDismiss = { showSettingsSheet = false },
            onSelectTheme = viewModel::setThemeMode,
            onSelectFontScale = viewModel::setReaderFontScale,
            onToggleLineNumbers = viewModel::setShowLineNumbers,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onResetHistory = {
                viewModel.resetHistory()
                showSettingsSheet = false
                showMessage(resetDoneMsg)
            },
        )
    }
}
