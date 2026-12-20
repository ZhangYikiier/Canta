package io.github.samolego.canta.core.dhizuku

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageInstaller
import android.os.IBinder
import com.rosan.dhizuku.api.Dhizuku
import io.github.samolego.canta.packages.OperationResult
import io.github.samolego.canta.packages.OperationResult.Companion.STATUS_NO_RESULT
import io.github.samolego.canta.packages.allowHiddenApis
import io.github.samolego.canta.packages.getInfoForPackage
import io.github.samolego.canta.packages.isInstalledForUser
import io.github.samolego.canta.util.LogUtils
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.InvocationTargetException

/**
 * Executes DevicePolicyManager operations (`installExistingPackage`,
 * `setApplicationHidden`, `setPackagesSuspended`, and state queries)
 * through Dhizuku's wrapped binder identity.
 */
internal object DhizukuDevicePolicy {

    private const val TAG = "DhizukuDevicePolicy"

    private val dpmExempted: Boolean by lazy {
        runCatching {
            HiddenApiBypass.addHiddenApiExemptions("Landroid/app/admin/")
            true
        }.getOrDefault(false)
    }

    @SuppressLint("PrivateApi")
    fun reinstall(context: Context, packageName: String): OperationResult =
        runDpmOperation(context, packageName, "reinstall") { dpm, admin ->
            val applied = dpm.installExistingPackage(admin, packageName)
            val installed = applied || context.packageManager.getInfoForPackage(packageName)?.applicationInfo?.isInstalledForUser == true
            if (installed) {
                LogUtils.i(TAG, "Reinstalled '$packageName' via Dhizuku DPM")
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = "DevicePolicyManager.installExistingPackage returned false",
                )
            }
        }

    @SuppressLint("PrivateApi")
    fun setHidden(context: Context, packageName: String, hidden: Boolean): OperationResult =
        runDpmOperation(context, packageName, if (hidden) "hide" else "unhide") { dpm, admin ->
            val applied = dpm.setApplicationHidden(admin, packageName, hidden)
            val actualHidden = runCatching { dpm.isApplicationHidden(admin, packageName) }.getOrNull()
            if (applied || actualHidden == hidden) {
                LogUtils.i(TAG, "Set hidden=$hidden for '$packageName' via Dhizuku DPM")
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = "DevicePolicyManager.setApplicationHidden($hidden) refused",
                )
            }
        }

    @SuppressLint("PrivateApi")
    fun setSuspended(context: Context, packageName: String, suspended: Boolean): OperationResult =
        runDpmOperation(context, packageName, if (suspended) "suspend" else "unsuspend") { dpm, admin ->
            val refused = dpm.setPackagesSuspended(admin, arrayOf(packageName), suspended)
            val actualSuspended = runCatching { dpm.isPackageSuspended(admin, packageName) }.getOrNull()
            val notRefused = refused == null || packageName !in refused
            if (notRefused || actualSuspended == suspended) {
                LogUtils.i(TAG, "Set suspended=$suspended for '$packageName' via Dhizuku DPM")
                OperationResult(packageName, success = true, status = PackageInstaller.STATUS_SUCCESS)
            } else {
                OperationResult(
                    packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = "DevicePolicyManager.setPackagesSuspended($suspended) refused",
                )
            }
        }

    /**
     * Queries hidden and suspended package sets in a single wrapped DPM session.
     * Returns `(hiddenPackages, suspendedPackages)`.
     */
    @SuppressLint("PrivateApi")
    fun queryRestrictedStates(context: Context, packageNames: List<String>): Pair<Set<String>, Set<String>> {
        if (packageNames.isEmpty() || !DhizukuPermission.isAuthorized()) {
            return emptySet<String>() to emptySet<String>()
        }
        val admin = DhizukuPermission.ownerComponent() ?: return emptySet<String>() to emptySet<String>()
        return runCatching {
            allowHiddenApis()
            dpmExempted
            withWrappedDevicePolicyManager(context.applicationContext, admin) { dpm, component ->
                val hidden = mutableSetOf<String>()
                val suspended = mutableSetOf<String>()
                for (packageName in packageNames) {
                    if (runCatching { dpm.isApplicationHidden(component, packageName) }.getOrDefault(false)) {
                        hidden += packageName
                    }
                    if (runCatching { dpm.isPackageSuspended(component, packageName) }.getOrDefault(false)) {
                        suspended += packageName
                    }
                }
                hidden.toSet() to suspended.toSet()
            }
        }.onFailure {
            LogUtils.w(TAG, "Failed to query restricted states via Dhizuku DPM: $it")
        }.getOrDefault(emptySet<String>() to emptySet<String>())
    }

    fun isPackageHidden(context: Context, packageName: String): Boolean {
        val (hidden, _) = queryRestrictedStates(context, listOf(packageName))
        return packageName in hidden
    }

    fun isPackageSuspended(context: Context, packageName: String): Boolean {
        val (_, suspended) = queryRestrictedStates(context, listOf(packageName))
        return packageName in suspended
    }

    private fun runDpmOperation(
        context: Context,
        packageName: String,
        actionLabel: String,
        block: (DevicePolicyManager, ComponentName) -> OperationResult,
    ): OperationResult {
        if (!DhizukuPermission.isAuthorized()) {
            return OperationResult(
                packageName = packageName,
                success = false,
                status = STATUS_NO_RESULT,
                message = "Dhizuku is not authorized",
            )
        }
        val admin = DhizukuPermission.ownerComponent()
            ?: return OperationResult(
                packageName = packageName,
                success = false,
                status = STATUS_NO_RESULT,
                message = "Dhizuku owner component unavailable",
            )
        return try {
            allowHiddenApis()
            dpmExempted
            withWrappedDevicePolicyManager(context.applicationContext, admin, block)
        } catch (e: Exception) {
            val cause = (e as? InvocationTargetException)?.targetException ?: e
            LogUtils.e(TAG, "Dhizuku $actionLabel of '$packageName' failed", cause)
            OperationResult(
                packageName = packageName,
                success = false,
                status = STATUS_NO_RESULT,
                message = cause.toString(),
            )
        }
    }

    @SuppressLint("PrivateApi", "SoonBlockedPrivateApi", "DiscouragedPrivateApi")
    private fun <T> withWrappedDevicePolicyManager(
        appContext: Context,
        admin: ComponentName,
        block: (DevicePolicyManager, ComponentName) -> T,
    ): T {
        val ownerContext = appContext.createPackageContext(admin.packageName, Context.CONTEXT_IGNORE_SECURITY)
        val dpm = checkNotNull(ownerContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager) {
            "DevicePolicyManager unavailable"
        }
        val field = dpm.javaClass.getDeclaredField("mService").apply { isAccessible = true }
        val oldService = checkNotNull(field.get(dpm)) { "DevicePolicyManager.mService is null" }
        val oldBinder = oldService.javaClass.getMethod("asBinder").invoke(oldService) as IBinder
        val wrappedBinder = Dhizuku.binderWrapper(oldBinder)
        val stubClass = Class.forName("android.app.admin.IDevicePolicyManager\$Stub")
        val wrappedService = checkNotNull(
            stubClass.getMethod("asInterface", IBinder::class.java).invoke(null, wrappedBinder),
        ) { "IDevicePolicyManager.Stub.asInterface returned null" }
        field.set(dpm, wrappedService)
        return try {
            block(dpm, admin)
        } finally {
            runCatching { field.set(dpm, oldService) }
        }
    }
}
