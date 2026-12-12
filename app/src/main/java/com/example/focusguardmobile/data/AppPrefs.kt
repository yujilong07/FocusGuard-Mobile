package com.example.focusguardmobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Small key-value settings that don't need SQL: onboarding flag, digest setup, hidden apps.
 * observe() turns a preference into a Flow, so the UI updates on its own, same as with Room.
 */
class AppPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("focusguard_prefs", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit { putBoolean(KEY_ONBOARDING_DONE, value) }

    var hiddenPackages: Set<String>
        get() = prefs.getStringSet(KEY_HIDDEN, emptySet())!!.toSet()
        set(value) = prefs.edit { putStringSet(KEY_HIDDEN, value) }

    var digestPackages: Set<String>
        get() = prefs.getStringSet(KEY_DIGEST_PACKAGES, emptySet())!!.toSet()
        set(value) = prefs.edit { putStringSet(KEY_DIGEST_PACKAGES, value) }

    /** Delivery hours, 0..23. Default from the spec: 09:00, 13:00, 19:00. */
    var digestHours: Set<Int>
        get() = prefs.getStringSet(KEY_DIGEST_HOURS, null)
            ?.mapNotNull { it.toIntOrNull() }?.toSet()
            ?: DEFAULT_DIGEST_HOURS
        set(value) = prefs.edit { putStringSet(KEY_DIGEST_HOURS, value.map { it.toString() }.toSet()) }

    /** Start of the day when the "limit reached" reminder was last shown for [packageName]. */
    fun limitNotifiedDay(packageName: String): Long = prefs.getLong(KEY_LIMIT_PREFIX + packageName, 0L)

    fun setLimitNotifiedDay(packageName: String, dayStart: Long) =
        prefs.edit { putLong(KEY_LIMIT_PREFIX + packageName, dayStart) }

    fun hiddenPackagesFlow(): Flow<Set<String>> = observe(KEY_HIDDEN) { hiddenPackages }
    fun digestPackagesFlow(): Flow<Set<String>> = observe(KEY_DIGEST_PACKAGES) { digestPackages }
    fun digestHoursFlow(): Flow<Set<Int>> = observe(KEY_DIGEST_HOURS) { digestHours }

    private fun <T> observe(key: String, read: () -> T): Flow<T> = callbackFlow {
        trySend(read())
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == key) trySend(read())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_HIDDEN = "hidden_packages"
        private const val KEY_DIGEST_PACKAGES = "digest_packages"
        private const val KEY_DIGEST_HOURS = "digest_hours"
        private const val KEY_LIMIT_PREFIX = "limit_notified_"
        val DEFAULT_DIGEST_HOURS = setOf(9, 13, 19)
    }
}
