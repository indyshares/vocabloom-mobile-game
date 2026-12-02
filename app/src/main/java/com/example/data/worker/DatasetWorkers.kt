package com.example.data.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.EnglishFlashcardApplication
import com.example.R
import com.example.domain.model.UpdateCheckState
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object UpdateNotifier {
    const val CHANNEL_ID = "dataset_updates"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Vocabulary Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when a new verified vocabulary dataset is ready to download."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun notifyUpdateAvailable(context: Context, version: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("New Vocabulary Pack Ready")
            .setContentText("Dataset v$version is available to download in Updates.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1001, notification)
    }
}

class DatasetCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? EnglishFlashcardApplication ?: return Result.success()
        val settings = app.container.settingsRepository.settings.first()
        if (!settings.autoCheckUpdates) return Result.success()

        val state = app.container.datasetRepository.checkForUpdates()
        if (state is UpdateCheckState.UpdateAvailable && state.isCompatible) {
            if (settings.notificationsEnabled) {
                UpdateNotifier.notifyUpdateAvailable(applicationContext, state.manifest.datasetVersion)
            }
            if (settings.autoDownloadUpdates) {
                DatasetWorkScheduler.enqueueDownload(
                    applicationContext,
                    wifiOnly = settings.wifiOnlyDownloads
                )
            }
        }
        return Result.success()
    }
}

class DatasetDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? EnglishFlashcardApplication ?: return Result.failure()
        val currentState = app.container.datasetRepository.checkForUpdates()
        if (currentState is UpdateCheckState.UpdateAvailable && currentState.isCompatible) {
            app.container.datasetRepository.downloadAndInstallUpdate(currentState.manifest)
            val resultState = app.container.datasetRepository.updateState.value
            return if (resultState is UpdateCheckState.Installed) {
                Result.success(workDataOf("installed_version" to currentState.manifest.datasetVersion))
            } else {
                Result.retry()
            }
        }
        return Result.success()
    }
}

object DatasetWorkScheduler {
    private const val PERIODIC_CHECK_NAME = "periodic_dataset_check"
    private const val ONE_TIME_DOWNLOAD_NAME = "one_time_dataset_download"

    fun schedulePeriodicCheck(context: Context) {
        try {
            val wm = WorkManager.getInstance(context)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<DatasetCheckWorker>(1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                PERIODIC_CHECK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (_: IllegalStateException) {
            // WorkManager may not be initialized in isolated unit test environments
        }
    }

    fun enqueueDownload(context: Context, wifiOnly: Boolean) {
        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .setRequiresStorageNotLow(true)
            .build()
        val request = OneTimeWorkRequestBuilder<DatasetDownloadWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            ONE_TIME_DOWNLOAD_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
