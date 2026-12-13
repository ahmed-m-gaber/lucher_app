package com.lucher.launcher

import android.app.Application
import com.lucher.launcher.data.local.LucherDatabase
import com.lucher.launcher.data.preferences.LauncherPreferencesRepository
import com.lucher.launcher.data.repository.InstalledAppsRepository
import com.lucher.launcher.data.repository.ProductivityRepository
import com.lucher.launcher.data.repository.SystemStatusRepository
import com.lucher.launcher.widget.AppWidgetController

class AppContainer(application: Application) {
    private val database: LucherDatabase by lazy {
        LucherDatabase.getInstance(application)
    }

    val preferencesRepository: LauncherPreferencesRepository by lazy {
        LauncherPreferencesRepository(application)
    }

    val productivityRepository: ProductivityRepository by lazy {
        ProductivityRepository(
            todoDao = database.todoDao(),
            habitDao = database.habitDao(),
            noteDao = database.noteDao()
        )
    }

    val installedAppsRepository: InstalledAppsRepository by lazy {
        InstalledAppsRepository(
            context = application,
            customizationDao = database.appCustomizationDao()
        )
    }

    val appWidgetController: AppWidgetController by lazy {
        AppWidgetController(application)
    }

    val systemStatusRepository: SystemStatusRepository by lazy {
        SystemStatusRepository(application)
    }
}

class LucherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
