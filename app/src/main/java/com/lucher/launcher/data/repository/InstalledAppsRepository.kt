package com.lucher.launcher.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.lucher.launcher.data.local.dao.AppCustomizationDao
import com.lucher.launcher.data.local.entity.AppCustomizationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

data class RawInstalledApp(
    val packageName: String,
    val originalLabel: String,
    val isSystemApp: Boolean
)

data class AppItem(
    val packageName: String,
    val originalLabel: String,
    val customName: String?,
    val isHidden: Boolean,
    val isSystemApp: Boolean
) {
    val displayName: String
        get() = customName?.takeIf { it.isNotBlank() } ?: originalLabel
}

class InstalledAppsRepository(
    private val context: Context,
    private val customizationDao: AppCustomizationDao
) {
    private val packageManager: PackageManager = context.packageManager
    private val installedAppsRaw = MutableStateFlow<List<RawInstalledApp>>(emptyList())

    val allAppsFlow: Flow<List<AppItem>> = combine(
        installedAppsRaw,
        customizationDao.observeAll()
    ) { installed, customizations ->
        val customByPkg = customizations.associateBy { it.packageName }
        installed
            .map { raw ->
                val custom = customByPkg[raw.packageName]
                AppItem(
                    packageName = raw.packageName,
                    originalLabel = raw.originalLabel,
                    customName = custom?.customName,
                    isHidden = custom?.isHidden == true,
                    isSystemApp = raw.isSystemApp
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
    }

    suspend fun refreshInstalledApps(): Set<String> {
        val apps = withContext(Dispatchers.IO) {
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launcherIntent, 0)
            }

            resolveInfos
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(packageManager).toString().trim()
                        .takeIf { it.isNotEmpty() } ?: pkg
                    val appFlags = info.activityInfo?.applicationInfo?.flags ?: 0
                    val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appFlags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    RawInstalledApp(
                        packageName = pkg,
                        originalLabel = label,
                        isSystemApp = isSystem
                    )
                }
                .distinctBy { it.packageName }
        }
        installedAppsRaw.value = apps
        return apps.mapTo(HashSet(apps.size)) { it.packageName }
    }

    suspend fun renameApp(packageName: String, newName: String?) {
        val trimmed = newName?.trim()?.takeIf { it.isNotEmpty() }
        val existing = customizationDao.getByPackage(packageName)
        if (trimmed == null && (existing == null || !existing.isHidden)) {
            customizationDao.deleteByPackage(packageName)
        } else {
            customizationDao.upsert(
                AppCustomizationEntity(
                    packageName = packageName,
                    customName = trimmed,
                    isHidden = existing?.isHidden ?: false
                )
            )
        }
    }

    suspend fun setAppHidden(packageName: String, hidden: Boolean) {
        val existing = customizationDao.getByPackage(packageName)
        if (!hidden && existing?.customName.isNullOrBlank()) {
            customizationDao.deleteByPackage(packageName)
        } else {
            customizationDao.upsert(
                AppCustomizationEntity(
                    packageName = packageName,
                    customName = existing?.customName,
                    isHidden = hidden
                )
            )
        }
    }

    fun launchApp(packageName: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
