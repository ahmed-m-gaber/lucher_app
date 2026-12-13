package com.lucher.launcher.ui

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lucher.launcher.AppContainer
import com.lucher.launcher.data.local.entity.HabitEntity
import com.lucher.launcher.data.local.entity.NoteEntity
import com.lucher.launcher.data.local.entity.TodoEntity
import com.lucher.launcher.data.preferences.HostedWidgetConfig
import com.lucher.launcher.data.preferences.LauncherPreferences
import com.lucher.launcher.data.preferences.LauncherPreferencesRepository
import com.lucher.launcher.data.repository.AppItem
import com.lucher.launcher.data.repository.InstalledAppsRepository
import com.lucher.launcher.data.repository.ProductivityRepository
import com.lucher.launcher.data.repository.SystemStatusRepository
import com.lucher.launcher.data.repository.SystemStatusState
import com.lucher.launcher.widget.AppWidgetController
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HomeSheet {
    TODO,
    HABITS,
    NOTES,
    SETTINGS,
    WIDGET_PICKER
}

data class LaunchChallenge(
    val packageName: String,
    val appName: String,
    val code: String
)

data class LauncherUiState(
    val todos: List<TodoEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val currentEpochDay: Long = LocalDate.now().toEpochDay(),
    val visibleApps: List<AppItem> = emptyList(),
    val hiddenApps: List<AppItem> = emptyList(),
    val allApps: List<AppItem> = emptyList(),
    val pinnedHomeApps: List<AppItem> = emptyList(),
    val hostedWidgets: List<HostedWidgetConfig> = emptyList(),
    val swipeLeftApp: AppItem? = null,
    val swipeRightApp: AppItem? = null,
    val wallpaperUri: String? = null,
    val activeSheet: HomeSheet? = null,
    val isDrawerOpen: Boolean = false,
    val launchChallenge: LaunchChallenge? = null,
    val statusMessage: String? = null,
    val systemStatus: SystemStatusState = SystemStatusState()
)

private data class TransientUiState(
    val activeSheet: HomeSheet? = null,
    val isDrawerOpen: Boolean = false,
    val launchChallenge: LaunchChallenge? = null,
    val statusMessage: String? = null
)

private data class ProductivitySnapshot(
    val todos: List<TodoEntity>,
    val habits: List<HabitEntity>,
    val notes: List<NoteEntity>,
    val epochDay: Long
)

