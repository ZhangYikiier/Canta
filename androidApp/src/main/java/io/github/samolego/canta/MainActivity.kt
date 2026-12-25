package io.github.samolego.canta

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import io.github.samolego.canta.ui.CantaApp
import io.github.samolego.canta.util.LogUtils

class MainActivity : FragmentActivity() {

    private val app: CantaApplication
        get() = application as CantaApplication

    private var lastFocusRefreshMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        app.platform.attachActivity(this)

        setContent {
            CantaApp(
                deps = app.dependencies,
                closeApp = {
                    LogUtils.clear()
                    finishAndRemoveTask()
                },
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
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        window.isStatusBarContrastEnforced = false
                        window.isNavigationBarContrastEnforced = false
                    }
                },
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastFocusRefreshMs >= 1_500L) {
                lastFocusRefreshMs = now
                app.dependencies.handler.refreshPrivilegeSnapshot()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        app.platform.detachActivity(this)
        if (!isChangingConfigurations) {
            LogUtils.clear()
        }
    }
}
