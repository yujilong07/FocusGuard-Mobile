package com.example.focusguardmobile.data

import android.content.Context
import android.content.Intent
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
}