package com.example.focusguardmobile.data

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontVariation
import com.example.focusguardmobile.model.AppInfo.AppInfo

//class to access all apps in launcher

class AppRepository(private val context: Context){
    fun getInstalledApps(): List<AppInfo>{
        val packageManager = context.packageManager
        //creating request - searching for apps with icons
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        //request
        val resolveInfoList = packageManager.queryIntentActivities(intent,0)

        //converting sys data to list appinfo
        val appList = resolveInfoList.map{resolveInfo -> AppInfo(
            label = resolveInfo.loadLabel(packageManager).toString(),
            packageName = resolveInfo.activityInfo.packageName,
            icon = resolveInfo.loadIcon(packageManager)
        )}
        return appList.filter {it.packageName != context.packageName}
            .sortedBy { it.label.lowercase() }
    }

    // Checks if FocusGuard is currently set as the default home launcher
    fun isDefaultLauncher(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // For Android 10+ (API 29+), RoleManager checks if our app holds ROLE_HOME
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName == context.packageName
        }
    }

    // Opens Android system settings for default home app selection
    fun openSetDefaultLauncherSettings() {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
        }
    }
}