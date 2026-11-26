package com.innout.app.update

import com.innout.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val identifier: String,
    val title: String,
    val message: String,
    val url: String,
)

/**
 * Checks GitHub Releases first, then falls back to comparing the latest commit on `main` against
 * [BuildConfig.GIT_COMMIT_SHA] so every push to git can surface an in-app update reminder.
 */
object UpdateChecker {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(
        currentVersionName: String = BuildConfig.VERSION_NAME,
        currentGitSha: String = BuildConfig.GIT_COMMIT_SHA,
        repo: String = BuildConfig.GITHUB_REPO,
    ): UpdateInfo? = withContext(Dispatchers.IO) {
        val releaseJson = fetchJson("https://api.github.com/repos/$repo/releases/latest")
        if (releaseJson != null) {
            parseReleaseUpdate(releaseJson, currentVersionName, repo)?.let { return@withContext it }
        }
        val commitJson = fetchJson("https://api.github.com/repos/$repo/commits/main")
        if (commitJson != null) {
            parseCommitUpdate(commitJson, currentGitSha, repo)?.let { return@withContext it }
        }
        null
    }

    internal fun parseReleaseUpdate(
        root: JsonObject,
        currentVersionName: String,
        repo: String,
    ): UpdateInfo? {
        val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (tag.isEmpty()) return null
        if (!isNewerVersion(remoteTag = tag, currentVersion = currentVersionName)) return null

        val assets = root["assets"] as? JsonArray
        val apkUrl = assets?.firstNotNullOfOrNull { element ->
            val obj = element as? JsonObject ?: return@firstNotNullOfOrNull null
            val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (name.endsWith(".apk", ignoreCase = true)) {
                obj["browser_download_url"]?.jsonPrimitive?.contentOrNull
            } else null
        }
        val htmlUrl = root["html_url"]?.jsonPrimitive?.contentOrNull
            ?: "https://github.com/$repo/releases/latest"
        val releaseName = root["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: tag

        return UpdateInfo(
            identifier = "release:$tag",
            title = "Update available ($releaseName)",
            message = "A newer release of IN N OUT is available on GitHub.",
            url = apkUrl ?: htmlUrl,
        )
    }

    internal fun parseCommitUpdate(
        root: JsonObject,
        currentGitSha: String,
        repo: String,
    ): UpdateInfo? {
        if (currentGitSha.isBlank()) return null
        val fullSha = root["sha"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (fullSha.isEmpty()) return null
        if (fullSha.startsWith(currentGitSha, ignoreCase = true)) return null

        val shortSha = fullSha.take(7)
        val commitObj = root["commit"] as? JsonObject
        val commitMessage = commitObj?.get("message")?.jsonPrimitive?.contentOrNull
            ?.lineSequence()?.firstOrNull()?.trim().orEmpty()

        return UpdateInfo(
            identifier = "commit:$shortSha",
            title = "New update in Git ($shortSha)",
            message = if (commitMessage.isNotEmpty()) commitMessage else "A new build is available on GitHub.",
            url = "https://github.com/$repo/actions",
        )
    }

    internal fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }

    private fun fetchJson(urlString: String): JsonObject? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "IN-N-OUT-Android")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            json.parseToJsonElement(body) as? JsonObject
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
