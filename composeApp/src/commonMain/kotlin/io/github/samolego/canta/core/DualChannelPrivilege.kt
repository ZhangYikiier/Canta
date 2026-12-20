package io.github.samolego.canta.core

import io.github.samolego.canta.packages.OperationResult

/**
 * Coordinates package operations across Shizuku (primary shell/root channel)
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
        return OperationResult(
            packageName = packageName,
            success = false,
            status = OperationResult.STATUS_NO_RESULT,
            message = UNAUTHORIZED_MESSAGE,
        )
    }
}
