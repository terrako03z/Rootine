package com.rootine.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.rootine.app.notifications.NotificationHelper
import com.rootine.app.ui.components.LanguagePickerSheet
import com.rootine.app.ui.components.TaskModuleSheet
import com.rootine.app.ui.screens.ExecutionScreen
import com.rootine.app.ui.screens.HistoryScreen
import com.rootine.app.ui.screens.HomeScreen
import com.rootine.app.ui.screens.RoutineDetailScreen
import com.rootine.app.ui.screens.RoutineEditorScreen
import com.rootine.app.ui.screens.RoutinesListScreen
import com.rootine.app.ui.screens.SettingsScreen
import com.rootine.app.update.ApkCompatibility
import com.rootine.app.update.AppUpdater
import com.rootine.app.update.UpdateState
import kotlinx.serialization.Serializable

// Type-safe Navigation Compose routes
@Serializable object HomeRoute
@Serializable object RoutinesRoute
@Serializable object HistoryRoute
@Serializable object SettingsRoute
@Serializable data class DetailRoute(val routineId: Long)
@Serializable data class EditorRoute(val routineId: Long = 0L)
@Serializable object ExecutionRoute

data class DeepLinkEvent(
    val id: Long = System.nanoTime(),
    val target: String,
    val routineId: Long = 0L,
    val executionId: Long = 0L,
    val taskId: Long = 0L,
    val attachmentId: Long = 0L
)

