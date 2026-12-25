package io.github.samolego.canta.core

/**
 * Pure Kotlin helpers for validating package names passed to root shell
 * commands and parsing `dumpsys package` output across platforms/tests.
 */
object RootDumpsysParser {
    val VALID_PACKAGE_NAME_REGEX = Regex("^[A-Za-z0-9._]+$")

    fun isValidPackageName(packageName: String): Boolean =
        packageName.isNotEmpty() && VALID_PACKAGE_NAME_REGEX.matches(packageName)

    data class DumpsysPackageRecord(
        val packageName: String,
        val versionName: String,
        val versionCode: Long,
        val isSystem: Boolean,
        val installed: Boolean,
        val hidden: Boolean,
        val suspended: Boolean,
        val disabled: Boolean,
        val codePath: String,
    )

    /**
     * Parses `dumpsys package` lines for [userId], returning `(hiddenPackages, suspendedPackages)`.
     */
    fun parseRestrictedStates(lines: Sequence<String>, userId: Int): Pair<Set<String>, Set<String>> {
        val hidden = mutableSetOf<String>()
        val suspended = mutableSetOf<String>()
        val userPrefix = "User $userId:"
        var currentPkg: String? = null

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.startsWith("Package [")) {
                val closeIdx = line.indexOf(']')
                currentPkg = if (closeIdx > 9) line.substring(9, closeIdx) else null
            } else if (line.startsWith(userPrefix) && currentPkg != null) {
                if (line.contains("hidden=true")) {
                    hidden.add(currentPkg)
                }
                if (line.contains("suspended=true")) {
                    suspended.add(currentPkg)
                }
            }
        }
        return hidden to suspended
    }

    /**
     * Streams `dumpsys package p` output to extract full per-package records for [userId].
     * Stops at `Hidden system packages:` so factory copies never overwrite active records.
     */
    fun parsePackageRecords(
        lines: Sequence<String>,
        userId: Int,
        filterPackages: Set<String>? = null,
    ): Map<String, DumpsysPackageRecord> {
        val results = mutableMapOf<String, DumpsysPackageRecord>()
        val userPrefix = "User $userId:"

        var currentPkg: String? = null
        var versionName = ""
        var versionCode = 0L
        var codePath = ""
        var isSystem = false
        var installed = false
        var hidden = false
        var suspended = false
        var disabled = false
        var hasUserState = false
        var hasMetadata = false

        fun flushCurrent() {
            val pkg = currentPkg ?: return
            if ((filterPackages == null || pkg in filterPackages) && (hasUserState || hasMetadata)) {
                results[pkg] = DumpsysPackageRecord(
                    packageName = pkg,
                    versionName = versionName,
                    versionCode = versionCode,
                    isSystem = isSystem,
                    installed = if (hasUserState) installed else true,
                    hidden = hidden,
                    suspended = suspended,
                    disabled = disabled,
                    codePath = codePath,
                )
            }
            currentPkg = null
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line == "Hidden system packages:") {
                flushCurrent()
                break
            }
            if (line.startsWith("Package [")) {
                flushCurrent()
                val closeIdx = line.indexOf(']')
                val pkg = if (closeIdx > 9) line.substring(9, closeIdx) else null
                if (pkg != null && (filterPackages == null || pkg in filterPackages)) {
                    currentPkg = pkg
                    versionName = ""
                    versionCode = 0L
                    codePath = ""
                    isSystem = false
                    installed = false
                    hidden = false
                    suspended = false
                    disabled = false
                    hasUserState = false
                    hasMetadata = false
                }
                continue
            }
            if (currentPkg == null) continue
            when {
                line.startsWith("versionCode=") -> {
                    val token = line.removePrefix("versionCode=").substringBefore(' ')
                    versionCode = token.toLongOrNull() ?: versionCode
                    hasMetadata = true
                }
                line.startsWith("versionName=") -> {
                    versionName = line.removePrefix("versionName=").trim()
                    hasMetadata = true
                }
                line.startsWith("codePath=") -> {
                    codePath = line.removePrefix("codePath=").trim()
                    hasMetadata = true
                }
                line.startsWith("flags=[") || line.startsWith("pkgFlags=[") -> {
                    val inside = line.substringAfter('[').substringBefore(']')
                    if (inside.split(Regex("""\s+""")).any { it == "SYSTEM" }) {
                        isSystem = true
                    }
                    hasMetadata = true
                }
                !hasUserState && line.startsWith(userPrefix) && line.contains("installed=") -> {
                    installed = line.contains("installed=true")
                    hidden = line.contains("hidden=true")
                    suspended = line.contains("suspended=true")
                    val enabledToken = Regex("""\benabled=(\d+)""").find(line)?.groupValues?.getOrNull(1)
                    val enabledState = enabledToken?.toIntOrNull() ?: 0
                    disabled = installed && enabledState in 2..4
                    hasUserState = true
                }
            }
        }
        flushCurrent()
        return results
    }
}
