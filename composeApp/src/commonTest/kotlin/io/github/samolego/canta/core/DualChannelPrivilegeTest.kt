package io.github.samolego.canta.core

import io.github.samolego.canta.packages.OperationResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DualChannelPrivilegeTest {

    @Test
    fun shizukuSuccessDoesNotInvokeDhizuku() {
        var dhizukuCalls = 0
        var fallbackCalls = 0
        val expected = OperationResult("com.example.app", success = true, status = 0)

        val result = DualChannelPrivilege.executeWithFallback(
            packageName = "com.example.app",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { true },
            runShizuku = { expected },
            runDhizuku = {
                dhizukuCalls++
                OperationResult("com.example.app", success = true, status = 0)
            },
            onFallback = { fallbackCalls++ },
        )

        assertEquals(expected, result)
        assertEquals(0, dhizukuCalls)
        assertEquals(0, fallbackCalls)
    }

    @Test
    fun shizukuFailureFallsBackToDhizukuAndSucceeds() {
        val shizukuFailure = OperationResult("com.oem.bloat", success = false, status = 1, message = "DELETE_FAILED")
        val dhizukuSuccess = OperationResult("com.oem.bloat", success = true, status = 0)
        var fallbackReason: OperationResult? = null

        val result = DualChannelPrivilege.executeWithFallback(
            packageName = "com.oem.bloat",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { true },
            runShizuku = { shizukuFailure },
            runDhizuku = { dhizukuSuccess },
            onFallback = { fallbackReason = it },
        )

        assertEquals(dhizukuSuccess, result)
        assertEquals(shizukuFailure, fallbackReason)
    }

    @Test
    fun bothChannelsFailCombinesErrorMessages() {
        val result = DualChannelPrivilege.executeWithFallback(
            packageName = "com.oem.locked",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { true },
            runShizuku = { OperationResult("com.oem.locked", success = false, status = 1, message = "shell denied") },
            runDhizuku = { OperationResult("com.oem.locked", success = false, status = 2, message = "dpm refused") },
        )

        assertFalse(result.success)
        assertEquals(2, result.status)
        assertEquals("Shizuku: shell denied | Dhizuku: dpm refused", result.message)
    }

    @Test
    fun shizukuFailureWithoutDhizukuReturnsShizukuResult() {
        var dhizukuCalls = 0
        val shizukuFailure = OperationResult("com.oem.bloat", success = false, status = 1, message = "shell denied")

        val result = DualChannelPrivilege.executeWithFallback(
            packageName = "com.oem.bloat",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { false },
            runShizuku = { shizukuFailure },
            runDhizuku = {
                dhizukuCalls++
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
        )

        assertEquals(shizukuFailure, result)
        assertEquals(0, dhizukuCalls)
    }

    @Test
    fun standaloneDhizukuRunsDirectlyWhenShizukuUnavailable() {
        var shizukuCalls = 0
        var fallbackCalls = 0
        val dhizukuSuccess = OperationResult("com.oem.bloat", success = true, status = 0)

        val result = DualChannelPrivilege.executeWithFallback(
            packageName = "com.oem.bloat",
            isShizukuAuthorized = { false },
            isDhizukuAuthorized = { true },
            runShizuku = {
                shizukuCalls++
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
            runDhizuku = { dhizukuSuccess },
            onFallback = { fallbackCalls++ },
        )

        assertEquals(dhizukuSuccess, result)
        assertEquals(0, shizukuCalls)
        assertEquals(0, fallbackCalls)
    }

    @Test
    fun neitherAuthorizedReturnsUnauthorizedFailure() {
        var shizukuCalls = 0
        var dhizukuCalls = 0

        val result = DualChannelPrivilege.executeWithFallback(
            packageName = "com.oem.bloat",
            isShizukuAuthorized = { false },
            isDhizukuAuthorized = { false },
            runShizuku = {
                shizukuCalls++
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
            runDhizuku = {
                dhizukuCalls++
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
        )

        assertFalse(result.success)
        assertEquals(OperationResult.STATUS_NO_RESULT, result.status)
        assertTrue(result.message.contains("Shizuku"))
        assertTrue(result.message.contains("Dhizuku"))
        assertEquals(0, shizukuCalls)
        assertEquals(0, dhizukuCalls)
    }

    @Test
    fun smartFreezeTriesHideThenDisableThenSuspend() {
        val callOrder = mutableListOf<String>()

        val result = DualChannelPrivilege.executeFreeze(
            packageName = "com.oem.bloat",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { true },
            runHide = {
                callOrder += "hide"
                OperationResult("com.oem.bloat", success = false, status = 1, message = "hide refused")
            },
            runDisable = {
                callOrder += "disable"
                OperationResult("com.oem.bloat", success = false, status = 1, message = "disable refused")
            },
            runSuspendDhizuku = {
                callOrder += "suspend-dhizuku"
                OperationResult("com.oem.bloat", success = false, status = 1, message = "dpm suspend refused")
            },
            runSuspendShizuku = {
                callOrder += "suspend-shizuku"
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
        )

        assertTrue(result.success)
        assertEquals(listOf("hide", "disable", "suspend-dhizuku", "suspend-shizuku"), callOrder)
    }

    @Test
    fun smartFreezeStopsAtFirstCleanestSuccess() {
        val callOrder = mutableListOf<String>()

        val result = DualChannelPrivilege.executeFreeze(
            packageName = "com.oem.bloat",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { true },
            runHide = {
                callOrder += "hide"
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
            runDisable = {
                callOrder += "disable"
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
            runSuspendDhizuku = {
                callOrder += "suspend-dhizuku"
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
            runSuspendShizuku = {
                callOrder += "suspend-shizuku"
                OperationResult("com.oem.bloat", success = true, status = 0)
            },
        )

        assertTrue(result.success)
        assertEquals(listOf("hide"), callOrder)
    }

    @Test
    fun smartFreezeCombinesAllErrorsWhenEveryStepFails() {
        val result = DualChannelPrivilege.executeFreeze(
            packageName = "com.oem.locked",
            isShizukuAuthorized = { true },
            isDhizukuAuthorized = { true },
            runHide = { OperationResult("com.oem.locked", success = false, status = 1, message = "h-err") },
            runDisable = { OperationResult("com.oem.locked", success = false, status = 1, message = "d-err") },
            runSuspendDhizuku = { OperationResult("com.oem.locked", success = false, status = 1, message = "sd-err") },
            runSuspendShizuku = { OperationResult("com.oem.locked", success = false, status = 2, message = "ss-err") },
        )

        assertFalse(result.success)
        assertTrue(result.message.contains("Hide: h-err"))
        assertTrue(result.message.contains("Disable: d-err"))
        assertTrue(result.message.contains("Suspend:"))
    }
}
