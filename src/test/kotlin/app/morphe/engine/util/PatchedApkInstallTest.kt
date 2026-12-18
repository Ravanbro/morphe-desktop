/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-desktop
 */

package app.morphe.engine.util

import app.morphe.engine.config.DeleteApkAfterInstall
import app.morphe.engine.config.EngineConfig
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PatchedApkInstallTest {

    private val tmpDir: File = Files.createTempDirectory("morphe-install-test").toFile()

    @AfterTest
    fun cleanup() {
        tmpDir.deleteRecursively()
    }

    private fun apk(name: String = "patched.apk") = File(tmpDir, name).apply { writeText("apk") }

    @Test
    fun `keep leaves the patched apk after a successful or failed install`() = runBlocking {
        val afterSuccess = apk()
        assertFalse(deletePatchedApk(afterSuccess.absolutePath, DeleteApkAfterInstall.KEEP, installed = true))
        assertTrue(afterSuccess.exists())

        val afterFailure = apk()
        assertFalse(deletePatchedApk(afterFailure.absolutePath, DeleteApkAfterInstall.KEEP, installed = false))
        assertTrue(afterFailure.exists())
    }

    @Test
    fun `after success deletes only when the install succeeded`() = runBlocking {
        val success = apk("success.apk")
        assertTrue(deletePatchedApk(success.absolutePath, DeleteApkAfterInstall.AFTER_SUCCESS, installed = true))
        assertFalse(success.exists())

        val failure = apk("failure.apk")
        assertFalse(deletePatchedApk(failure.absolutePath, DeleteApkAfterInstall.AFTER_SUCCESS, installed = false))
        assertTrue(failure.exists())
    }

    @Test
    fun `always deletes even when the install failed`() = runBlocking {
        val success = apk("success.apk")
        assertTrue(deletePatchedApk(success.absolutePath, DeleteApkAfterInstall.ALWAYS, installed = true))
        assertFalse(success.exists())

        val failure = apk("failure.apk")
        assertTrue(deletePatchedApk(failure.absolutePath, DeleteApkAfterInstall.ALWAYS, installed = false))
        assertFalse(failure.exists())
    }

    @Test
    fun `missing apk is not reported as deleted`() = runBlocking {
        val missing = File(tmpDir, "missing.apk")
        assertFalse(deletePatchedApk(missing.absolutePath, DeleteApkAfterInstall.ALWAYS, installed = true))
    }

    @Test
    fun `planned install steps include deletion only for delete policies`() {
        val keep = plannedInstallSteps(EngineConfig(deleteApkAfterInstall = DeleteApkAfterInstall.KEEP))
        assertEquals(listOf(PatchedInstallStep.INSTALL), keep)

        val afterSuccess = plannedInstallSteps(EngineConfig(deleteApkAfterInstall = DeleteApkAfterInstall.AFTER_SUCCESS))
        assertEquals(listOf(PatchedInstallStep.INSTALL, PatchedInstallStep.DELETE_APK), afterSuccess)

        val always = plannedInstallSteps(EngineConfig(deleteApkAfterInstall = DeleteApkAfterInstall.ALWAYS))
        assertEquals(listOf(PatchedInstallStep.INSTALL, PatchedInstallStep.DELETE_APK), always)

        val keptForCaller = plannedInstallSteps(
            EngineConfig(deleteApkAfterInstall = DeleteApkAfterInstall.ALWAYS),
            deleteApk = false,
        )
        assertEquals(listOf(PatchedInstallStep.INSTALL), keptForCaller)
    }
}
