package io.github.samolego.canta.core.dhizuku

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.rosan.dhizuku.api.Dhizuku
import com.rosan.dhizuku.api.DhizukuRequestPermissionListener
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Manages [Dhizuku](https://github.com/iamr0s/Dhizuku) connection, status probing,
 * and permission requests for Device Owner–backed uninstall/reinstall operations.
 */
object DhizukuPermission {
    const val DHIZUKU_PACKAGE_NAME = "com.rosan.dhizuku"
    const val DHIZUKU_DOWNLOAD_URL = "https://github.com/iamr0s/Dhizuku/releases"

    private const val TAG = "DhizukuPermission"
    private const val REQUEST_TIMEOUT_MS = 20_000L

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var connected = false

    fun attach(context: Context) {
        appContext = context.applicationContext
    }

    fun connect(): Boolean {
        val context = appContext ?: return false
        val ok = runCatching { Dhizuku.init(context) }
            .onFailure { LogUtils.w(TAG, "Dhizuku 初始化失败：$it") }
            .getOrDefault(false)
        connected = ok
        return ok
    }

    fun isAuthorized(): Boolean {
        if (appContext == null) return false
        val firstAttempt = runCatching {
            if (!connected && !connect()) return false
            Dhizuku.isPermissionGranted()
        }.getOrElse {
            connected = false
            false
        }
        if (firstAttempt) return true
        // Dhizuku's process may have been recycled by the OEM; reconnect once before giving up.
        return runCatching {
            if (!connect()) return false
            Dhizuku.isPermissionGranted()
        }.onFailure {
            connected = false
        }.getOrDefault(false)
    }

    fun isInstalled(packageManager: PackageManager): Boolean = runCatching {
        packageManager.getPackageInfo(DHIZUKU_PACKAGE_NAME, 0)
        true
    }.getOrDefault(false)

    fun ownerPackageName(): String? = runCatching {
        if (!connected && !connect()) return null
        Dhizuku.getOwnerPackageName()
    }.onFailure {
        LogUtils.w(TAG, "读取 Dhizuku Owner 包名失败：$it")
    }.getOrNull()

    fun ownerComponent(): ComponentName? = runCatching {
        if (!connected && !connect()) return null
        Dhizuku.getOwnerComponent()
    }.onFailure {
        LogUtils.w(TAG, "读取 Dhizuku Owner 组件失败：$it")
    }.getOrNull()

    fun privilegeStatus(packageManager: PackageManager): PrivilegeStatus {
        if (appContext != null) {
            val alive = if (connected) {
                runCatching { Dhizuku.isPermissionGranted() }.fold(
                    onSuccess = { granted -> return if (granted) PrivilegeStatus.ACTIVE else PrivilegeStatus.NOT_AUTHORIZED },
                    onFailure = {
                        connected = false
                        connect()
                    },
                )
            } else {
                connect()
            }
            if (alive) {
                val granted = runCatching { Dhizuku.isPermissionGranted() }
                    .onFailure { connected = false }
                    .getOrDefault(false)
                return if (granted) PrivilegeStatus.ACTIVE else PrivilegeStatus.NOT_AUTHORIZED
            }
        }
        return if (isInstalled(packageManager)) {
            PrivilegeStatus.NOT_RUNNING
        } else {
            PrivilegeStatus.NOT_AVAILABLE
        }
    }

    suspend fun requestPermission(): Boolean {
        if (appContext == null) return false
        if (!connect()) return false
        if (isAuthorized()) return true

        val answer = CompletableDeferred<Boolean>()
        withContext(Dispatchers.Main) {
            runCatching {
                Dhizuku.requestPermission(object : DhizukuRequestPermissionListener() {
                    override fun onRequestPermission(grantResult: Int) {
                        answer.complete(grantResult == PackageManager.PERMISSION_GRANTED)
                    }
                })
            }.onFailure {
                LogUtils.w(TAG, "弹出 Dhizuku 授权窗口失败：$it")
                answer.complete(false)
            }
        }
        return withTimeoutOrNull(REQUEST_TIMEOUT_MS) { answer.await() } ?: isAuthorized()
    }
}
