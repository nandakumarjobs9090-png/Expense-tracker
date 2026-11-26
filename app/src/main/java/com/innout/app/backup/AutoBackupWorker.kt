package com.innout.app.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.innout.app.data.AutoBackupSchedule
import com.innout.app.data.InNOutRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = InNOutRepository.get(applicationContext).settings
        if (settings.autoBackupSchedule.value == AutoBackupSchedule.OFF) {
            return Result.success()
        }
        return BackupScheduler.performBackup(applicationContext).fold(
            onSuccess = { Result.success() },
            onFailure = { if (runAttemptCount < 2) Result.retry() else Result.failure() },
        )
    }
}

object BackupScheduler {
    private const val UNIQUE_WORK_NAME = "innout_scheduled_auto_backup"
    private const val SNAPSHOT_PREFIX = "IN-N-OUT-Backup-"
    private const val LATEST_FILE_NAME = "IN-N-OUT-AutoBackup-Latest.json"
    private const val MAX_SNAPSHOTS = 7

    fun syncSchedule(context: Context, schedule: AutoBackupSchedule) {
        val manager = WorkManager.getInstance(context.applicationContext)
        if (schedule == AutoBackupSchedule.OFF) {
            manager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
            schedule.intervalDays,
            TimeUnit.DAYS,
        ).build()
        manager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    suspend fun performBackup(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val repository = InNOutRepository.get(appContext)
        val settings = repository.settings
        val rawUri = settings.autoBackupTreeUri.value

        return@withContext runCatching {
            val jsonText = repository.exportJson()
            val datedName = "$SNAPSHOT_PREFIX${LocalDate.now()}.json"

            if (rawUri.isNullOrBlank()) {
                val backupDir = localBackupDir(appContext)
                writeLocalSnapshotFiles(backupDir, datedName, jsonText)
                val okMsg = "Saved $datedName (app backups folder)"
                settings.recordAutoBackupResult(System.currentTimeMillis(), okMsg)
                return@runCatching okMsg
            }

            val treeUri = Uri.parse(rawUri)
            val folder = DocumentFile.fromTreeUri(appContext, treeUri)
                ?: error("Selected backup folder is unavailable")
            if (!folder.canWrite()) {
                error("Missing write permission for backup folder")
            }

            writeOrReplace(appContext, folder, LATEST_FILE_NAME, jsonText)
            writeOrReplace(appContext, folder, datedName, jsonText)
            pruneOldSnapshots(folder)

            val okMsg = "Saved $datedName"
            settings.recordAutoBackupResult(System.currentTimeMillis(), okMsg)
            okMsg
        }.onFailure { err ->
            settings.recordAutoBackupResult(
                System.currentTimeMillis(),
                "Failed: ${err.message ?: "unknown error"}",
            )
        }
    }

    fun localBackupDir(context: Context): File {
        val base = context.getExternalFilesDir("backups") ?: File(context.filesDir, "backups")
        if (!base.exists()) base.mkdirs()
        return base
    }

    internal fun writeLocalSnapshotFiles(
        dir: File,
        datedName: String,
        content: String,
        maxSnapshots: Int = MAX_SNAPSHOTS,
    ) {
        if (!dir.exists()) dir.mkdirs()
        File(dir, LATEST_FILE_NAME).writeText(content)
        File(dir, datedName).writeText(content)
        pruneLocalSnapshots(dir, maxSnapshots)
    }

    internal fun pruneLocalSnapshots(dir: File, maxSnapshots: Int = MAX_SNAPSHOTS) {
        val snapshots = dir.listFiles()
            ?.filter { file ->
                file.isFile &&
                    file.name.startsWith(SNAPSHOT_PREFIX) &&
                    file.name.endsWith(".json")
            }
            ?.sortedByDescending { it.name }
            ?: return

        for (stale in snapshots.drop(maxSnapshots)) {
            stale.delete()
        }
    }

    private fun writeOrReplace(
        context: Context,
        folder: DocumentFile,
        fileName: String,
        content: String,
    ) {
        folder.findFile(fileName)?.delete()
        val file = folder.createFile("application/json", fileName)
            ?: error("Could not create $fileName")
        context.contentResolver.openOutputStream(file.uri, "wt")?.bufferedWriter()?.use {
            it.write(content)
        } ?: error("Could not write $fileName")
    }

    private fun pruneOldSnapshots(folder: DocumentFile) {
        val snapshots = folder.listFiles()
            .filter { file ->
                val name = file.name.orEmpty()
                name.startsWith(SNAPSHOT_PREFIX) && name.endsWith(".json")
            }
            .sortedByDescending { it.name.orEmpty() }

        for (stale in snapshots.drop(MAX_SNAPSHOTS)) {
            stale.delete()
        }
    }
}
