package com.example.focusguardmobile.permissions

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.data.usage.UsageRepository
import com.example.focusguardmobile.enforcement.FocusAccessibilityService
import com.example.focusguardmobile.notifications.Notifications

/** Snapshot of every special access FocusGuard can use. */
data class PermissionState(
    val isDefaultLauncher: Boolean = false,
    val accessibility: Boolean = false,
    val usageAccess: Boolean = false,
    val notificationAccess: Boolean = false,
    val postNotifications: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false
)

/**
 * Special permissions can't be requested with a dialog: the user switches them on by hand in
 * system settings. This class only checks the state and opens the right settings page.
 * Everything vendor-specific lives here, in one place (spec, architecture principles).
 */
class PermissionChecker(context: Context) {

    private val appContext = context.applicationContext
    private val repository = AppRepository(appContext)
    private val usage = UsageRepository(appContext)
    private val batteryHelper = BatteryOptimizationHelper(appContext)

    fun check(): PermissionState = PermissionState(
        isDefaultLauncher = repository.isDefaultLauncher(),
        accessibility = isAccessibilityEnabled(),
        usageAccess = usage.hasPermission(),
        notificationAccess = NotificationManagerCompat.getEnabledListenerPackages(appContext)
            .contains(appContext.packageName),
        postNotifications = Notifications.canPost(appContext),
        ignoringBatteryOptimizations = batteryHelper.isIgnoringBatteryOptimizations()
    )

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val ours = ComponentName(appContext, FocusAccessibilityService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == ours }
    }

    fun openDefaultLauncherSettings() = repository.openSetDefaultLauncherSettings()

    fun openAccessibilitySettings() = open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun openUsageAccessSettings() {
        // some firmwares open our own row directly when given the package
        val direct = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .setData(Uri.fromParts("package", appContext.packageName, null))
        if (!open(direct)) open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun openNotificationAccessSettings() = open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openBatteryOptimizationSettings() = batteryHelper.requestIgnoreBatteryOptimizations()

    fun openAppDetails() = open(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", appContext.packageName, null))
    )

    private fun open(intent: Intent): Boolean = try {
        appContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        false
    }
}
