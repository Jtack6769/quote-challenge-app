package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.db.TidyLocalRepository
import com.example.data.db.TidySweepDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.data.scanner.FolderScanner

class AppContainer(application: Application) {
    private val database: TidySweepDatabase by lazy { TidySweepDatabase.getInstance(application) }
    val localRepository: TidyLocalRepository by lazy { TidyLocalRepository(database.tidyDao()) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(application) }
    val folderScanner: FolderScanner by lazy { FolderScanner(application) }
}

class TidySweepApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SWEEP_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val SWEEP_CHANNEL_ID = "tidysweep_summaries"
    }
}
