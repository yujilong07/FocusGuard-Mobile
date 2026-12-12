package com.example.focusguardmobile.enforcement

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

/** Starts another app by its package name. Works from an Activity, a ViewModel or a service. */
object AppLauncher {
    fun launch(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
