package io.github.samolego.canta.core

import io.github.samolego.canta.packages.OperationResult

/**
 * Coordinates package operations across Shizuku (shell/root channel)
 * and Dhizuku (Device Owner boost and standalone fallback channel).
 */
internal object DualChannelPrivilege {

    const val UNAUTHORIZED_MESSAGE = "Neither Shizuku nor Dhizuku is authorized"

    /**
     * Runs [runShizuku] when Shizuku is authorized; on failure, retries through
     * [runDhizuku] if Dhizuku is authorized. When only Dhizuku is authorized,
     * invokes [runDhizuku] directly.
     */
    fun executeWithFallback(
        packageName: String,
        isShizukuAuthorized: () -> Boolean,
        isDhizukuAuthorized: () -> Boolean,
        runShizuku: () -> OperationResult,
        runDhizuku: () -> OperationResult,
        onFallback: (shizukuResult: OperationResult) -> Unit = {},
    ): OperationResult {
        if (isShizukuAuthorized()) {
            val primary = runShizuku()
            if (primary.success || !isDhizukuAuthorized()) {
                return primary
            }
            onFallback(primary)
            val boosted = runDhizuku()
            if (boosted.success) {
                return boosted
            }
            val combined = buildList {
                if (primary.message.isNotBlank()) add("Shizuku: ${primary.message}")
                if (boosted.message.isNotBlank()) add("Dhizuku: ${boosted.message}")
            }.joinToString(" | ")
            return boosted.copy(message = combined)
        }
        if (isDhizukuAuthorized()) {
            return runDhizuku()
        }
        return unauthorized(packageName)
    }

    /**
     * Suspends/unsuspends preferring Dhizuku (Device Owner policy cannot be undone
     * by the target app), falling back to Shizuku shell command if Dhizuku is absent or fails.
     */
    fun executeSuspend(
        packageName: String,
        isShizukuAuthorized: () -> Boolean,
        isDhizukuAuthorized: () -> Boolean,
        runDhizuku: () -> OperationResult,
        runShizuku: () -> OperationResult,
        onFallback: (dhizukuResult: OperationResult) -> Unit = {},
    ): OperationResult {
        if (isDhizukuAuthorized()) {
            val primary = runDhizuku()
            if (primary.success || !isShizukuAuthorized()) {
                return primary
            }
            onFallback(primary)
            val fallback = runShizuku()
            if (fallback.success) {
                return fallback
            }
            val combined = buildList {
                if (primary.message.isNotBlank()) add("Dhizuku: ${primary.message}")
                if (fallback.message.isNotBlank()) add("Shizuku: ${fallback.message}")
            }.joinToString(" | ")
            return fallback.copy(message = combined)
        }
        if (isShizukuAuthorized()) {
            return runShizuku()
        }
        return unauthorized(packageName)
    }

    /**
     * Smart freeze strictly ordered by cleanliness/thoroughness:
     * Hide (Dhizuku) -> Disable (Shizuku) -> Suspend (Dhizuku -> Shizuku).
     */
    fun executeFreeze(
        packageName: String,
        isShizukuAuthorized: () -> Boolean,
        isDhizukuAuthorized: () -> Boolean,
        runHide: () -> OperationResult,
        runDisable: () -> OperationResult,
        runSuspendDhizuku: () -> OperationResult,
        runSuspendShizuku: () -> OperationResult,
        onStepFailed: (step: String, result: OperationResult) -> Unit = { _, _ -> },
    ): OperationResult {
        val shizukuReady = isShizukuAuthorized()
        val dhizukuReady = isDhizukuAuthorized()
        if (!shizukuReady && !dhizukuReady) {
            return unauthorized(packageName)
        }

        val errors = mutableListOf<String>()
        var lastResult: OperationResult? = null

        if (dhizukuReady) {
            val hideResult = runHide()
            if (hideResult.success) return hideResult
            onStepFailed("hide", hideResult)
            errors += "Hide: ${hideResult.message.ifBlank { "failed" }}"
            lastResult = hideResult
        }

        if (shizukuReady) {
            val disableResult = runDisable()
            if (disableResult.success) return disableResult
            onStepFailed("disable", disableResult)
            errors += "Disable: ${disableResult.message.ifBlank { "failed" }}"
            lastResult = disableResult
        }

        val suspendResult = executeSuspend(
            packageName = packageName,
            isShizukuAuthorized = { shizukuReady },
            isDhizukuAuthorized = { dhizukuReady },
            runDhizuku = runSuspendDhizuku,
            runShizuku = runSuspendShizuku,
            onFallback = { failure -> onStepFailed("suspend-dhizuku", failure) },
        )
        if (suspendResult.success) return suspendResult
        errors += "Suspend: ${suspendResult.message.ifBlank { "failed" }}"
        return (lastResult ?: suspendResult).copy(
            success = false,
            status = suspendResult.status,
            message = errors.joinToString(" | "),
        )
    }

    private fun unauthorized(packageName: String): OperationResult = OperationResult(
        packageName = packageName,
        success = false,
        status = OperationResult.STATUS_NO_RESULT,
        message = UNAUTHORIZED_MESSAGE,
    )
}
