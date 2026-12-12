package com.example.focusguardmobile.enforcement

/**
 * "Access session": after the user honestly waited (or the rule lets the app open freely),
 * the app may stay open without being intercepted again. The session lasts until another
 * app or the launcher comes to the foreground.
 *
 * Kept in memory on purpose: after a reboot or process death the user waits again (spec).
 * Shared by the launcher (MainActivity / ViewModel) and the accessibility service,
 * which live in the same process.
 */
object AccessSessions {
    @Volatile
    private var grantedPackage: String? = null

    fun grant(packageName: String) {
        grantedPackage = packageName
    }

    fun isGranted(packageName: String): Boolean = grantedPackage == packageName

    fun revoke() {
        grantedPackage = null
    }
}
