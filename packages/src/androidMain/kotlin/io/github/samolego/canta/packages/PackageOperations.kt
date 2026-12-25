package io.github.samolego.canta.packages

import android.content.Context
import android.content.IntentSender
import android.content.pm.ApplicationInfo
import android.content.pm.IPackageInstaller
import android.content.pm.IPackageManager
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.os.ResultReceiver
import android.util.Log
import io.github.samolego.canta.packages.OperationResult.Companion.STATUS_NO_RESULT
import java.io.File
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Uninstalls and reinstalls apps through the framework's package installer,
 * with [services] providing privileged access (Shizuku in the app, direct in
 * the ADB helper). Calls block until the installer reports back; run them
 * off the main thread.
 */
class PackageOperations(
    private val services: SystemServices,
    private val context: Context,
    private val installerPackage: String = INSTALLER_PACKAGE,
) {
    private companion object {
        const val TAG = "PackageOperations"

        // Hidden PackageManager constants.
        const val DELETE_SYSTEM_APP = 0x00000004
        const val INSTALL_ALL_WHITELIST_RESTRICTED_PERMISSIONS = 0x00400000

        /** IBinder.SHELL_COMMAND_TRANSACTION wire code ('_CMD'). */
        const val SHELL_COMMAND_TRANSACTION = 0x5f434d44
        const val SHELL_TIMEOUT_SECONDS = 10L
        const val MAX_SHELL_OUTPUT_CHARS = 64 * 1024

        /** How long to wait for the installer's status. */
        const val RESULT_TIMEOUT_MS = 30_000L

        /** Installer identity; `getMySessions` checks the installer's owner, which is shell under ADB. */
        const val INSTALLER_PACKAGE = "com.android.shell"
    }

    private val packageManager: PackageManager get() = context.packageManager

    private val privilegedPackageManager: IPackageManager by lazy {
        allowHiddenApis()
        IPackageManager.Stub.asInterface(services.service("package"))
    }

    private fun privilegedInstaller(): IPackageInstaller =
        IPackageInstaller.Stub.asInterface(services.wrap(privilegedPackageManager.packageInstaller.asBinder()))

    /**
     * Uninstalls [packageName] for the user. With [resetToFactory], an updated
     * system app first has its update removed: for system apps, the first
     * `DELETE_SYSTEM_APP` uninstall only removes the update, the second then
     * uninstalls the factory version.
     */
    fun uninstall(packageName: String, resetToFactory: Boolean): OperationResult = reportingFailure(packageName) {
        val appInfo = packageManager.getInfoForPackage(packageName)?.applicationInfo
        if (appInfo == null) {
            // Package is hidden from regular PackageManager queries (e.g. ColorOS cloaking com.coloros.regservice);
            // uninstall through the package service shell command directly.
            val args = arrayOf("uninstall", "--user", services.userId.toString(), packageName)
            Log.i(TAG, "Shell 'uninstall' on cloaked package '$packageName' for user ${services.userId}")
            val (exitCode, output) = executePackageShellCommand(args)
            val ok = exitCode == 0 && output.contains("Success", ignoreCase = true)
            return@reportingFailure if (ok) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName = packageName,
                    success = false,
                    status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                    message = output.trim().take(500).ifBlank { "Uninstall failed (exitCode=$exitCode)" },
                )
            }
        }
        // Only for services.userId: other users and profiles keep their copy.
        val flags = if (appInfo.isSystem) DELETE_SYSTEM_APP else 0
        val installer = packageInstaller()
        Log.i(TAG, "Uninstalling '$packageName' [system: ${appInfo.isSystem}, update: ${appInfo.hasSystemUpdate}, reset: $resetToFactory]")

        if (resetToFactory && appInfo.canResetToFactory) {
            val reset = awaitStatus(packageName) { sender -> invokeUninstall(installer, packageName, flags, sender) }
            if (!reset.success) Log.w(TAG, "Reset of '$packageName' failed (${reset.message}); uninstalling anyway")
        }
        val callback = awaitInstallerStatus(packageName) { sender -> invokeUninstall(installer, packageName, flags, sender) }
        if (callback != null && !callback.success) return@reportingFailure callback

        val packageInfo = packageManager.getInfoForPackage(packageName)
        val installedForUser = packageInfo?.applicationInfo?.isInstalledForUser
        val result = callback ?: noResult(packageName)
        if (packageInfo == null || installedForUser == false) return@reportingFailure result.copy(success = true)
        if (callback == null) return@reportingFailure result

        val message = if (installedForUser == true) {
            "Installer reported success but the package is still installed for the user"
        } else {
            "Installer reported success but application info is missing, so uninstall could not be verified"
        }
        Log.w(TAG, "'$packageName': $message")
        result.copy(success = false, status = PackageInstaller.STATUS_FAILURE, message = message)
    }

    /** Reinstalls [packageName] for the user, from the copy still on the device. */
    fun reinstall(packageName: String): OperationResult = reportingFailure(packageName) {
        Log.i(TAG, "Reinstalling '$packageName'")
        val installer = privilegedInstaller()
        val result = awaitStatus(packageName) { sender ->
            IPackageInstaller::class.java
                .getMethod(
                    "installExistingPackage",
                    String::class.java, // packageName
                    Int::class.javaPrimitiveType, // installFlags
                    Int::class.javaPrimitiveType, // installReason
                    IntentSender::class.java, // statusReceiver
                    Int::class.javaPrimitiveType, // userId
                    List::class.java, // whitelistedRestrictedPermissions
                )
                .invoke(
                    installer,
                    packageName,
                    INSTALL_ALL_WHITELIST_RESTRICTED_PERMISSIONS,
                    PackageManager.INSTALL_REASON_UNKNOWN,
                    sender,
                    services.userId,
                    null,
                )
        }
        if (result.status == STATUS_NO_RESULT && isInstalled(packageName)) {
            return@reportingFailure result.copy(success = true)
        }
        if (result.status == STATUS_NO_RESULT && packageManager.getInfoForPackage(packageName) == null) {
            val args = arrayOf("install-existing", "--user", services.userId.toString(), packageName)
            Log.i(TAG, "Shell 'install-existing' on cloaked package '$packageName' for user ${services.userId}")
            val (exitCode, output) = executePackageShellCommand(args)
            val ok = exitCode == 0 && !output.contains("Failure", ignoreCase = true) && !output.contains("Error", ignoreCase = true)
            return@reportingFailure if (ok) {
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName = packageName,
                    success = false,
                    status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                    message = output.trim().take(500).ifBlank { "install-existing failed (exitCode=$exitCode)" },
                )
            }
        }
        result
    }

    /**
     * Disables ([disabled] = true) or re-enables ([disabled] = false) [packageName] for the user.
     * Re-enabling tries `COMPONENT_ENABLED_STATE_DEFAULT` first so factory-disabled apps return
     * to their ROM default, falling back to `COMPONENT_ENABLED_STATE_ENABLED` if still disabled.
     */
    fun setDisabled(packageName: String, disabled: Boolean): OperationResult = reportingFailure(packageName) {
        val targetState = if (disabled) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }
        Log.i(TAG, "${if (disabled) "Disabling" else "Enabling"} '$packageName'")
        allowHiddenApis()
        val method = IPackageManager::class.java.getMethod(
            "setApplicationEnabledSetting",
            String::class.java,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            String::class.java,
        )
        method.invoke(privilegedPackageManager, packageName, targetState, 0, services.userId, "android")
        if (!disabled && packageManager.getInfoForPackage(packageName)?.applicationInfo?.enabled == false) {
            method.invoke(
                privilegedPackageManager,
                packageName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                0,
                services.userId,
                "android",
            )
        }
        val currentEnabled = packageManager.getInfoForPackage(packageName)?.applicationInfo?.enabled
        if (currentEnabled == !disabled || currentEnabled == null) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            OperationResult(
                packageName,
                success = false,
                status = PackageInstaller.STATUS_FAILURE,
                message = "Package enabled state did not become ${!disabled} (actual=$currentEnabled)",
            )
        }
    }

    /**
     * Suspends or unsuspends [packageName] through the package service shell command
     * (`cmd package suspend|unsuspend --user <id> <pkg>`).
     */
    fun setSuspendedViaShell(packageName: String, suspended: Boolean): OperationResult = reportingFailure(packageName) {
        val subCommand = if (suspended) "suspend" else "unsuspend"
        val args = arrayOf(subCommand, "--user", services.userId.toString(), packageName)
        Log.i(TAG, "Shell '$subCommand' on '$packageName' for user ${services.userId}")
        val (exitCode, output) = executePackageShellCommand(args)
        val denied = output.lineSequence().any { line ->
            val text = line.trimStart()
            text.startsWith("Permission Denial", ignoreCase = true) ||
                text.startsWith("Permission denied", ignoreCase = true) ||
                text.startsWith("Security exception", ignoreCase = true) ||
                text.startsWith("SecurityException", ignoreCase = true) ||
                text.startsWith("java.lang.SecurityException", ignoreCase = true)
        }
        val appInfo = packageManager.getInfoForPackage(packageName)?.applicationInfo
        val actualSuspended = appInfo?.let { (it.flags and ApplicationInfo.FLAG_SUSPENDED) != 0 }
        val ok = actualSuspended == suspended || (exitCode == 0 && !denied && actualSuspended == null)
        if (ok) {
            OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
        } else {
            val detail = output.trim().take(500).ifBlank { "exitCode=$exitCode, suspended=$actualSuspended" }
            OperationResult(
                packageName,
                success = false,
                status = if (exitCode != 0) exitCode else PackageInstaller.STATUS_FAILURE,
                message = detail,
            )
        }
    }

    /**
     * Streams `dumpsys package p` through the privileged binder into [consumer].
     * Uses a hard timeout that closes the read end immediately (forcing EPIPE on
     * a blocked remote writer) so stalled ROM services never wedge background threads.
     */
    fun <T> streamPackagesDump(consumer: (Sequence<String>) -> T): T? {
        return try {
            val binder = services.service("package")
            val (readEnd, writeEnd) = ParcelFileDescriptor.createPipe()
            val dumpThread = Thread({
                try {
                    writeEnd.use { outFd ->
                        binder.dump(outFd.fileDescriptor, arrayOf("p"))
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "dumpsys package p failed: ${t.message}")
                }
            }, "canta-pm-dump").apply {
                isDaemon = true
                start()
            }
            val readerTask = FutureTask<T> {
                ParcelFileDescriptor.AutoCloseInputStream(readEnd).bufferedReader(Charsets.UTF_8).useLines { lines ->
                    consumer(lines)
                }
            }
            val readerThread = Thread(readerTask, "canta-pm-dump-reader").apply {
                isDaemon = true
                start()
            }
            try {
                readerTask.get(15L, TimeUnit.SECONDS)
            } catch (_: TimeoutException) {
                Log.w(TAG, "streamPackagesDump timed out after 15s")
                runCatching { readEnd.close() }
                null
            } finally {
                readerThread.interrupt()
                dumpThread.interrupt()
                runCatching { readEnd.close() }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "streamPackagesDump failed: ${t.message}")
            null
        }
    }

    private fun executePackageShellCommand(args: Array<String>): Pair<Int, String> {
        val binder = services.service("package")
        val completed = CountDownLatch(1)
        var exitCode = -1
        val receiver = object : ResultReceiver(null) {
            override fun onReceiveResult(resultCode: Int, resultData: Bundle?) {
                exitCode = resultCode
                completed.countDown()
            }
        }
        val (readEnd, writeEnd) = ParcelFileDescriptor.createPipe()
        val readerTask = FutureTask {
            ParcelFileDescriptor.AutoCloseInputStream(readEnd).bufferedReader().use { reader ->
                val buffer = CharArray(4096)
                val sb = StringBuilder()
                while (sb.length < MAX_SHELL_OUTPUT_CHARS) {
                    val read = reader.read(buffer, 0, minOf(buffer.size, MAX_SHELL_OUTPUT_CHARS - sb.length))
                    if (read < 0) break
                    sb.append(buffer, 0, read)
                }
                sb.toString()
            }
        }
        val readerThread = Thread(readerTask, "canta-pm-output").apply { isDaemon = true; start() }
        val transactDone = CountDownLatch(1)
        var transactError: Throwable? = null
        val transactThread = Thread({
            try {
                writeEnd.use { outFd ->
                    ParcelFileDescriptor.open(File("/dev/null"), ParcelFileDescriptor.MODE_READ_ONLY).use { inFd ->
                        val data = Parcel.obtain()
                        val reply = Parcel.obtain()
                        try {
                            data.writeFileDescriptor(inFd.fileDescriptor)
                            data.writeFileDescriptor(outFd.fileDescriptor)
                            data.writeFileDescriptor(outFd.fileDescriptor)
                            data.writeStringArray(args)
                            data.writeStrongBinder(null)
                            receiver.writeToParcel(data, 0)
                            binder.transact(SHELL_COMMAND_TRANSACTION, data, reply, 0)
                            reply.readException()
                        } finally {
                            reply.recycle()
                            data.recycle()
                        }
                    }
                }
            } catch (t: Throwable) {
                transactError = t
            } finally {
                transactDone.countDown()
            }
        }, "canta-pm-transact").apply { isDaemon = true; start() }

        return try {
            val output = try {
                readerTask.get(SHELL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            } catch (_: TimeoutException) {
                runCatching { readEnd.close() }
                ""
            }
            transactDone.await(2, TimeUnit.SECONDS)
            transactError?.let { throw it }
            val code = if (completed.await(3, TimeUnit.SECONDS)) exitCode else -1
            code to output
        } finally {
            readerThread.interrupt()
            transactThread.interrupt()
            runCatching { readEnd.close() }
        }
    }

    private fun invokeUninstall(installer: PackageInstaller, packageName: String, flags: Int, sender: IntentSender) {
        PackageInstaller::class.java
            .getMethod("uninstall", String::class.java, Int::class.javaPrimitiveType, IntentSender::class.java)
            .invoke(installer, packageName, flags, sender)
    }

    private fun awaitStatus(packageName: String, operation: (IntentSender) -> Unit): OperationResult = reportingFailure(packageName) {
        awaitInstallerStatus(packageName, operation) ?: noResult(packageName)
    }

    private fun awaitInstallerStatus(packageName: String, operation: (IntentSender) -> Unit): OperationResult? {
        val receiver = LocalIntentSender()
        operation(receiver.intentSender)
        val intent = receiver.await(RESULT_TIMEOUT_MS) ?: return null
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        if (status != PackageInstaller.STATUS_SUCCESS) Log.w(TAG, "'$packageName': status $status ($message)")
        return OperationResult(packageName, success = status == PackageInstaller.STATUS_SUCCESS, status = status, message = message)
    }

    private fun noResult(packageName: String): OperationResult =
        OperationResult(packageName, success = false, status = STATUS_NO_RESULT, message = "No result")

    /**
     * Runs [operation], turning anything it throws (missing hidden APIs, a
     * dead binder, ...) into a failed result, so one package never aborts a batch.
     */
    private inline fun reportingFailure(packageName: String, operation: () -> OperationResult): OperationResult =
        try {
            operation()
        } catch (e: Exception) {
            val cause = (e as? InvocationTargetException)?.targetException ?: e
            Log.e(TAG, "Operation on '$packageName' failed", cause)
            OperationResult(packageName, success = false, status = STATUS_NO_RESULT, message = cause.toString())
        }

    private fun isInstalled(packageName: String): Boolean =
        packageManager.getInfoForPackage(packageName)?.applicationInfo?.isInstalledForUser == true

    /** A [PackageInstaller] backed by the privileged installer (constructors differ by SDK). */
    private fun packageInstaller(): PackageInstaller {
        val installer = privilegedInstaller()
        return when {
            Build.VERSION.SDK_INT > Build.VERSION_CODES.R ->
                PackageInstaller::class.java
                    .getConstructor(IPackageInstaller::class.java, String::class.java, String::class.java, Int::class.javaPrimitiveType)
                    .newInstance(installer, installerPackage, null, services.userId)
            else ->
                PackageInstaller::class.java
                    .getConstructor(IPackageInstaller::class.java, String::class.java, Int::class.javaPrimitiveType)
                    .newInstance(installer, installerPackage, services.userId)
        }
    }
}
