package com.example.focusguardmobile

/** Full-screen destinations of the launcher. The waiting and block screens are not here:
 *  they are driven by LauncherViewModel.interception and drawn on top of any of these. */
enum class Screen {
    MAIN_PAGER,
    SETTINGS,
    RULES,
    REPORT,
    ANALYTICS,
    DIGEST,
    HIDDEN_APPS,
    PERMISSIONS
}
