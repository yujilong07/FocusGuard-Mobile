package com.example.focusguardmobile.digest

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.focusguardmobile.data.AppPrefs
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.data.local.entity.DigestNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Notification digest (spec, bonus #1): notifications from the apps the user picked are
 * removed from the shade right away and saved; DigestScheduler delivers them as one summary
 * at the chosen hours. Requires "Notification access", granted by hand in system settings.
 */
class DigestListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefs: AppPrefs
    private lateinit var repository: AppRepository

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        repository = AppRepository(this)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        DigestScheduler.scheduleNext(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        if (sbn.packageName !in prefs.digestPackages) return
        // music players, navigation, calls: ongoing notifications are not "news", leave them alone
        if (sbn.isOngoing || !sbn.isClearable) return

        val notification = sbn.notification
        val isGroupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (!isGroupSummary) {
            val extras = notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            if (title.isNotBlank() || text.isNotBlank()) {
                scope.launch {
                    repository.saveDigestNotification(
                        DigestNotification(
                            packageName = sbn.packageName,
                            title = title,
                            text = text,
                            postedAt = sbn.postTime
                        )
                    )
                }
            }
        }
        cancelNotification(sbn.key)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