class LauncherViewModel(
    private val appContext: Context,
    private val preferencesRepository: LauncherPreferencesRepository,
    private val productivityRepository: ProductivityRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val systemStatusRepository: SystemStatusRepository,
    val widgetController: AppWidgetController
) : ViewModel() {

    private val currentEpochDay = MutableStateFlow(LocalDate.now().toEpochDay())
    private val transientState = MutableStateFlow(TransientUiState())
    private val systemStatusState = MutableStateFlow(SystemStatusState())

    private val productivitySnapshotFlow = combine(
        productivityRepository.todosFlow,
        productivityRepository.habitsFlow,
        productivityRepository.notesFlow,
        currentEpochDay
    ) { todos, habits, notes, epochDay ->
        ProductivitySnapshot(
            todos = todos,
            habits = habits,
            notes = notes,
            epochDay = epochDay
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        productivitySnapshotFlow,
        installedAppsRepository.allAppsFlow,
        preferencesRepository.preferencesFlow,
        transientState,
        systemStatusState
    ) { prod, allApps, prefs, ui, sysStatus ->
        val visible = allApps.filterNot { it.isHidden }
        val hidden = allApps.filter { it.isHidden }
        val appsByPkg = allApps.associateBy { it.packageName }
        val pinnedHomeApps = prefs.pinnedHomePackages.mapNotNull { appsByPkg[it] }

        LauncherUiState(
            todos = prod.todos,
            habits = prod.habits,
            notes = prod.notes,
            currentEpochDay = prod.epochDay,
            visibleApps = visible,
            hiddenApps = hidden,
            allApps = allApps,
            pinnedHomeApps = pinnedHomeApps,
            hostedWidgets = prefs.hostedWidgets,
            swipeLeftApp = prefs.swipeLeftPackage?.let { appsByPkg[it] },
            swipeRightApp = prefs.swipeRightPackage?.let { appsByPkg[it] },
            wallpaperUri = prefs.wallpaperUri,
            activeSheet = ui.activeSheet,
            isDrawerOpen = ui.isDrawerOpen,
            launchChallenge = ui.launchChallenge,
            statusMessage = ui.statusMessage,
            systemStatus = sysStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        refreshInstalledApps()
        refreshSystemStatus()
        syncHabitsAndPruneWidgets()
        observeMidnightRollover()
    }

    private fun syncHabitsAndPruneWidgets() {
        viewModelScope.launch {
            productivityRepository.syncHabitsForNewDay(currentEpochDay.value)
        }
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs: LauncherPreferences ->
                val orphans = withContext(Dispatchers.Default) {
                    widgetController.findOrphanedWidgetIds(prefs.hostedWidgets)
                }
                if (orphans.isNotEmpty()) {
                    preferencesRepository.removeWidgets(orphans)
                }
            }
        }
    }

    private fun observeMidnightRollover() {
        viewModelScope.launch {
            while (isActive) {
                val zone = ZoneId.systemDefault()
                val now = System.currentTimeMillis()
                val nextMidnightMillis = LocalDate.now(zone)
                    .plusDays(1)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
                val delayMs = (nextMidnightMillis - now + 300L).coerceAtLeast(1_000L)
                delay(delayMs)
                refreshDayIfChanged()
            }
        }
    }

    fun refreshDayIfChanged() {
        val today = LocalDate.now().toEpochDay()
        if (currentEpochDay.value != today) {
            currentEpochDay.value = today
        }
        viewModelScope.launch {
            productivityRepository.syncHabitsForNewDay(today)
        }
    }

    fun refreshSystemStatus(batteryIntent: Intent? = null) {
        val (timeText, dateText) = systemStatusRepository.readClockAndDate()
        val (batteryPercent, isCharging) = systemStatusRepository.readBatteryFromIntent(batteryIntent)
        systemStatusState.update {
            it.copy(
                timeText = timeText,
                dateText = dateText,
                batteryPercent = batteryPercent,
                isCharging = isCharging
            )
        }
        viewModelScope.launch {
            val (hasAccess, screenTimeText) = systemStatusRepository.queryTodayScreenTime()
            systemStatusState.update {
                it.copy(
                    hasUsageAccess = hasAccess,
                    todayScreenTimeText = screenTimeText
                )
            }
        }
    }

    fun updateBatteryStatus(batteryIntent: Intent?) {
        val (batteryPercent, isCharging) = systemStatusRepository.readBatteryFromIntent(batteryIntent)
        systemStatusState.update {
            it.copy(
                batteryPercent = batteryPercent,
                isCharging = isCharging
            )
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val installedPackages = installedAppsRepository.refreshInstalledApps()
            if (installedPackages.isNotEmpty()) {
                preferencesRepository.prunePinnedHomePackages(installedPackages)
            }
        }
    }

    fun onPackageRemoved(packageName: String) {
        viewModelScope.launch {
            preferencesRepository.unpinHomeApp(packageName)
        }
    }

    fun openDrawer() {
        transientState.update { it.copy(isDrawerOpen = true, activeSheet = null) }
    }

    fun closeDrawer() {
        transientState.update { it.copy(isDrawerOpen = false) }
    }

    fun openSheet(sheet: HomeSheet) {
        transientState.update { it.copy(activeSheet = sheet) }
    }

    fun closeSheet() {
        transientState.update { it.copy(activeSheet = null) }
    }

    fun clearStatusMessage() {
        transientState.update { it.copy(statusMessage = null) }
    }

    fun showStatusMessage(message: String) {
        transientState.update { it.copy(statusMessage = message) }
    }

    fun requestAppLaunch(app: AppItem) {
        val code = Random.nextInt(1000, 10000).toString()
        transientState.update {
            it.copy(
                launchChallenge = LaunchChallenge(
                    packageName = app.packageName,
                    appName = app.displayName,
                    code = code
                )
            )
        }
    }

    fun triggerSwipeLeft() {
        val target = uiState.value.swipeLeftApp
        if (target != null) {
            requestAppLaunch(target)
        } else {
            showStatusMessage("Swipe Left app not set. Long-press home screen to assign.")
        }
    }

    fun triggerSwipeRight() {
        val target = uiState.value.swipeRightApp
        if (target != null) {
            requestAppLaunch(target)
        } else {
            showStatusMessage("Swipe Right app not set. Long-press home screen to assign.")
        }
    }

    fun dismissLaunchChallenge() {
        transientState.update { it.copy(launchChallenge = null) }
    }

    fun completeLaunchChallenge() {
        val challenge = transientState.value.launchChallenge ?: return
        transientState.update { it.copy(launchChallenge = null, isDrawerOpen = false) }
        val launched = installedAppsRepository.launchApp(challenge.packageName)
        if (!launched) {
            showStatusMessage("Unable to launch ${challenge.appName}")
        }
    }

    // Productivity: To-Do
    fun addTodo(title: String) {
        viewModelScope.launch { productivityRepository.addTodo(title) }
    }

    fun toggleTodo(todo: TodoEntity) {
        viewModelScope.launch { productivityRepository.toggleTodo(todo) }
    }

    fun deleteTodo(todo: TodoEntity) {
        viewModelScope.launch { productivityRepository.deleteTodo(todo) }
    }

    // Productivity: Habits
    fun addHabit(name: String) {
        viewModelScope.launch { productivityRepository.addHabit(name) }
    }

    fun toggleHabitToday(habit: HabitEntity) {
        viewModelScope.launch {
            productivityRepository.toggleHabitForDay(habit, currentEpochDay.value)
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch { productivityRepository.deleteHabit(habit) }
    }

    // Productivity: Notes
    suspend fun createNoteAndReturnId(): Long {
        return productivityRepository.createNote()
    }

    fun saveNote(noteId: Long, title: String, content: String) {
        viewModelScope.launch { productivityRepository.saveNote(noteId, title, content) }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch { productivityRepository.deleteNote(note) }
    }

    fun deleteNoteById(noteId: Long) {
        viewModelScope.launch { productivityRepository.deleteNoteById(noteId) }
    }

    // App management
    fun renameApp(packageName: String, newName: String?) {
        viewModelScope.launch { installedAppsRepository.renameApp(packageName, newName) }
    }

    fun setAppHidden(packageName: String, hidden: Boolean) {
        viewModelScope.launch { installedAppsRepository.setAppHidden(packageName, hidden) }
    }

    fun openAppInfo(packageName: String) {
        installedAppsRepository.openAppInfo(packageName)
    }

    fun uninstallApp(packageName: String) {
        installedAppsRepository.uninstallApp(packageName)
    }

    // Pinned Home Apps
    fun unpinHomeApp(packageName: String) {
        viewModelScope.launch { preferencesRepository.unpinHomeApp(packageName) }
    }

    fun togglePinnedHomeApp(packageName: String) {
        viewModelScope.launch { preferencesRepository.togglePinnedHomeApp(packageName) }
    }

    fun movePinnedHomeApp(packageName: String, delta: Int) {
        viewModelScope.launch { preferencesRepository.movePinnedHomeApp(packageName, delta) }
    }

    // Preferences: Swipes
    fun setSwipeLeftPackage(packageName: String?) {
        viewModelScope.launch { preferencesRepository.setSwipeLeftPackage(packageName) }
    }

    fun setSwipeRightPackage(packageName: String?) {
        viewModelScope.launch { preferencesRepository.setSwipeRightPackage(packageName) }
    }

    // Widgets
    fun onWidgetAdded(appWidgetId: Int) {
        viewModelScope.launch {
            preferencesRepository.addWidget(appWidgetId)
        }
    }

    fun resizeWidget(appWidgetId: Int, deltaDp: Int) {
        val current = uiState.value.hostedWidgets.find { it.appWidgetId == appWidgetId } ?: return
        viewModelScope.launch {
            preferencesRepository.updateWidgetHeight(appWidgetId, current.heightDp + deltaDp)
        }
    }

    fun setWidgetHeight(appWidgetId: Int, heightDp: Int) {
        viewModelScope.launch {
            preferencesRepository.updateWidgetHeight(appWidgetId, heightDp)
        }
    }

    fun updateWidgetGeometry(
        appWidgetId: Int,
        offsetXDp: Float,
        offsetYDp: Float,
        widthDp: Int,
        heightDp: Int
    ) {
        viewModelScope.launch {
            preferencesRepository.updateWidgetGeometry(
                appWidgetId = appWidgetId,
                offsetXDp = offsetXDp,
                offsetYDp = offsetYDp,
                widthDp = widthDp,
                heightDp = heightDp
            )
        }
    }

    fun removeWidget(appWidgetId: Int) {
        widgetController.deleteWidgetId(appWidgetId)
        viewModelScope.launch {
            preferencesRepository.removeWidget(appWidgetId)
        }
    }

    // Wallpaper
    fun applyWallpaperFromUri(sourceUri: Uri) {
        viewModelScope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                try {
                    val targetFile = File(appContext.filesDir, "custom_wallpaper.jpg")
                    appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                        targetFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: return@withContext null

                    targetFile.inputStream().use { stream ->
                        WallpaperManager.getInstance(appContext).setStream(stream)
                    }
                    Uri.fromFile(targetFile).toString()
                } catch (_: Exception) {
                    null
                }
            }
            if (savedUri != null) {
                preferencesRepository.setWallpaperUri(savedUri)
                showStatusMessage("Wallpaper updated")
            } else {
                showStatusMessage("Could not apply selected wallpaper")
            }
        }
    }

    fun resetWallpaperToAmoledBlack() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                try {
                    File(appContext.filesDir, "custom_wallpaper.jpg").delete()
                } catch (_: Exception) {
                }
            }
            preferencesRepository.setWallpaperUri(null)
            showStatusMessage("Reset to pure black (#000000)")
        }
    }

    class Factory(
        private val appContext: Context,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                appContext = appContext,
                preferencesRepository = container.preferencesRepository,
                productivityRepository = container.productivityRepository,
                installedAppsRepository = container.installedAppsRepository,
                systemStatusRepository = container.systemStatusRepository,
                widgetController = container.appWidgetController
            ) as T
        }
    }
}
