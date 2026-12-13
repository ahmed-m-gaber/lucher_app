package com.lucher.launcher.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lucher_launcher_prefs"
)

data class HostedWidgetConfig(
    val appWidgetId: Int,
    val heightDp: Int = DEFAULT_HEIGHT_DP,
    val widthDp: Int = DEFAULT_WIDTH_DP,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f
) {
    companion object {
        const val DEFAULT_WIDTH_DP = 320
        const val DEFAULT_HEIGHT_DP = 180
        const val MIN_WIDTH_DP = 96
        const val MAX_WIDTH_DP = 640
        const val MIN_HEIGHT_DP = 72
        const val MAX_HEIGHT_DP = 640
    }
}

data class LauncherPreferences(
    val hostedWidgets: List<HostedWidgetConfig> = emptyList(),
    val pinnedHomePackages: List<String> = emptyList(),
    val swipeLeftPackage: String? = null,
    val swipeRightPackage: String? = null,
    val wallpaperUri: String? = null
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val WIDGETS = stringPreferencesKey("hosted_widgets")
        val PINNED_HOME_APPS = stringPreferencesKey("pinned_home_apps")
        val SWIPE_LEFT_PACKAGE = stringPreferencesKey("swipe_left_package")
        val SWIPE_RIGHT_PACKAGE = stringPreferencesKey("swipe_right_package")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        LauncherPreferences(
            hostedWidgets = decodeWidgets(prefs[Keys.WIDGETS]),
            pinnedHomePackages = decodePackageList(prefs[Keys.PINNED_HOME_APPS]),
            swipeLeftPackage = prefs[Keys.SWIPE_LEFT_PACKAGE]?.takeIf { it.isNotBlank() },
            swipeRightPackage = prefs[Keys.SWIPE_RIGHT_PACKAGE]?.takeIf { it.isNotBlank() },
            wallpaperUri = prefs[Keys.WALLPAPER_URI]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun addWidget(
        appWidgetId: Int,
        widthDp: Int = HostedWidgetConfig.DEFAULT_WIDTH_DP,
        heightDp: Int = HostedWidgetConfig.DEFAULT_HEIGHT_DP
    ) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeWidgets(prefs[Keys.WIDGETS]).toMutableList()
            if (current.none { it.appWidgetId == appWidgetId }) {
                // Stagger new widgets vertically below existing ones so they don't overlap immediately.
                val nextY = if (current.isEmpty()) {
                    0f
                } else {
                    current.maxOf { it.offsetYDp + it.heightDp + 12f }.coerceAtMost(320f)
                }
                current.add(
                    HostedWidgetConfig(
                        appWidgetId = appWidgetId,
                        heightDp = heightDp.coerceIn(
                            HostedWidgetConfig.MIN_HEIGHT_DP,
                            HostedWidgetConfig.MAX_HEIGHT_DP
                        ),
                        widthDp = widthDp.coerceIn(
                            HostedWidgetConfig.MIN_WIDTH_DP,
                            HostedWidgetConfig.MAX_WIDTH_DP
                        ),
                        offsetXDp = 0f,
                        offsetYDp = nextY
                    )
                )
            }
            prefs[Keys.WIDGETS] = encodeWidgets(current)
        }
    }

    suspend fun removeWidget(appWidgetId: Int) {
        context.launcherDataStore.edit { prefs ->
            val updated = decodeWidgets(prefs[Keys.WIDGETS])
                .filterNot { it.appWidgetId == appWidgetId }
            prefs[Keys.WIDGETS] = encodeWidgets(updated)
        }
    }

    suspend fun removeWidgets(appWidgetIds: Set<Int>) {
        if (appWidgetIds.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val updated = decodeWidgets(prefs[Keys.WIDGETS])
                .filterNot { it.appWidgetId in appWidgetIds }
            prefs[Keys.WIDGETS] = encodeWidgets(updated)
        }
    }

    suspend fun updateWidgetHeight(appWidgetId: Int, heightDp: Int) {
        val clamped = heightDp.coerceIn(
            HostedWidgetConfig.MIN_HEIGHT_DP,
            HostedWidgetConfig.MAX_HEIGHT_DP
        )
        context.launcherDataStore.edit { prefs ->
            val updated = decodeWidgets(prefs[Keys.WIDGETS]).map { widget ->
                if (widget.appWidgetId == appWidgetId) widget.copy(heightDp = clamped) else widget
            }
            prefs[Keys.WIDGETS] = encodeWidgets(updated)
        }
    }

    suspend fun updateWidgetGeometry(
        appWidgetId: Int,
        offsetXDp: Float,
        offsetYDp: Float,
        widthDp: Int,
        heightDp: Int
    ) {
        val clampedWidth = widthDp.coerceIn(
            HostedWidgetConfig.MIN_WIDTH_DP,
            HostedWidgetConfig.MAX_WIDTH_DP
        )
        val clampedHeight = heightDp.coerceIn(
            HostedWidgetConfig.MIN_HEIGHT_DP,
            HostedWidgetConfig.MAX_HEIGHT_DP
        )
        val clampedX = offsetXDp.coerceAtLeast(0f)
        val clampedY = offsetYDp.coerceAtLeast(0f)
        context.launcherDataStore.edit { prefs ->
            val updated = decodeWidgets(prefs[Keys.WIDGETS]).map { widget ->
                if (widget.appWidgetId == appWidgetId) {
                    widget.copy(
                        offsetXDp = clampedX,
                        offsetYDp = clampedY,
                        widthDp = clampedWidth,
                        heightDp = clampedHeight
                    )
                } else {
                    widget
                }
            }
            prefs[Keys.WIDGETS] = encodeWidgets(updated)
        }
    }

    suspend fun setSwipeLeftPackage(packageName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(Keys.SWIPE_LEFT_PACKAGE)
            } else {
                prefs[Keys.SWIPE_LEFT_PACKAGE] = packageName
            }
        }
    }

    suspend fun setSwipeRightPackage(packageName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(Keys.SWIPE_RIGHT_PACKAGE)
            } else {
                prefs[Keys.SWIPE_RIGHT_PACKAGE] = packageName
            }
        }
    }

    suspend fun setWallpaperUri(uri: String?) {
        context.launcherDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.WALLPAPER_URI)
            } else {
                prefs[Keys.WALLPAPER_URI] = uri
            }
        }
    }

    suspend fun pinHomeApp(packageName: String) {
        if (packageName.isBlank()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodePackageList(prefs[Keys.PINNED_HOME_APPS]).toMutableList()
            if (packageName !in current) {
                current.add(packageName)
                prefs[Keys.PINNED_HOME_APPS] = encodePackageList(current)
            }
        }
    }

    suspend fun unpinHomeApp(packageName: String) {
        if (packageName.isBlank()) return
        context.launcherDataStore.edit { prefs ->
            val updated = decodePackageList(prefs[Keys.PINNED_HOME_APPS])
                .filterNot { it == packageName }
            prefs[Keys.PINNED_HOME_APPS] = encodePackageList(updated)
        }
    }

    suspend fun togglePinnedHomeApp(packageName: String) {
        if (packageName.isBlank()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodePackageList(prefs[Keys.PINNED_HOME_APPS]).toMutableList()
            if (packageName in current) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.PINNED_HOME_APPS] = encodePackageList(current)
        }
    }

    suspend fun movePinnedHomeApp(packageName: String, delta: Int) {
        if (delta == 0) return
        context.launcherDataStore.edit { prefs ->
            val current = decodePackageList(prefs[Keys.PINNED_HOME_APPS]).toMutableList()
            val index = current.indexOf(packageName)
            if (index == -1) return@edit
            val targetIndex = (index + delta).coerceIn(0, current.lastIndex)
            if (targetIndex == index) return@edit
            current.removeAt(index)
            current.add(targetIndex, packageName)
            prefs[Keys.PINNED_HOME_APPS] = encodePackageList(current)
        }
    }

    suspend fun prunePinnedHomePackages(installedPackages: Set<String>) {
        if (installedPackages.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodePackageList(prefs[Keys.PINNED_HOME_APPS])
            val filtered = current.filter { it in installedPackages }
            if (filtered.size != current.size) {
                prefs[Keys.PINNED_HOME_APPS] = encodePackageList(filtered)
            }
        }
    }

    private fun decodePackageList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    private fun encodePackageList(packages: List<String>): String {
        return packages.distinct().joinToString(",")
    }

    private fun decodeWidgets(raw: String?): List<HostedWidgetConfig> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",")
            .mapIndexedNotNull { index, entry ->
                val parts = entry.split(":")
                val id = parts.getOrNull(0)?.toIntOrNull() ?: return@mapIndexedNotNull null
                val height = parts.getOrNull(1)?.toIntOrNull()
                    ?: HostedWidgetConfig.DEFAULT_HEIGHT_DP
                val width = parts.getOrNull(2)?.toIntOrNull()
                    ?: HostedWidgetConfig.DEFAULT_WIDTH_DP
                val offsetX = parts.getOrNull(3)?.toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
                val offsetY = parts.getOrNull(4)?.toFloatOrNull()?.coerceAtLeast(0f)
                    ?: (index * (HostedWidgetConfig.DEFAULT_HEIGHT_DP + 12f))
                HostedWidgetConfig(
                    appWidgetId = id,
                    heightDp = height.coerceIn(
                        HostedWidgetConfig.MIN_HEIGHT_DP,
                        HostedWidgetConfig.MAX_HEIGHT_DP
                    ),
                    widthDp = width.coerceIn(
                        HostedWidgetConfig.MIN_WIDTH_DP,
                        HostedWidgetConfig.MAX_WIDTH_DP
                    ),
                    offsetXDp = offsetX,
                    offsetYDp = offsetY
                )
            }
            .distinctBy { it.appWidgetId }
    }

    private fun encodeWidgets(widgets: List<HostedWidgetConfig>): String {
        return widgets.joinToString(",") {
            "${it.appWidgetId}:${it.heightDp}:${it.widthDp}:${it.offsetXDp}:${it.offsetYDp}"
        }
    }
}
