package io.github.samolego.canta.ui.navigation

sealed class Screen(val route: String) {
    data object Main : Screen("main")
    data object Logs : Screen("logs")
    data object Settings : Screen("settings")
    data object Presets : Screen("presets")
    data object About : Screen("about")
    data object OpenSourceLicenses : Screen("open_source_licenses")
    data object Sponsor : Screen("sponsor")
    data object TelemetryCleaner : Screen("telemetry_cleaner")
}
