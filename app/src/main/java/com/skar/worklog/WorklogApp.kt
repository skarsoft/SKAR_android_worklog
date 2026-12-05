package com.skar.worklog

import android.app.Application
import android.content.Context
import com.skar.worklog.data.EntryRepository
import com.skar.worklog.data.WorklogDatabase
import com.skar.worklog.location.LocationProvider
import com.skar.worklog.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class WorklogApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency container; lives as long as the process. */
class AppContainer(context: Context) {
    /** For work that must outlive a screen, like saving or attaching a late location fix. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val entries = EntryRepository(WorklogDatabase.create(context).entryDao())
    val settings = SettingsRepository(context)
    val location = LocationProvider(context)
}
