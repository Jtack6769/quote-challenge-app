package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.ScheduleMode
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrganizeScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.viewmodel.TidyViewModel

enum class TidyDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TIDY(
        route = "tidy",
        labelRes = R.string.nav_tidy,
        selectedIcon = Icons.Filled.CleaningServices,
        unselectedIcon = Icons.Outlined.CleaningServices,
        testTag = "nav_tidy",
    ),
    PHOTOS(
        route = "photos",
        labelRes = R.string.nav_photos,
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_photos",
    ),
    ORGANIZE(
        route = "organize",
        labelRes = R.string.nav_organize,
        selectedIcon = Icons.Filled.FolderCopy,
        unselectedIcon = Icons.Outlined.FolderCopy,
        testTag = "nav_organize",
    ),
    SCHEDULE(
        route = "schedule",
        labelRes = R.string.nav_schedule,
        selectedIcon = Icons.Filled.Schedule,
        unselectedIcon = Icons.Outlined.Schedule,
        testTag = "nav_schedule",
    ),
}

@Composable
fun TidySweepRoot(viewModel: TidyViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TidyDestination.TIDY.route
    val snackbarHostState = remember { SnackbarHostState() }
    var photosInitialTab by remember { mutableIntStateOf(0) }

    // Snackbars from ViewModel actions
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // SAF folder picker: add watched folder
    val addFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.addWatchedFolder(uri)
    }

    // SAF folder picker: destination for gathering unique photos
    val gatherPhotosDestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.gatherUniquePhotosTo(uri)
    }

    // SAF folder picker: destination for straightening loose docs
    val straightenDocsDestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.straightenDocsTo(uri)
    }

    // Zero-permission Android Photo Picker for quick one-off duplicate check
    val quickPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.runQuickPhotoPickerScan(uris)
            photosInitialTab = 0
            navController.navigate(TidyDestination.PHOTOS.route) {
                launchSingleTop = true
            }
        }
    }

    // Contextual runtime notification permission launcher (Android 13+)
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Gracefully continue whether granted or declined */ }

    val requestNotificationsIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val openSystemStorage: () -> Unit = {
        val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    val navigateTo: (TidyDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val duplicateBadgeCount = uiState.scanSummary.duplicateExtraCount
    val trashBadgeCount = uiState.overdueBinItems.size + uiState.scanSummary.foundTrashFiles.size

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        TidyDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val badgeCount = when (dest) {
                                TidyDestination.PHOTOS -> duplicateBadgeCount
                                TidyDestination.ORGANIZE -> trashBadgeCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                icon = {
                                    NavIconWithBadge(
                                        icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        badgeCount = badgeCount,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        TidyDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val badgeCount = when (dest) {
                                TidyDestination.PHOTOS -> duplicateBadgeCount
                                TidyDestination.ORGANIZE -> trashBadgeCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                icon = {
                                    NavIconWithBadge(
                                        icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                        badgeCount = badgeCount,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = TidyDestination.TIDY.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        composable(TidyDestination.TIDY.route) {
                            HomeScreen(
                                uiState = uiState,
                                onTidyNow = {
                                    if (uiState.watchedFolders.isEmpty()) {
                                        addFolderLauncher.launch(null)
                                    } else {
                                        viewModel.runTidySweep()
                                    }
                                },
                                onAddFolder = { addFolderLauncher.launch(null) },
                                onRemoveFolder = { viewModel.removeWatchedFolder(it) },
                                onQuickPhotoCheck = {
                                    quickPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onNavigateToPhotosDuplicates = {
                                    photosInitialTab = 0
                                    navigateTo(TidyDestination.PHOTOS)
                                },
                                onNavigateToPhotosUnique = {
                                    photosInitialTab = 1
                                    navigateTo(TidyDestination.PHOTOS)
                                },
                                onNavigateToOrganize = { navigateTo(TidyDestination.ORGANIZE) },
                                onNavigateToSchedule = { navigateTo(TidyDestination.SCHEDULE) },
                                onClearHistory = { viewModel.clearHistory() },
                            )
                        }

                        composable(TidyDestination.PHOTOS.route) {
                            PhotosScreen(
                                uiState = uiState,
                                initialTab = photosInitialTab,
                                onToggleExtra = { viewModel.toggleExtraSelection(it) },
                                onSelectAllExtras = { viewModel.selectAllExtras() },
                                onClearExtraSelection = { viewModel.clearExtraSelection() },
                                onChangeKeepItem = { key, uri -> viewModel.setGroupKeepItem(key, uri) },
                                onIgnoreGroup = { viewModel.ignoreDuplicateGroup(it) },
                                onCleanSelected = { useBin -> viewModel.cleanSelectedExtras(useBin) },
                                onGatherUnique = { gatherPhotosDestLauncher.launch(null) },
                                onAddFolder = { addFolderLauncher.launch(null) },
                                onQuickPhotoCheck = {
                                    quickPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            )
                        }

                        composable(TidyDestination.ORGANIZE.route) {
                            OrganizeScreen(
                                uiState = uiState,
                                onStraightenDocs = { straightenDocsDestLauncher.launch(null) },
                                onRestoreBinItem = { viewModel.restoreBinItem(it) },
                                onDeleteBinItem = { viewModel.deleteBinItemPermanently(it) },
                                onEmptyBin = { onlyOverdue -> viewModel.emptyTidyBin(onlyOverdue) },
                                onDeleteFoundTrash = { viewModel.deleteFoundTrashFile(it) },
                                onClearAllFoundTrash = { viewModel.clearAllFoundTrashFiles() },
                                onOpenSystemStorage = openSystemStorage,
                            )
                        }

                        composable(TidyDestination.SCHEDULE.route) {
                            ScheduleScreen(
                                uiState = uiState,
                                onSelectMode = { mode ->
                                    if (mode != ScheduleMode.MANUAL && uiState.preferences.notifyAfterSweep) {
                                        requestNotificationsIfNeeded()
                                    }
                                    viewModel.updateScheduleMode(mode)
                                },
                                onSelectNightlyHour = { viewModel.updateNightlyHour(it) },
                                onSelectTrashMaxAgeDays = { viewModel.updateTrashMaxAgeDays(it) },
                                onToggleRemindStaleTrash = { viewModel.setRemindOnStaleTrash(it) },
                                onToggleSafeBin = { viewModel.setSafeBinByDefault(it) },
                                onToggleSubfolders = { viewModel.setIncludeSubfolders(it) },
                                onToggleCopyNames = { viewModel.setDetectCopyNames(it) },
                                onToggleNotifyAfterSweep = { enabled ->
                                    if (enabled) requestNotificationsIfNeeded()
                                    viewModel.setNotifyAfterSweep(enabled)
                                },
                                onResetIgnoredGroups = { viewModel.resetIgnoredGroups() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            },
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    } else {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}