private data class TopTab(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun RootineAppScaffold(
    viewModel: RootineViewModel,
    deepLinkEvent: DeepLinkEvent?,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val activeExecution by viewModel.activeExecution.collectAsStateWithLifecycle()
    val history by viewModel.historyExecutions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val activeAttachmentId by viewModel.activeAttachmentId.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    var showNotifRationale by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (!granted) {
            viewModel.postMessage("Notifications désactivées. Vous pourrez les activer dans Paramètres.")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri)
        }
    }

    // Handle snackbars
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    // Handle deep links from notifications & launcher shortcuts
    LaunchedEffect(deepLinkEvent?.id) {
        val event = deepLinkEvent ?: return@LaunchedEffect
        when (event.target) {
            "new_routine" -> navController.navigate(EditorRoute(0L))
            "active" -> navController.navigate(ExecutionRoute)
            "history" -> {
                navController.navigate(HistoryRoute) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
            "module" -> {
                if (activeExecution != null) {
                    navController.navigate(ExecutionRoute)
                }
                if (event.attachmentId > 0L) {
                    viewModel.openAttachment(event.attachmentId)
                }
            }
        }
        onDeepLinkConsumed()
    }

    val topTabs = remember {
        listOf(
            TopTab(HomeRoute, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
            TopTab(RoutinesRoute, R.string.nav_routines, Icons.Rounded.ListAlt, Icons.Outlined.ListAlt),
            TopTab(HistoryRoute, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
            TopTab(SettingsRoute, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val showBottomBar = currentDest != null && (
        currentDest.hasRoute<HomeRoute>() ||
            currentDest.hasRoute<RoutinesRoute>() ||
            currentDest.hasRoute<HistoryRoute>() ||
            currentDest.hasRoute<SettingsRoute>()
        )

    fun requestNotificationsWithExplanation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            showNotifRationale = true
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun requestExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(windowInsets = WindowInsets.navigationBars) {
                    topTabs.forEach { tab ->
                        val selected = if (currentDest != null) {
                            when (tab.route) {
                                is HomeRoute -> currentDest.hasRoute<HomeRoute>()
                                is RoutinesRoute -> currentDest.hasRoute<RoutinesRoute>()
                                is HistoryRoute -> currentDest.hasRoute<HistoryRoute>()
                                is SettingsRoute -> currentDest.hasRoute<SettingsRoute>()
                                else -> false
                            }
                        } else false
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(tab.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        routines = routines,
                        activeExecution = activeExecution,
                        settings = settings,
                        onCreateRoutine = { navController.navigate(EditorRoute(0L)) },
                        onOpenRoutine = { id -> navController.navigate(DetailRoute(id)) },
                        onStartRoutine = { id ->
                            viewModel.startRoutine(id) {
                                navController.navigate(ExecutionRoute)
                            }
                        },
                        onOpenActiveExecution = { navController.navigate(ExecutionRoute) },
                        onUpdateThemeMode = viewModel::updateThemeMode,
                        onUpdatePaletteKey = { key ->
                            viewModel.updatePaletteKey(key)
                            viewModel.updateDynamicColor(false)
                        },
                        onUpdateHeaderSurface = viewModel::updateHeaderSurface,
                        onOpenLanguagePicker = { showLanguageSheet = true }
                    )
                }

                composable<RoutinesRoute> {
                    RoutinesListScreen(
                        routines = routines,
                        settings = settings,
                        onCreateRoutine = { navController.navigate(EditorRoute(0L)) },
                        onOpenRoutine = { id -> navController.navigate(DetailRoute(id)) },
                        onEditRoutine = { id -> navController.navigate(EditorRoute(id)) },
                        onStartRoutine = { id ->
                            viewModel.startRoutine(id) {
                                navController.navigate(ExecutionRoute)
                            }
                        },
                        onDuplicateRoutine = viewModel::duplicateRoutine,
                        onDeleteRoutine = viewModel::deleteRoutine,
                        onToggleEnabled = viewModel::setRoutineEnabled,
                        onTogglePaused = viewModel::setRoutinePaused,
                        onSwapOrder = viewModel::swapRoutineOrder
                    )
                }

                composable<HistoryRoute> {
                    HistoryScreen(
                        executions = history,
                        onClearHistory = viewModel::clearHistory
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        settings = settings,
                        permissions = permissions,
                        onUpdateThemeMode = viewModel::updateThemeMode,
                        onUpdateDynamicColor = viewModel::updateDynamicColor,
                        onUpdatePaletteKey = viewModel::updatePaletteKey,
                        onUpdateHeaderSurface = viewModel::updateHeaderSurface,
                        onUpdateUse24Hour = viewModel::updateUse24Hour,
                        onOpenLanguagePicker = { showLanguageSheet = true },
                        onUpdateDefaultSound = viewModel::updateDefaultSound,
                        onUpdateDefaultVibration = viewModel::updateDefaultVibration,
                        onUpdateConfirmStop = viewModel::updateConfirmStop,
                        onUpdateSaveHistory = viewModel::updateSaveHistory,
                        onUpdateDefaultAutoAdvance = viewModel::updateDefaultAutoAdvance,
                        onUpdateGlobalRestDays = viewModel::updateGlobalRestDays,
                        onRequestNotificationPermission = ::requestNotificationsWithExplanation,
                        onRequestExactAlarmPermission = ::requestExactAlarmSettings,
                        onExportJson = { exportLauncher.launch("rootine_backup.json") },
                        onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        updateState = updateState,
                        onUpdateAutoCheckUpdates = viewModel::updateAutoCheckUpdates,
                        onCheckForUpdates = { viewModel.checkForUpdates(manual = true) }
                    )
                }

                composable<DetailRoute> { entry ->
                    val route = entry.toRoute<DetailRoute>()
                    val rf = routines.find { it.routine.id == route.routineId }
                    RoutineDetailScreen(
                        routineFull = rf,
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(EditorRoute(id)) },
                        onStart = { id ->
                            viewModel.startRoutine(id) {
                                navController.navigate(ExecutionRoute)
                            }
                        },
                        onOpenAttachment = { attId -> viewModel.openAttachment(attId) }
                    )
                }

                composable<EditorRoute> { entry ->
                    val route = entry.toRoute<EditorRoute>()
                    val existing = if (route.routineId > 0L) routines.find { it.routine.id == route.routineId } else null
                    RoutineEditorScreen(
                        existingRoutine = existing,
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onSave = { routine, schedule, tasks ->
                            viewModel.saveRoutine(routine, schedule, tasks) {
                                if (routine.notificationsEnabled &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    showNotifRationale = true
                                }
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable<ExecutionRoute> {
                    val activeTaskId = activeExecution?.orderedTasks
                        ?.getOrNull(activeExecution?.execution?.currentTaskIndex ?: 0)
                        ?.taskId
                    val taskFlow = remember(activeTaskId) {
                        if (activeTaskId != null && activeTaskId > 0L) {
                            viewModel.observeTaskAttachments(activeTaskId)
                        } else null
                    }
                    val taskWithAtts = taskFlow?.collectAsState(initial = null)?.value

                    ExecutionScreen(
                        execution = activeExecution,
                        activeTaskAttachments = taskWithAtts?.attachments.orEmpty(),
                        settings = settings,
                        onBack = { navController.popBackStack() },
                        onFinishTask = viewModel::finishCurrentTask,
                        onSkipTask = viewModel::skipCurrentTask,
                        onPreviousTask = viewModel::previousTask,
                        onPause = viewModel::pauseExecution,
                        onResume = viewModel::resumeExecution,
                        onStop = viewModel::stopExecution,
                        onShiftTasks = viewModel::shiftUpcomingTasks,
                        onOpenAttachment = { attId -> viewModel.openAttachment(attId) }
                    )
                }
            }
        }
    }

    // Active Module Bottom Sheet (Memo, Chronometer, Timer, Media/ExoPlayer)
    activeAttachmentId?.let { attId ->
        val att by remember(attId) { viewModel.observeAttachment(attId) }
            .collectAsState(initial = null)
        att?.let { entity ->
            TaskModuleSheet(
                attachment = entity,
                onDismiss = viewModel::closeAttachment,
                onUpdateMemo = { text -> viewModel.updateMemo(entity.id, text) },
                onToggleChronometer = { viewModel.toggleChronometer(entity.id) },
                onResetChronometer = { viewModel.resetChronometer(entity.id) },
                onToggleTimer = { viewModel.toggleTimer(entity.id) },
                onResetTimer = { viewModel.resetTimer(entity.id) },
                onReplaceMedia = { uri, name, mime ->
                    viewModel.replaceAttachmentMedia(entity.id, uri, name, mime)
                }
            )
        }
    }

    // Expandable near-full-screen Language Picker Sheet
    if (showLanguageSheet) {
        LanguagePickerSheet(
            selectedCode = settings.languageCode,
            onSelectLanguage = { lang ->
                showLanguageSheet = false
                viewModel.updateLanguageCode(lang.code)
                viewModel.postMessage("${lang.flag} ${lang.nativeName}")
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    // Contextual notification rationale dialog
    if (showNotifRationale) {
        AlertDialog(
            onDismissRequest = { showNotifRationale = false },
            title = { Text("Activer les notifications") },
            text = {
                Text("Rootine utilise les notifications locales pour vous avertir au début d’une routine, à chaque tâche et à la fin d’un timer préparé — sans aucun serveur externe.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotifRationale = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) {
                    Text(stringResource(R.string.perm_request))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifRationale = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // GitHub Releases Update Dialog
    when (val state = updateState) {
        is UpdateState.Available -> {
            val release = state.release
            val hasApk = !release.apkUrl.isNullOrBlank()
            AlertDialog(
                onDismissRequest = viewModel::dismissUpdateState,
                title = {
                    Text(stringResource(R.string.updates_available_title, release.tagName))
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        if (release.apkSizeBytes > 0L) {
                            Text(
                                text = stringResource(
                                    R.string.updates_size_mb,
                                    release.apkSizeBytes / (1024f * 1024f)
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (!hasApk) {
                                stringResource(R.string.updates_no_apk)
                            } else {
                                release.notes.ifBlank { stringResource(R.string.updates_no_notes) }
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.downloadAndInstallUpdate(context, release)
                    }) {
                        Text(
                            stringResource(
                                if (hasApk) R.string.updates_download_install
                                else R.string.updates_open_github
                            )
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        viewModel.dismissUpdateState()
                    }) {
                        Text(stringResource(R.string.updates_later))
                    }
                }
            )
        }

        is UpdateState.Downloading -> {
            val percent = (state.progress * 100f).toInt().coerceIn(0, 100)
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(stringResource(R.string.updates_available_title, state.release.tagName))
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.updates_downloading, percent),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = {
                        AppUpdater.openReleasePage(context, state.release.htmlUrl)
                    }) {
                        Text(stringResource(R.string.updates_open_github))
                    }
                }
            )
        }

        is UpdateState.ReadyToInstall -> {
            val lifecycleOwner = LocalLifecycleOwner.current
            var canInstall by remember(state.apkFile) {
                mutableStateOf(AppUpdater.canRequestPackageInstalls(context))
            }
            DisposableEffect(lifecycleOwner, context) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        canInstall = AppUpdater.canRequestPackageInstalls(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            AlertDialog(
                onDismissRequest = viewModel::dismissUpdateState,
                title = {
                    Text(stringResource(R.string.updates_available_title, state.release.tagName))
                },
                text = {
                    val message = when (val compat = state.compatibility) {
                        is ApkCompatibility.SignatureMismatch ->
                            stringResource(R.string.updates_signature_mismatch)
                        is ApkCompatibility.Downgrade ->
                            stringResource(R.string.updates_downgrade, compat.apkCode, compat.installedCode)
                        is ApkCompatibility.InvalidPackage ->
                            stringResource(R.string.updates_invalid_apk)
                        is ApkCompatibility.Compatible -> if (canInstall) {
                            state.release.notes.ifBlank { stringResource(R.string.updates_install_now) }
                        } else {
                            stringResource(R.string.updates_permission_needed)
                        }
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    when (state.compatibility) {
                        is ApkCompatibility.InvalidPackage -> {
                            TextButton(onClick = {
                                AppUpdater.openReleasePage(context, state.release.htmlUrl)
                            }) {
                                Text(stringResource(R.string.updates_open_github))
                            }
                        }
                        else -> {
                            TextButton(onClick = {
                                if (AppUpdater.canRequestPackageInstalls(context)) {
                                    AppUpdater.launchApkInstaller(context, state.apkFile)
                                } else {
                                    AppUpdater.openInstallUnknownAppsSettings(context)
                                }
                            }) {
                                Text(
                                    stringResource(
                                        when {
                                            !canInstall -> R.string.updates_authorize_install
                                            state.compatibility is ApkCompatibility.Compatible -> R.string.updates_install_now
                                            else -> R.string.updates_try_anyway
                                        }
                                    )
                                )
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissUpdateState) {
                        Text(stringResource(R.string.updates_later))
                    }
                }
            )
        }

        else -> Unit
    }
}
