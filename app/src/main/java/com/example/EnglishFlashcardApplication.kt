package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.worker.DatasetWorkScheduler
import com.example.data.worker.UpdateNotifier
import com.example.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class EnglishFlashcardApplication : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        UpdateNotifier.ensureChannel(this)
        appScope.launch {
            runCatching { container.datasetRepository.ensureStarterDatasetInstalled() }
            runCatching { container.gamificationRepository.ensureLocalProfile() }
        }
        DatasetWorkScheduler.schedulePeriodicCheck(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::container.isInitialized) {
            container.onTrimMemory(level)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (::container.isInitialized) {
            container.onLowMemory()
        }
    }
}
