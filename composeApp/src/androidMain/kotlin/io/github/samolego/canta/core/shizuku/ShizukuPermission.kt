package io.github.samolego.canta.core.shizuku

import android.content.pm.PackageManager
import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import rikka.shizuku.Shizuku
import rikka.sui.Sui

object ShizukuPermission {
    const val SHIZUKU_PACKAGE_NAME = "moe.shizuku.privileged.api"
    private const val SHIZUKU_CODE = 0xCA07A

    private val isSui: Boolean = Sui.init(CANTA_PACKAGE_NAME)
    private val TAG: String = ShizukuPermission::class.java.simpleName

    private val _stateEvents = MutableSharedFlow<Unit>(
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val stateEvents: SharedFlow<Unit> = _stateEvents.asSharedFlow()

    init {
        Shizuku.addBinderDeadListener { notifyStateChanged() }
        Shizuku.addBinderReceivedListener { notifyStateChanged() }
    }

    private fun notifyStateChanged() {
        _stateEvents.tryEmit(Unit)
    }

    fun isBinderReady(): Boolean = runCatching {
        Shizuku.pingBinder() && !Shizuku.isPreV11()
    }.getOrDefault(false)

    /**
     * Requests the Shizuku permission, reporting the result to
     * [onPermissionResult] (immediately if already decided). Call from the
     * main thread only!
     */
    fun requestShizukuPermission(onPermissionResult: (Int) -> Unit) {
        if (!isSui && !isBinderReady()) {
            LogUtils.i(
                TAG,
                "Shizuku 权限检查：连接=${runCatching { Shizuku.pingBinder() }.getOrDefault(false)}，低于V11=${runCatching { Shizuku.isPreV11() }.getOrDefault(true)}"
            )
            notifyStateChanged()
            onPermissionResult(PackageManager.PERMISSION_DENIED)
        } else if (isCantaAuthorized()) {
            LogUtils.i(
                TAG,
                "Shizuku 权限状态：${runCatching { Shizuku.checkSelfPermission() }.getOrDefault(PackageManager.PERMISSION_DENIED)}，Sui 状态=$isSui"
            )
            notifyStateChanged()
            onPermissionResult(PackageManager.PERMISSION_GRANTED)
        } else {
            LogUtils.i(TAG, "正在请求 Shizuku 权限")
            val listener = object : Shizuku.OnRequestPermissionResultListener {
                override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                    if (requestCode != SHIZUKU_CODE) return
                    // One-shot: otherwise listeners pile up and old callbacks re-fire.
                    Shizuku.removeRequestPermissionResultListener(this)
                    notifyStateChanged()
                    onPermissionResult(grantResult)
                }
            }
            Shizuku.addRequestPermissionResultListener(listener)
            runCatching {
                Shizuku.requestPermission(SHIZUKU_CODE)
            }.onFailure {
                Shizuku.removeRequestPermissionResultListener(listener)
                LogUtils.w(TAG, "请求 Shizuku 权限失败：${it.message}")
                notifyStateChanged()
                onPermissionResult(PackageManager.PERMISSION_DENIED)
            }
        }
    }

    fun isCantaAuthorized(): Boolean {
        if (isSui) return true
        if (!isBinderReady()) return false
        return runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun privilegeStatus(packageManager: PackageManager): PrivilegeStatus {
        if (isCantaAuthorized()) {
            return PrivilegeStatus.ACTIVE
        }
        if (isBinderReady()) {
            return PrivilegeStatus.NOT_AUTHORIZED
        }
        return try {
            packageManager.getPackageInfo(SHIZUKU_PACKAGE_NAME, 0)
            PrivilegeStatus.NOT_RUNNING
        } catch (_: PackageManager.NameNotFoundException) {
            PrivilegeStatus.NOT_AVAILABLE
        }
    }
}