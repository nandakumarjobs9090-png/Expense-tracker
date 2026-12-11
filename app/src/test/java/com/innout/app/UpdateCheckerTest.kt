package com.innout.app

import com.innout.app.update.UpdateChecker
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun versionComparisonDetectsNewerSemanticReleases() {
        assertTrue(UpdateChecker.isNewerVersion("v1.1.0", "1.0"))
        assertTrue(UpdateChecker.isNewerVersion("1.0.1", "1.0"))
        assertTrue(UpdateChecker.isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.9.5", "1.0"))
    }

    @Test
    fun parseReleaseUpdatePrefersApkAsset() {
        val raw = """
            {
              "tag_name": "v1.2.0",
              "name": "IN N OUT 1.2.0",
              "html_url": "https://github.com/user/repo/releases/tag/v1.2.0",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "browser_download_url": "https://github.com/user/repo/releases/download/v1.2.0/app-debug.apk"
                }
              ]
            }
        """.trimIndent()
        val obj = Json.parseToJsonElement(raw) as JsonObject
        val info = UpdateChecker.parseReleaseUpdate(obj, "1.0", "user/repo")
        assertNotNull(info)
        assertEquals("release:v1.2.0", info?.identifier)
        assertEquals(
            "https://github.com/user/repo/releases/download/v1.2.0/app-debug.apk",
            info?.url,
        )
    }

    @Test
    fun parseCommitUpdateDetectsDifferentSha() {
        val raw = """
            {
              "sha": "abcdef1234567890",
              "commit": { "message": "Add reports\n\nDetails" }
            }
        """.trimIndent()
        val obj = Json.parseToJsonElement(raw) as JsonObject

        val same = UpdateChecker.parseCommitUpdate(obj, "abcdef1", "user/repo")
        assertNull(same)

        val newer = UpdateChecker.parseCommitUpdate(obj, "1112223", "user/repo")
        assertNotNull(newer)
        assertEquals("commit:abcdef1", newer?.identifier)
        assertEquals("Add reports", newer?.message)
        assertNull(newer?.apkUrl)
    }

    @Test
    fun parseReleaseSetsDirectApkUrl() {
        val raw = """
            {
              "tag_name": "v1.0.25",
              "name": "IN N OUT 1.0.25",
              "assets": [
                {
                  "name": "IN-N-OUT.apk",
                  "browser_download_url": "https://example.com/IN-N-OUT.apk"
                }
              ]
            }
        """.trimIndent()
        val obj = Json.parseToJsonElement(raw) as JsonObject
        val info = UpdateChecker.parseReleaseUpdate(obj, "1.0.23", "user/repo")
        assertNotNull(info)
        assertEquals("https://example.com/IN-N-OUT.apk", info?.apkUrl)
    }
}
