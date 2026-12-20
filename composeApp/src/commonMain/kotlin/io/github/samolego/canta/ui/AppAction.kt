package io.github.samolego.canta.ui

/**
 * Package control actions supported by Canta, ordered by cleanliness/thoroughness:
 * [UNINSTALL] -> [HIDE] -> [DISABLE] -> [SUSPEND].
 */
enum class AppAction {
    UNINSTALL,
    HIDE,
    DISABLE,
    SUSPEND,
    FREEZE,
    UNFREEZE,
    REINSTALL;

    companion object {
        /** Core control actions strictly ordered from cleanest/strongest to lightest. */
        val CONTROL_ACTIONS_BY_CLEANLINESS: List<AppAction> = listOf(
            UNINSTALL,
            HIDE,
            DISABLE,
            SUSPEND,
        )

        /** Actions shown on the Installed tab (cleanest-first, plus smart freeze). */
        val INSTALLED_TAB_ACTIONS: List<AppAction> = listOf(
            UNINSTALL,
            HIDE,
            DISABLE,
            SUSPEND,
            FREEZE,
        )

        /** Actions shown on the Restricted tab (unfreeze first, then escalation cleanest-first). */
        val RESTRICTED_TAB_ACTIONS: List<AppAction> = listOf(
            UNFREEZE,
            UNINSTALL,
            HIDE,
            DISABLE,
            SUSPEND,
        )
    }
}
