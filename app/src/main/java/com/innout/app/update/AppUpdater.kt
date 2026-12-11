package com.innout.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

sealed interface InstallUpdateState {
    data object Idle : InstallUpdateState
    data class Downloading(val progress: Float?) : InstallUpdateState
    data object NeedsInstallPermission : InstallUpdateState
    data object InstallerLaunched : InstallUpdateState
    data class Error(val message: String) : InstallUpdateState
}

/**
 * Downloads an APK update to app cache with progress reporting, validates that the archive
 * belongs to this package, and launches Android's in-app package installer sheet.
 */
object AppUpdater {

    fun canRequestPackageInstalls(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun buildInstallPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        onProgress: (Float?) -> Unit,
    ): InstallUpdateState = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        if (!canRequestPackageInstalls(appContext)) {
            return@withContext InstallUpdateState.NeedsInstallPermission
        }

        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        val targetFile = File(updatesDir, "IN-N-OUT-update.apk")

        val downloadResult = runCatching {
            downloadFollowingRedirects(apkUrl, targetFile, onProgress)
        }
        downloadResult.onFailure { err ->
            targetFile.delete()
            return@withContext InstallUpdateState.Error(err.message ?: "Download failed.")
        }

        if (!targetFile.exists() || targetFile.length() < 1024L) {
            targetFile.delete()
            return@withContext InstallUpdateState.Error("Downloaded update file is incomplete.")
        }

        val archivePkg = readArchivePackageName(appContext, targetFile)
        if (archivePkg != null && archivePkg != appContext.packageName) {
            targetFile.delete()
            return@withContext InstallUpdateState.Error(
                "APK package ($archivePkg) does not match ${appContext.packageName}."
            )
        }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            targetFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        runCatching {
            appContext.startActivity(installIntent)
            InstallUpdateState.InstallerLaunched
        }.getOrElse { err ->
            InstallUpdateState.Error(err.message ?: "Could not launch installer.")
        }
    }

    private fun downloadFollowingRedirects(
        initialUrl: String,
        outFile: File,
        onProgress: (Float?) -> Unit,
    ) {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 20_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "IN-N-OUT-Android")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Redirect without location.")
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            try {
                if (code !in 200..299) error("Server returned HTTP $code.")
                val totalBytes = conn.contentLengthLong
                onProgress(if (totalBytes > 0L) 0f else null)
                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L
                conn.inputStream.use { input ->
                    outFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                onProgress(1f)
                return
            } finally {
                conn.disconnect()
            }
        }
        error("Too many redirects while downloading update.")
    }

    @Suppress("DEPRECATION")
    private fun readArchivePackageName(context: Context, apkFile: File): String? = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }
        info?.packageName
    }.getOrNull()
}
