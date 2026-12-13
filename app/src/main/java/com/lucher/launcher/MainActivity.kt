package com.lucher.launcher

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lucher.launcher.ui.HomeSheet
import com.lucher.launcher.ui.LauncherUiState
import com.lucher.launcher.ui.LauncherViewModel
import com.lucher.launcher.ui.components.HabitsModalSheet
import com.lucher.launcher.ui.components.InAppWidgetPickerSheet
import com.lucher.launcher.ui.components.LaunchGateDialog
import com.lucher.launcher.ui.components.NotesModalSheet
import com.lucher.launcher.ui.components.SettingsModalSheet
import com.lucher.launcher.ui.components.TodoModalSheet
import com.lucher.launcher.ui.screens.AppDrawerScreen
import com.lucher.launcher.ui.screens.HomeScreen
import com.lucher.launcher.ui.theme.LucherColors
import com.lucher.launcher.ui.theme.LucherTheme
import com.lucher.launcher.widget.AppWidgetController
import com.lucher.launcher.widget.WidgetProviderItem

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as LucherApplication).container

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(applicationContext, appContainer)
    }

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId
        ) ?: pendingWidgetId

        if (result.resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            handlePickedOrBoundWidget(widgetId)
        } else {
            cleanupPendingWidget(widgetId)
        }
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = result.data?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            pendingWidgetId
        ) ?: pendingWidgetId

        if (result.resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            handlePickedOrBoundWidget(widgetId)
        } else {
            cleanupPendingWidget(widgetId)
        }
    }

    private val pickWallpaperLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.applyWallpaperFromUri(uri)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            val packageName = intent?.data?.schemeSpecificPart
            val isReplacing = intent?.getBooleanExtra(Intent.EXTRA_REPLACING, false) == true
            if (action == Intent.ACTION_PACKAGE_REMOVED && isReplacing) {
                return
            }
            if (action == Intent.ACTION_PACKAGE_REMOVED && !packageName.isNullOrBlank()) {
                viewModel.onPackageRemoved(packageName)
            }
            viewModel.refreshInstalledApps()
        }
    }

    private val dateChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshDayIfChanged()
            viewModel.refreshSystemStatus()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.updateBatteryStatus(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        registerSystemReceivers()

        setContent {
            LucherTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                LauncherRoot(
                    uiState = uiState,
                    viewModel = viewModel,
                    onAddSystemWidget = ::launchSystemWidgetPicker,
                    onSelectFallbackWidget = ::bindAndAddFallbackWidget,
                    onPickWallpaper = { pickWallpaperLauncher.launch("image/*") },
                    onOpenDefaultLauncherSettings = ::openDefaultHomeSettings,
                    onOpenUsageAccessSettings = ::openUsageAccessSettings,
                    onUpdateStatusBar = ::updateStatusBarVisibility
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appContainer.appWidgetController.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDayIfChanged()
        viewModel.refreshInstalledApps()
        viewModel.refreshSystemStatus()
    }

    override fun onStop() {
        super.onStop()
        appContainer.appWidgetController.stopListening()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: IllegalArgumentException) {
        }
        try {
            unregisterReceiver(dateChangeReceiver)
        } catch (_: IllegalArgumentException) {
        }
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.dismissLaunchChallenge()
            viewModel.closeSheet()
            viewModel.closeDrawer()
        }
    }

    @Deprecated("Deprecated in ComponentActivity")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AppWidgetController.REQUEST_CONFIGURE_WIDGET) {
            val widgetId = data?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                pendingWidgetId
            ) ?: pendingWidgetId

            if (resultCode == RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                viewModel.onWidgetAdded(widgetId)
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            } else {
                cleanupPendingWidget(widgetId)
            }
        }
    }

    private fun registerSystemReceivers() {
        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            packageFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        val dateFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            dateChangeReceiver,
            dateFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        val initialBattery = ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        viewModel.updateBatteryStatus(initialBattery)
    }

    private fun updateStatusBarVisibility(showStatusBar: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (showStatusBar) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    private fun launchSystemWidgetPicker() {
        viewModel.closeSheet()
        val controller = appContainer.appWidgetController
        val allocatedId = controller.allocateWidgetId()
        pendingWidgetId = allocatedId
        try {
            pickWidgetLauncher.launch(controller.createPickIntent(allocatedId))
        } catch (_: Exception) {
            cleanupPendingWidget(allocatedId)
            viewModel.openSheet(HomeSheet.WIDGET_PICKER)
        }
    }

    private fun bindAndAddFallbackWidget(item: WidgetProviderItem) {
        viewModel.closeSheet()
        val controller = appContainer.appWidgetController
        val allocatedId = controller.allocateWidgetId()
        pendingWidgetId = allocatedId

        if (controller.bindIfAllowed(allocatedId, item.info)) {
            handlePickedOrBoundWidget(allocatedId)
        } else {
            try {
                bindWidgetLauncher.launch(controller.createBindIntent(allocatedId, item.info))
            } catch (_: Exception) {
                cleanupPendingWidget(allocatedId)
                viewModel.showStatusMessage("Unable to bind selected widget")
            }
        }
    }

    private fun handlePickedOrBoundWidget(appWidgetId: Int) {
        val controller = appContainer.appWidgetController
        val info = controller.getWidgetInfo(appWidgetId)
        if (info == null) {
            cleanupPendingWidget(appWidgetId)
            viewModel.showStatusMessage("Selected widget could not be loaded")
            return
        }

        if (info.configure != null) {
            pendingWidgetId = appWidgetId
            val started = controller.startConfigureActivity(this, appWidgetId)
            if (!started) {
                cleanupPendingWidget(appWidgetId)
                viewModel.showStatusMessage("Widget configuration failed")
            }
        } else {
            viewModel.onWidgetAdded(appWidgetId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    private fun cleanupPendingWidget(widgetId: Int) {
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            appContainer.appWidgetController.deleteWidgetId(widgetId)
        }
        if (pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID && pendingWidgetId != widgetId) {
            appContainer.appWidgetController.deleteWidgetId(pendingWidgetId)
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun openDefaultHomeSettings() {
        viewModel.closeSheet()
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    private fun openUsageAccessSettings() {
        try {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
private fun LauncherRoot(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    onAddSystemWidget: () -> Unit,
    onSelectFallbackWidget: (WidgetProviderItem) -> Unit,
    onPickWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onUpdateStatusBar: (showStatusBar: Boolean) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, uiState.isDrawerOpen) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> onUpdateStatusBar(uiState.isDrawerOpen)
                Lifecycle.Event.ON_PAUSE -> onUpdateStatusBar(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.isDrawerOpen) {
        onUpdateStatusBar(uiState.isDrawerOpen)
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    // Swallow Back on the home screen so pressing Back does nothing;
    // close drawer/sheets/dialogs when open.
    BackHandler(enabled = true) {
        when {
            uiState.launchChallenge != null -> viewModel.dismissLaunchChallenge()
            uiState.activeSheet != null -> viewModel.closeSheet()
            uiState.isDrawerOpen -> viewModel.closeDrawer()
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LucherColors.Black)
    ) {
        val pinnedPackageNames = remember(uiState.pinnedHomeApps) {
            uiState.pinnedHomeApps.map { it.packageName }.toSet()
        }

        HomeScreen(
            uiState = uiState,
            widgetController = viewModel.widgetController,
            onOpenSheet = viewModel::openSheet,
            onOpenDrawer = viewModel::openDrawer,
            onSwipeLeft = viewModel::triggerSwipeLeft,
            onSwipeRight = viewModel::triggerSwipeRight,
            onAppClick = viewModel::requestAppLaunch,
            onRenameApp = viewModel::renameApp,
            onUnpinApp = viewModel::unpinHomeApp,
            onUpdateWidgetGeometry = viewModel::updateWidgetGeometry,
            onRemoveWidget = viewModel::removeWidget,
            onOpenUsageAccessSettings = onOpenUsageAccessSettings
        )

        AnimatedVisibility(
            visible = uiState.isDrawerOpen,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppDrawerScreen(
                apps = uiState.visibleApps,
                pinnedPackageNames = pinnedPackageNames,
                onAppClick = viewModel::requestAppLaunch,
                onTogglePinToHome = viewModel::togglePinnedHomeApp,
                onRenameApp = viewModel::renameApp,
                onHideApp = { pkg -> viewModel.setAppHidden(pkg, true) },
                onOpenAppInfo = viewModel::openAppInfo,
                onUninstallApp = viewModel::uninstallApp,
                onCloseDrawer = viewModel::closeDrawer
            )
        }

        when (uiState.activeSheet) {
            HomeSheet.TODO -> {
                TodoModalSheet(
                    todos = uiState.todos,
                    onDismiss = viewModel::closeSheet,
                    onAddTodo = viewModel::addTodo,
                    onToggleTodo = viewModel::toggleTodo,
                    onDeleteTodo = viewModel::deleteTodo
                )
            }

            HomeSheet.HABITS -> {
                HabitsModalSheet(
                    habits = uiState.habits,
                    currentEpochDay = uiState.currentEpochDay,
                    onDismiss = viewModel::closeSheet,
                    onAddHabit = viewModel::addHabit,
                    onToggleHabit = viewModel::toggleHabitToday,
                    onDeleteHabit = viewModel::deleteHabit
                )
            }

            HomeSheet.NOTES -> {
                NotesModalSheet(
                    notes = uiState.notes,
                    onDismiss = viewModel::closeSheet,
                    onCreateNote = viewModel::createNoteAndReturnId,
                    onSaveNote = viewModel::saveNote,
                    onDeleteNote = viewModel::deleteNote,
                    onDeleteNoteById = viewModel::deleteNoteById
                )
            }

            HomeSheet.SETTINGS -> {
                SettingsModalSheet(
                    hostedWidgets = uiState.hostedWidgets,
                    widgetController = viewModel.widgetController,
                    allApps = uiState.allApps,
                    pinnedHomeApps = uiState.pinnedHomeApps,
                    hiddenApps = uiState.hiddenApps,
                    swipeLeftApp = uiState.swipeLeftApp,
                    swipeRightApp = uiState.swipeRightApp,
                    hasCustomWallpaper = uiState.wallpaperUri != null,
                    onDismiss = viewModel::closeSheet,
                    onAddSystemWidget = onAddSystemWidget,
                    onOpenFallbackWidgetPicker = { viewModel.openSheet(HomeSheet.WIDGET_PICKER) },
                    onResizeWidget = viewModel::resizeWidget,
                    onRemoveWidget = viewModel::removeWidget,
                    onTogglePinnedHomeApp = viewModel::togglePinnedHomeApp,
                    onMovePinnedHomeApp = viewModel::movePinnedHomeApp,
                    onRemovePinnedHomeApp = viewModel::unpinHomeApp,
                    onSetSwipeLeft = viewModel::setSwipeLeftPackage,
                    onSetSwipeRight = viewModel::setSwipeRightPackage,
                    onPickWallpaper = onPickWallpaper,
                    onResetWallpaper = viewModel::resetWallpaperToAmoledBlack,
                    onUnhideApp = { pkg -> viewModel.setAppHidden(pkg, false) },
                    onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings
                )
            }

            HomeSheet.WIDGET_PICKER -> {
                val providers = remember { viewModel.widgetController.getInstalledProviders() }
                InAppWidgetPickerSheet(
                    providers = providers,
                    onSelectProvider = onSelectFallbackWidget,
                    onDismiss = viewModel::closeSheet
                )
            }

            null -> Unit
        }

        uiState.launchChallenge?.let { challenge ->
            LaunchGateDialog(
                challenge = challenge,
                onDismiss = viewModel::dismissLaunchChallenge,
                onVerified = viewModel::completeLaunchChallenge
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}
