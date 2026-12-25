package io.github.samolego.canta.core

/**
 * Pure Kotlin helpers for validating package names passed to root shell
 * commands and parsing `dumpsys package` output across platforms/tests.
 */
object RootDumpsysParser {
    val VALID_PACKAGE_NAME_REGEX = Regex("^[A-Za-z0-9._]+$")

    fun isValidPackageName(packageName: String): Boolean =
        packageName.isNotEmpty() && VALID_PACKAGE_NAME_REGEX.matches(packageName)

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
}
