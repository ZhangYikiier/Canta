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

    data class DumpsysScanResult(
        val hiddenPackages: Set<String>,
        val suspendedPackages: Set<String>,
        val extraRecords: Map<String, DumpsysPackageRecord>,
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
            if (line == "Hidden system packages:") break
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
     * Filters out deleted phantom records (`pkg=null` and `installed=false`), recognizes both
     * `SYSTEM` and `UPDATED_SYSTEM_APP`, and stops at `Hidden system packages:`.
     */
    fun parsePackageRecords(
        lines: Sequence<String>,
        userId: Int,
        filterPackages: Set<String>? = null,
        excludePackages: Set<String> = emptySet(),
    ): Map<String, DumpsysPackageRecord> =
        parseInternal(
            lines = lines,
            userId = userId,
            collectRestricted = false,
            filterPackages = filterPackages,
            excludePackages = excludePackages,
        ).extraRecords

    /**
     * Single-pass streaming parser over `dumpsys package p`: collects `(hidden, suspended)`
     * restricted states across ALL packages AND full records for every active package not in
     * [knownPackages] (so OEM-cloaked packages beyond any static checklist are discovered too).
     */
    fun parseAllStatesAndExtraRecords(
        lines: Sequence<String>,
        userId: Int,
        knownPackages: Set<String>,
    ): DumpsysScanResult =
        parseInternal(
            lines = lines,
            userId = userId,
            collectRestricted = true,
            filterPackages = null,
            excludePackages = knownPackages,
        )

    private fun parseInternal(
        lines: Sequence<String>,
        userId: Int,
        collectRestricted: Boolean,
        filterPackages: Set<String>?,
        excludePackages: Set<String>,
    ): DumpsysScanResult {
        val hiddenSet = mutableSetOf<String>()
        val suspendedSet = mutableSetOf<String>()
        val results = mutableMapOf<String, DumpsysPackageRecord>()
        val userPrefix = "User $userId:"

        var currentPkg: String? = null
        var wantRecord = false
        var versionName = ""
        var versionCode = 0L
        var codePath = ""
        var isSystem = false
        var installed = false
        var hidden = false
        var suspended = false
        var disabled = false
        var pkgNull = false
        var hasUserState = false
        var hasMetadata = false

        fun flushCurrent() {
            val pkg = currentPkg ?: return
            if (wantRecord && (hasUserState || hasMetadata)) {
                val effectiveInstalled = if (hasUserState) installed else true
                // Skip deleted phantom records whose APK is gone (`pkg=null` and not installed).
                if (!(pkgNull && !effectiveInstalled)) {
                    results[pkg] = DumpsysPackageRecord(
                        packageName = pkg,
                        versionName = versionName,
                        versionCode = versionCode,
                        isSystem = isSystem,
                        installed = effectiveInstalled,
                        hidden = hidden,
                        suspended = suspended,
                        disabled = disabled,
                        codePath = codePath,
                    )
                }
            }
            currentPkg = null
            wantRecord = false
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
                if (pkg != null) {
                    val recordMatch = (filterPackages == null || pkg in filterPackages) && pkg !in excludePackages
                    if (collectRestricted || recordMatch) {
                        currentPkg = pkg
                        wantRecord = recordMatch
                        versionName = ""
                        versionCode = 0L
                        codePath = ""
                        isSystem = false
                        installed = false
                        hidden = false
                        suspended = false
                        disabled = false
                        pkgNull = false
                        hasUserState = false
                        hasMetadata = false
                    }
                }
                continue
            }
            val pkg = currentPkg ?: continue
            if (collectRestricted && line.startsWith(userPrefix)) {
                if (line.contains("hidden=true")) hiddenSet.add(pkg)
                if (line.contains("suspended=true")) suspendedSet.add(pkg)
            }
            if (!wantRecord) continue
            when {
                line == "pkg=null" -> {
                    pkgNull = true
                }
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
                    if (inside.split(Regex("""\s+""")).any { it == "SYSTEM" || it == "UPDATED_SYSTEM_APP" }) {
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
        return DumpsysScanResult(
            hiddenPackages = hiddenSet,
            suspendedPackages = suspendedSet,
            extraRecords = results,
        )
    }
}
