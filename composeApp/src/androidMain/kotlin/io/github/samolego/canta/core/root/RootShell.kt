package io.github.samolego.canta.core.root

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Process
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.core.RootDumpsysParser
import io.github.samolego.canta.packages.OperationResult
import io.github.samolego.canta.packages.canResetToFactory
import io.github.samolego.canta.packages.getInfoForPackage
import io.github.samolego.canta.packages.isInstalledForUser
import io.github.samolego.canta.util.LogUtils
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Root (`su`) privilege backend supporting Magisk, KernelSU, and APatch.
 * All shell commands validate package names strictly before execution and
 * verify outcomes against [PackageManager] whenever possible.
 */
object RootShell {
    private const val TAG = "RootShell"

    private const val EXIT_SPAWN_FAILED = -2

    private val SU_CANDIDATES = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/debug_ramdisk/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su",
        "/data/adb/magisk/su",
        "/vendor/bin/su",
        "/product/bin/su",
        "/odm/bin/su",
    )

    @Volatile
    private var resolvedSuBinary: String? = null

    @Volatile
    var cachedAuthorized: Boolean = false
        private set

    @Volatile
    private var probedOnce: Boolean = false

    private val currentUserId: Int by lazy {
        Process.myUserHandle()
            .toString()
            .removePrefix("UserHandle{")
            .removeSuffix("}")
            .toIntOrNull() ?: 0
    }

    private fun pathSuCandidates(): List<String> {
        val pathEnv = System.getenv("PATH").orEmpty()
        return pathEnv.split(File.pathSeparatorChar)
            .filter { it.isNotBlank() }
            .map { File(it, "su") }
            .filter { it.exists() && it.canExecute() }
            .map { it.absolutePath }
    }

    private fun resolveSuExecutable(): String {
        resolvedSuBinary?.let { return it }
        pathSuCandidates().firstOrNull()?.let { return it }
        SU_CANDIDATES.firstOrNull { File(it).let { f -> f.exists() && f.canExecute() } }?.let { return it }
        return "su"
    }

    private fun candidateSuBinaries(): List<String> = linkedSetOf<String>().apply {
        resolvedSuBinary?.let { add(it) }
        add("su")
        addAll(pathSuCandidates())
        SU_CANDIDATES.filterTo(this) { File(it).let { f -> f.exists() && f.canExecute() } }
        // Direct exec fallbacks for kernel-hooked / hidden su where stat() hides the file until execve.
        add("/data/adb/ksu/bin/su")
        add("/data/adb/ap/bin/su")
    }.toList()

    fun isSuBinaryPresent(): Boolean {
        if (resolvedSuBinary != null) return true
        if (SU_CANDIDATES.any { File(it).let { f -> f.exists() && f.canExecute() } }) {
            return true
        }
        return pathSuCandidates().isNotEmpty()
    }

    fun status(enabled: Boolean): PrivilegeStatus = when {
        enabled && cachedAuthorized -> PrivilegeStatus.ACTIVE
        !isSuBinaryPresent() -> PrivilegeStatus.NOT_AVAILABLE
        else -> PrivilegeStatus.NOT_AUTHORIZED
    }

    fun requestAuthorization(): Boolean {
        var lastExitCode = EXIT_SPAWN_FAILED
        var lastOutput = ""
        for (candidate in candidateSuBinaries()) {
            val (exitCode, output) = execWithBinary(candidate, "id", timeoutSeconds = 15L)
            lastExitCode = exitCode
            lastOutput = output
            if (exitCode == 0 && output.contains("uid=0")) {
                resolvedSuBinary = candidate
                cachedAuthorized = true
                probedOnce = true
                LogUtils.i(TAG, "Root 授权成功（binary=$candidate，${output.trim()}）")
                return true
            }
            if (exitCode != EXIT_SPAWN_FAILED) {
                // Real su binary launched and denied permission; avoid prompting multiple times.
                cachedAuthorized = false
                probedOnce = true
                LogUtils.w(TAG, "Root 授权被拒绝（binary=$candidate，exit=$exitCode，output=${output.trim().take(200)}）")
                return false
            }
        }
        cachedAuthorized = false
        probedOnce = true
        LogUtils.w(TAG, "Root 授权失败（exit=$lastExitCode，output=${lastOutput.trim().take(200)}）")
        return false
    }

    fun probeIfEnabled(enabled: Boolean): Boolean {
        if (!enabled) return false
        if (cachedAuthorized) return true
        if (!probedOnce && isSuBinaryPresent()) {
            return requestAuthorization()
        }
        return cachedAuthorized
    }

    private fun execWithBinary(suBinary: String, command: String, timeoutSeconds: Long): Pair<Int, String> {
        return try {
            val process = ProcessBuilder(suBinary, "-c", command)
                .redirectErrorStream(true)
                .start()
            val outputBuilder = StringBuilder()
            val readerThread = Thread({
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            if (outputBuilder.length < 32 * 1024) {
                                outputBuilder.appendLine(line)
                            }
                        }
                    }
                }
            }, "canta-root-reader").apply {
                isDaemon = true
                start()
            }
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                readerThread.interrupt()
                return -1 to "Root 命令执行超时"
            }
            readerThread.join(1_000L)
            process.exitValue() to outputBuilder.toString().trim()
        } catch (e: IOException) {
            EXIT_SPAWN_FAILED to (e.message ?: "IOException")
        } catch (e: Exception) {
            -1 to (e.message ?: e.javaClass.simpleName)
        }
    }

    fun exec(command: String, timeoutSeconds: Long = 20L): Pair<Int, String> =
        execWithBinary(resolveSuExecutable(), command, timeoutSeconds)

    fun queryPackageRecords(filterPackages: Set<String>): Map<String, RootDumpsysParser.DumpsysPackageRecord> {
        if (filterPackages.isEmpty()) return emptyMap()
        return try {
            val process = ProcessBuilder(resolveSuExecutable(), "-c", "dumpsys package p")
                .redirectErrorStream(true)
                .start()
            val result = process.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                RootDumpsysParser.parsePackageRecords(lines, currentUserId, filterPackages)
            }
            if (!process.waitFor(15L, TimeUnit.SECONDS)) {
                process.destroyForcibly()
            }
            result
        } catch (e: Exception) {
            LogUtils.w(TAG, "Root 查询隐藏包记录失败：${e.message}")
            emptyMap()
        }
    }

    fun queryAllStatesAndExtraRecords(knownPackages: Set<String>): RootDumpsysParser.DumpsysScanResult {
        return try {
            val process = ProcessBuilder(resolveSuExecutable(), "-c", "dumpsys package p")
                .redirectErrorStream(true)
                .start()
            val result = process.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                RootDumpsysParser.parseAllStatesAndExtraRecords(lines, currentUserId, knownPackages)
            }
            if (!process.waitFor(15L, TimeUnit.SECONDS)) {
                process.destroyForcibly()
            }
            result
        } catch (e: Exception) {
            LogUtils.w(TAG, "Root 全量扫描受控与隐藏包状态失败：${e.message}")
            RootDumpsysParser.DumpsysScanResult(emptySet(), emptySet(), emptyMap())
        }
    }

    fun queryAllRestrictedStates(): Pair<Set<String>, Set<String>> {
        return try {
            val process = ProcessBuilder(resolveSuExecutable(), "-c", "dumpsys package p")
                .redirectErrorStream(true)
                .start()
            val result = process.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                RootDumpsysParser.parseRestrictedStates(lines, currentUserId)
            }
            if (!process.waitFor(15L, TimeUnit.SECONDS)) {
                process.destroyForcibly()
            }
            result
        } catch (e: Exception) {
            LogUtils.w(TAG, "Root 查询受控状态失败：${e.message}")
            emptySet<String>() to emptySet()
        }
    }

    fun queryPackageRestrictedStates(packageName: String): Pair<Boolean, Boolean> {
        if (!RootDumpsysParser.isValidPackageName(packageName)) return false to false
        return try {
            val process = ProcessBuilder(resolveSuExecutable(), "-c", "dumpsys package $packageName")
                .redirectErrorStream(true)
                .start()
            val (hidden, suspended) = process.inputStream.bufferedReader().useLines { lines ->
                RootDumpsysParser.parseRestrictedStates(lines, currentUserId)
            }
            if (!process.waitFor(8L, TimeUnit.SECONDS)) {
                process.destroyForcibly()
            }
            (packageName in hidden) to (packageName in suspended)
        } catch (e: Exception) {
            LogUtils.w(TAG, "Root 查询「$packageName」状态失败：${e.message}")
            false to false
        }
    }

    private fun invalidPackageResult(packageName: String): OperationResult = OperationResult(
        packageName = packageName,
        success = false,
        status = PackageInstaller.STATUS_FAILURE_INVALID,
        message = "无效的包名：$packageName",
    )

    private fun hasShellError(output: String): Boolean =
        output.lineSequence().any { line ->
            val text = line.trim()
            text.contains("Error", ignoreCase = true) ||
                text.contains("Exception", ignoreCase = true) ||
                text.contains("Failure", ignoreCase = true) ||
                text.contains("Permission denied", ignoreCase = true)
        }

    fun uninstall(pm: PackageManager, packageName: String, resetToFactory: Boolean): OperationResult {
        if (!RootDumpsysParser.isValidPackageName(packageName)) return invalidPackageResult(packageName)
        val appInfo = pm.getInfoForPackage(packageName)?.applicationInfo
        if (resetToFactory && appInfo?.canResetToFactory == true) {
            val (resetCode, resetOut) = exec("cmd package uninstall-system-updates $packageName")
            if (resetCode != 0) {
                val (fbCode, fbOut) = exec("pm uninstall $packageName")
                if (fbCode != 0) {
                    LogUtils.w(TAG, "Root 重置「$packageName」出厂版本失败：$resetOut / $fbOut")
                }
            }
        }
        val (exitCode, output) = exec("pm uninstall --user $currentUserId $packageName")
        val afterInfo = pm.getInfoForPackage(packageName)?.applicationInfo
        val stillInstalled = afterInfo?.isInstalledForUser == true
        val cloaked = appInfo == null && afterInfo == null
        val success = if (cloaked) {
            exitCode == 0 && (output.contains("Success", ignoreCase = true) || !hasShellError(output))
        } else {
            !stillInstalled
        }
        return if (success) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            OperationResult(
                packageName = packageName,
                success = false,
                status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                message = output.ifBlank { "Root 卸载未生效（exit=$exitCode）" },
            )
        }
    }

    fun reinstall(pm: PackageManager, packageName: String): OperationResult {
        if (!RootDumpsysParser.isValidPackageName(packageName)) return invalidPackageResult(packageName)
        var (exitCode, output) = exec("cmd package install-existing --user $currentUserId $packageName")
        if (exitCode != 0 && pm.getInfoForPackage(packageName)?.applicationInfo?.isInstalledForUser != true) {
            val fallback = exec("pm install-existing --user $currentUserId $packageName")
            exitCode = fallback.first
            output = fallback.second
        }
        val afterInfo = pm.getInfoForPackage(packageName)?.applicationInfo
        val installed = afterInfo?.isInstalledForUser == true ||
            (afterInfo == null && exitCode == 0 && !hasShellError(output))
        return if (installed) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            OperationResult(
                packageName = packageName,
                success = false,
                status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                message = output.ifBlank { "Root 重装未生效（exit=$exitCode）" },
            )
        }
    }

    fun setHidden(pm: PackageManager, packageName: String, hidden: Boolean): OperationResult {
        if (!RootDumpsysParser.isValidPackageName(packageName)) return invalidPackageResult(packageName)
        val cmd = if (hidden) "hide" else "unhide"
        val (exitCode, output) = exec("pm $cmd --user $currentUserId $packageName")
        val verified = if (exitCode == 0 && !hasShellError(output)) {
            true
        } else {
            val (actualHidden, _) = queryPackageRestrictedStates(packageName)
            actualHidden == hidden
        }
        return if (verified) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            OperationResult(
                packageName = packageName,
                success = false,
                status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                message = output.ifBlank { "Root ${if (hidden) "隐藏" else "取消隐藏"}未生效（exit=$exitCode）" },
            )
        }
    }

    fun setDisabled(pm: PackageManager, packageName: String, disabled: Boolean): OperationResult {
        if (!RootDumpsysParser.isValidPackageName(packageName)) return invalidPackageResult(packageName)
        var (exitCode, output) = if (disabled) {
            exec("pm disable-user --user $currentUserId $packageName")
        } else {
            exec("pm default-state --user $currentUserId $packageName")
        }
        if (!disabled && pm.getInfoForPackage(packageName)?.applicationInfo?.enabled == false) {
            val fallback = exec("pm enable --user $currentUserId $packageName")
            exitCode = fallback.first
            output = fallback.second
        }
        val currentEnabled = pm.getInfoForPackage(packageName)?.applicationInfo?.enabled
        val ok = currentEnabled == !disabled ||
            (currentEnabled == null && exitCode == 0 && !hasShellError(output))
        return if (ok) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            OperationResult(
                packageName = packageName,
                success = false,
                status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                message = output.ifBlank { "Root ${if (disabled) "停用" else "启用"}未生效（enabled=$currentEnabled）" },
            )
        }
    }

    fun setSuspended(pm: PackageManager, packageName: String, suspended: Boolean): OperationResult {
        if (!RootDumpsysParser.isValidPackageName(packageName)) return invalidPackageResult(packageName)
        val sub = if (suspended) "suspend" else "unsuspend"
        val (exitCode, output) = exec("cmd package $sub --user $currentUserId $packageName")
        val appInfo = pm.getInfoForPackage(packageName)?.applicationInfo
        val actualSuspended = appInfo?.let { (it.flags and ApplicationInfo.FLAG_SUSPENDED) != 0 }
        val ok = actualSuspended == suspended || (actualSuspended == null && exitCode == 0 && !hasShellError(output))
        return if (ok) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            OperationResult(
                packageName = packageName,
                success = false,
                status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                message = output.ifBlank { "Root ${if (suspended) "暂停" else "取消暂停"}未生效（exit=$exitCode）" },
            )
        }
    }
}
