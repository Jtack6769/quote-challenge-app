package com.example.data.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.TidySweepApp
import com.example.data.db.SweepHistoryEntity
import com.example.data.scanner.FormatUtils

class SweepWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TidySweepApp ?: return Result.failure()
        val prefs = app.container.preferencesRepository.getOnce()
        val folders = app.container.localRepository.getWatchedFoldersOnce()
        val ignored = app.container.localRepository.getIgnoredGroupKeysOnce()
        val trigger = inputData.getString(SweepScheduler.KEY_TRIGGER_TYPE) ?: "Scheduled"

        val now = System.currentTimeMillis()
        app.container.preferencesRepository.recordLastScheduledRun(now)

        val scanResult = app.container.folderScanner.scanWatchedFolders(
            folders = folders,
            includeSubfolders = prefs.includeSubfolders,
            detectCopyNames = prefs.detectCopyNames,
            ignoredGroupKeys = ignored,
        )
        val summary = scanResult.first
        scanResult.second.forEach { (uri, count) ->
            app.container.localRepository.updateFolderStats(uri, now, count)
        }

        val binItems = app.container.localRepository.getTidyBinOnce()
        val overdueBinCount = binItems.count {
            FormatUtils.ageInDays(it.trashedAtMillis, now) >= prefs.trashMaxAgeDays
        }

        val totalTrashWaiting = summary.foundTrashFiles.size + overdueBinCount
        app.container.localRepository.recordSweep(
            SweepHistoryEntity(
                timestampMillis = now,
                triggerType = trigger,
                filesScanned = summary.totalFilesScanned,
                duplicatesFound = summary.duplicateExtraCount,
                extrasCleaned = 0,
                docsFound = summary.looseDocs.size,
                docsSorted = 0,
                trashFound = totalTrashWaiting,
                bytesReclaimed = 0L,
            ),
        )

        if (prefs.notifyAfterSweep) {
            postSummaryNotification(
                duplicateExtras = summary.duplicateExtraCount,
                looseDocs = summary.looseDocs.size,
                staleTrash = totalTrashWaiting,
                reclaimableBytes = summary.duplicateExtraBytes + summary.foundTrashBytes,
            )
        }

        return Result.success()
    }

    private fun postSummaryNotification(
        duplicateExtras: Int,
        looseDocs: Int,
        staleTrash: Int,
        reclaimableBytes: Long,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val parts = mutableListOf<String>()
        if (duplicateExtras > 0) parts.add("$duplicateExtras duplicate ${if (duplicateExtras == 1) "copy" else "copies"}")
        if (staleTrash > 0) parts.add("$staleTrash stale trash ${if (staleTrash == 1) "item" else "items"}")
        if (looseDocs > 0) parts.add("$looseDocs loose ${if (looseDocs == 1) "doc" else "docs"}")

        val title = if (parts.isEmpty()) {
            applicationContext.getString(R.string.notification_title_clean)
        } else {
            applicationContext.getString(R.string.notification_title_findings)
        }
        val body = if (parts.isEmpty()) {
            "No duplicate photos or stale trash waiting right now."
        } else {
            val sizeSuffix = if (reclaimableBytes > 0L) " (${FormatUtils.formatBytes(reclaimableBytes)})" else ""
            "Found ${parts.joinToString(", ")}$sizeSuffix. Tap to review."
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, TidySweepApp.SWEEP_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(2001, notification)
        }
    }
}
