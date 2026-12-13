package com.lucher.launcher.widget

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import com.lucher.launcher.data.preferences.HostedWidgetConfig

data class WidgetProviderItem(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appName: String
)

class AppWidgetController(private val appContext: Context) {

    companion object {
        const val APPWIDGET_HOST_ID = 1024
        const val REQUEST_CONFIGURE_WIDGET = 9001
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(appContext, APPWIDGET_HOST_ID)

    @Volatile
    private var isListening = false

    fun startListening() {
        if (isListening) return
        try {
            appWidgetHost.startListening()
            isListening = true
        } catch (_: Exception) {
            isListening = false
        }
    }

    fun stopListening() {
        if (!isListening) return
        try {
            appWidgetHost.stopListening()
        } catch (_: Exception) {
        } finally {
            isListening = false
        }
    }

    fun allocateWidgetId(): Int {
        return appWidgetHost.allocateAppWidgetId()
    }

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    fun getWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        return try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        } catch (_: Exception) {
            null
        }
    }

    fun createPickIntent(appWidgetId: Int): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putParcelableArrayListExtra(AppWidgetManager.EXTRA_CUSTOM_INFO, ArrayList<AppWidgetProviderInfo>())
            putParcelableArrayListExtra(AppWidgetManager.EXTRA_CUSTOM_EXTRAS, ArrayList<Bundle>())
        }
    }

    fun bindIfAllowed(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return try {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        }
    }

    fun startConfigureActivity(activity: Activity, appWidgetId: Int): Boolean {
        return try {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                REQUEST_CONFIGURE_WIDGET,
                null
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createHostView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? {
        return try {
            appWidgetHost.createView(context, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getInstalledProviders(): List<WidgetProviderItem> {
        val pm: PackageManager = appContext.packageManager
        val providers = try {
            appWidgetManager.installedProviders
        } catch (_: Exception) {
            emptyList()
        }
        return providers.map { info ->
            val widgetLabel = info.loadLabel(pm).toString().ifBlank { info.provider.shortClassName }
            val appName = try {
                val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            } catch (_: Exception) {
                info.provider.packageName
            }
            WidgetProviderItem(
                info = info,
                label = widgetLabel,
                appName = appName
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, WidgetProviderItem::appName)
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    fun findOrphanedWidgetIds(configs: List<HostedWidgetConfig>): Set<Int> {
        val orphans = mutableSetOf<Int>()
        for (config in configs) {
            if (getWidgetInfo(config.appWidgetId) == null) {
                deleteWidgetId(config.appWidgetId)
                orphans.add(config.appWidgetId)
            }
        }
        return orphans
    }
}
