package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdatePrefs
import com.example.update.parseAppUpdateManifest
import com.example.update.shouldPromptUpdate
import com.example.viewmodel.resolvePreUpdateBackupOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateCheckerTest {

    @Test
    fun parseAppUpdateManifestReadsValidHttpsRelease() {
        val raw = """
            {
              "versionCode": 12,
              "versionName": "1.0.11",
              "apkUrl": "https://github.com/usuario/ganadopro/releases/download/debug-latest/GanadoPro-debug.apk",
              "notes": "Mejoras en registros de vacunación."
            }
        """.trimIndent()

        val parsed = parseAppUpdateManifest(raw)
        assertNotNull(parsed)
        assertEquals(12, parsed!!.versionCode)
        assertEquals("1.0.11", parsed.versionName)
        assertEquals("https://github.com/usuario/ganadopro/releases/download/debug-latest/GanadoPro-debug.apk", parsed.apkUrl)
        assertEquals("Mejoras en registros de vacunación.", parsed.notes)
    }

    @Test
    fun parseAppUpdateManifestRejectsUnsafeOrInvalidPayloads() {
        assertNull(parseAppUpdateManifest("<html>Login</html>"))
        assertNull(parseAppUpdateManifest("""{"versionCode": 0, "versionName": "1.0", "apkUrl": "https://example.com/a.apk"}"""))
        assertNull(parseAppUpdateManifest("""{"versionCode": 5, "versionName": "", "apkUrl": "https://example.com/a.apk"}"""))
        assertNull(parseAppUpdateManifest("""{"versionCode": 5, "versionName": "1.0.4", "apkUrl": "http://example.com/a.apk"}"""))
        assertNull(parseAppUpdateManifest("""{"versionCode": 5, "versionName": "1.0.4", "apkUrl": "javascript:alert(1)"}"""))
    }

    @Test
    fun shouldPromptUpdateRespectsCurrentAndDismissedVersions() {
        val remote = AppUpdateInfo(
            versionCode = 5,
            versionName = "1.0.4",
            apkUrl = "https://github.com/usuario/ganadopro/releases/download/debug-latest/GanadoPro-debug.apk"
        )
        assertTrue(shouldPromptUpdate(remote, currentVersionCode = 1, dismissedVersionCode = 0, ignoreDismissed = false))
        assertFalse(shouldPromptUpdate(remote, currentVersionCode = 5, dismissedVersionCode = 0, ignoreDismissed = false))
        assertFalse(shouldPromptUpdate(remote, currentVersionCode = 6, dismissedVersionCode = 0, ignoreDismissed = true))
        assertFalse(shouldPromptUpdate(remote, currentVersionCode = 2, dismissedVersionCode = 5, ignoreDismissed = false))
        assertTrue(shouldPromptUpdate(remote, currentVersionCode = 2, dismissedVersionCode = 5, ignoreDismissed = true))
        assertTrue(shouldPromptUpdate(remote, currentVersionCode = 2, dismissedVersionCode = 4, ignoreDismissed = false))
    }

    @Test
    fun updatePrefsPersistsDismissedVersionCode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppUpdatePrefs.setDismissedVersionCode(context, 7)
        assertEquals(7, AppUpdatePrefs.getDismissedVersionCode(context))
    }

    @Test
    fun resolvePreUpdateBackupOutcomeCoversDriveLinkedLocalAndFailurePaths() {
        val driveAndLinked = resolvePreUpdateBackupOutcome(
            recordCount = 15,
            driveUploaded = true,
            linkedSynced = true,
            localSnapshotSaved = true,
            attemptedDrive = true
        )
        assertTrue(driveAndLinked.cloudOrLinkedSucceeded)
        assertTrue(driveAndLinked.summaryMessage.contains("Google Drive y archivo vinculado"))

        val driveOnly = resolvePreUpdateBackupOutcome(
            recordCount = 8,
            driveUploaded = true,
            linkedSynced = false,
            localSnapshotSaved = true,
            attemptedDrive = true
        )
        assertTrue(driveOnly.cloudOrLinkedSucceeded)
        assertEquals("Google Drive", driveOnly.destinationLabel)

        val linkedOnly = resolvePreUpdateBackupOutcome(
            recordCount = 5,
            driveUploaded = false,
            linkedSynced = true,
            localSnapshotSaved = true,
            attemptedDrive = true
        )
        assertTrue(linkedOnly.cloudOrLinkedSucceeded)
        assertEquals("Archivo vinculado", linkedOnly.destinationLabel)

        val failedDrive = resolvePreUpdateBackupOutcome(
            recordCount = 12,
            driveUploaded = false,
            linkedSynced = false,
            localSnapshotSaved = true,
            attemptedDrive = true,
            driveErrorMessage = "sin conexión a internet"
        )
        assertFalse(failedDrive.cloudOrLinkedSucceeded)
        assertTrue(failedDrive.localSnapshotSaved)
        assertTrue(failedDrive.summaryMessage.contains("sin conexión a internet"))

        val localOnly = resolvePreUpdateBackupOutcome(
            recordCount = 3,
            driveUploaded = false,
            linkedSynced = false,
            localSnapshotSaved = true,
            attemptedDrive = false
        )
        assertTrue(localOnly.cloudOrLinkedSucceeded)
        assertEquals("Copia local", localOnly.destinationLabel)

        val empty = resolvePreUpdateBackupOutcome(
            recordCount = 0,
            driveUploaded = false,
            linkedSynced = false,
            localSnapshotSaved = false,
            attemptedDrive = false
        )
        assertTrue(empty.cloudOrLinkedSucceeded)
        assertEquals("Sin registros", empty.destinationLabel)
    }
}
