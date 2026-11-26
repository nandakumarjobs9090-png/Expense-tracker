package com.innout.app

import com.innout.app.backup.BackupScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class BackupSchedulerTest {

    @Test
    fun writeLocalSnapshotFilesWritesLatestAndDatedSnapshot() {
        val dir = Files.createTempDirectory("innout-backup-test").toFile()
        try {
            BackupScheduler.writeLocalSnapshotFiles(
                dir = dir,
                datedName = "IN-N-OUT-Backup-2026-11-26.json",
                content = "{\"version\":1}",
            )
            val latest = dir.resolve("IN-N-OUT-AutoBackup-Latest.json")
            val dated = dir.resolve("IN-N-OUT-Backup-2026-11-26.json")
            assertTrue(latest.exists())
            assertTrue(dated.exists())
            assertEquals("{\"version\":1}", latest.readText())
            assertEquals("{\"version\":1}", dated.readText())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun pruneLocalSnapshotsKeepsNewestSnapshotsOnly() {
        val dir = Files.createTempDirectory("innout-backup-prune").toFile()
        try {
            val latest = dir.resolve("IN-N-OUT-AutoBackup-Latest.json")
            latest.writeText("latest")

            for (day in 10..19) {
                dir.resolve("IN-N-OUT-Backup-2026-11-$day.json").writeText("day-$day")
            }

            BackupScheduler.pruneLocalSnapshots(dir, maxSnapshots = 7)

            assertTrue(latest.exists())
            assertFalse(dir.resolve("IN-N-OUT-Backup-2026-11-10.json").exists())
            assertFalse(dir.resolve("IN-N-OUT-Backup-2026-11-11.json").exists())
            assertFalse(dir.resolve("IN-N-OUT-Backup-2026-11-12.json").exists())
            assertTrue(dir.resolve("IN-N-OUT-Backup-2026-11-13.json").exists())
            assertTrue(dir.resolve("IN-N-OUT-Backup-2026-11-19.json").exists())

            val remainingDated = dir.listFiles { f -> f.name.startsWith("IN-N-OUT-Backup-") }?.size ?: 0
            assertEquals(7, remainingDated)
        } finally {
            dir.deleteRecursively()
        }
    }
}
