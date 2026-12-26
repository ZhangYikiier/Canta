package io.github.samolego.canta

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import io.github.samolego.canta.ui.CantaApp
import io.github.samolego.canta.util.LogUtils

class MainActivity : FragmentActivity() {

    private companion object {
        const val PERMISSION_GET_INSTALLED_APPS = "com.android.permission.GET_INSTALLED_APPS"
        const val PREFS_PERMISSIONS = "canta_permissions"
        const val KEY_ASKED_GET_INSTALLED_APPS = "asked_get_installed_apps"
    }

    private val app: CantaApplication
        get() = application as CantaApplication

    private var lastFocusRefreshMs = 0L
    private var hadGetInstalledAppsPermission = false

    private val getInstalledAppsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            hadGetInstalledAppsPermission = true
            app.platform.notifyAppListRefresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        disableBarContrastEnforcement()
        super.onCreate(savedInstanceState)

        // Prevent launcher from stacking a second root Activity on top of an existing task.
        if (!isTaskRoot &&
            intent?.action == Intent.ACTION_MAIN &&
            intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        ) {
            finish()
            return
        }

        app.platform.attachActivity(this)
        maybeRequestGetInstalledAppsPermission()

        setContent {
            CantaApp(
                deps = app.dependencies,
                closeApp = {
                    LogUtils.clear()
                    finishAndRemoveTask()
                },
                onRootBack = { moveTaskToBack(false) },
                onDarkThemeChanged = { isDark ->
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle,
                    )
                    disableBarContrastEnforcement()
                },
                appViewModelStoreOwner = app,
            )
        }
    }

    private fun isGetInstalledAppsPermissionSupported(): Boolean {
        val permInfo = runCatching {
            packageManager.getPermissionInfo(PERMISSION_GET_INSTALLED_APPS, 0)
        }.getOrNull()
        val isDangerous = permInfo?.protection == PermissionInfo.PROTECTION_DANGEROUS
        val oemEnabled = runCatching {
            Settings.Secure.getInt(contentResolver, "oem_installed_apps_runtime_permission_enable", 0) == 1
        }.getOrDefault(false)
        return isDangerous || oemEnabled
    }

    private fun hasGetInstalledAppsPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, PERMISSION_GET_INSTALLED_APPS) ==
            PackageManager.PERMISSION_GRANTED

    private fun maybeRequestGetInstalledAppsPermission() {
        if (hasGetInstalledAppsPermission()) {
            hadGetInstalledAppsPermission = true
            return
        }
        hadGetInstalledAppsPermission = false
        if (!isGetInstalledAppsPermissionSupported()) return
        val prefs = getSharedPreferences(PREFS_PERMISSIONS, MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ASKED_GET_INSTALLED_APPS, false)) {
            prefs.edit { putBoolean(KEY_ASKED_GET_INSTALLED_APPS, true) }
            getInstalledAppsPermissionLauncher.launch(PERMISSION_GET_INSTALLED_APPS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun disableBarContrastEnforcement() {
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.Q..Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
    }

    override fun onResume() {
        super.onResume()
        app.platform.refreshPowerSaveMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            app.platform.refreshPowerSaveMode()
            val now = SystemClock.elapsedRealtime()
            if (now - lastFocusRefreshMs >= 1_500L) {
                lastFocusRefreshMs = now
                app.dependencies.handler.refreshPrivilegeSnapshot()
            }
            if (!hadGetInstalledAppsPermission &&
                isGetInstalledAppsPermissionSupported() &&
                hasGetInstalledAppsPermission()
            ) {
                hadGetInstalledAppsPermission = true
                app.platform.notifyAppListRefresh()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        app.platform.detachActivity(this)
        if (isFinishing && !isChangingConfigurations) {
            LogUtils.clear()
        }
    }
}
