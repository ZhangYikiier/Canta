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
 * Restores uninstalled system apps through `DevicePolicyManager.installExistingPackage`
 * using Dhizuku's wrapped binder identity (the same approach used by TelemetryCleaner).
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
    fun reinstall(context: Context, packageName: String): OperationResult {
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
            val applied = withWrappedDevicePolicyManager(context.applicationContext, admin) { dpm, component ->
                dpm.installExistingPackage(component, packageName)
            }
            val installed = applied || context.packageManager.getInfoForPackage(packageName)?.applicationInfo?.isInstalledForUser == true
            if (installed) {
                LogUtils.i(TAG, "Reinstalled '$packageName' via Dhizuku DPM")
                OperationResult(
                    packageName = packageName,
                    success = true,
                    status = PackageInstaller.STATUS_SUCCESS,
                )
            } else {
                OperationResult(
                    packageName = packageName,
                    success = false,
                    status = PackageInstaller.STATUS_FAILURE,
                    message = "DevicePolicyManager.installExistingPackage returned false",
                )
            }
        } catch (e: Exception) {
            val cause = (e as? InvocationTargetException)?.targetException ?: e
            LogUtils.e(TAG, "Dhizuku reinstall of '$packageName' failed", cause)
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
