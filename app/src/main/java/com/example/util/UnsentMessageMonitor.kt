package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import org.json.JSONObject

class UnsentMessageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        PendingOutboxTracker(context).checkOverdueAndNotify(forceShow = true)
    }
}

class PendingOutboxTracker(private val context: Context) {

    companion object {
        private const val PREFS = "kchat_unsent_outbox"
        private const val KEY_MAP = "pending_map_json"
        private const val CHANNEL_ID = "kchat_unsent_alerts"
        private const val NOTIF_ID = 4091
        private const val FIVE_MINUTES_MS = 5 * 60 * 1000L
    }

    private val prefs by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    fun isOnline(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun markPending(messageKey: String, preview: String) {
        val map = loadMap()
        if (!map.has(messageKey)) {
            val entry = JSONObject().apply {
                put("ts", System.currentTimeMillis())
                put("preview", preview.take(80))
                put("notified", false)
            }
            map.put(messageKey, entry)
            saveMap(map)
        }
        scheduleFiveMinuteAlarm()
    }

    @Synchronized
    fun markSent(messageKey: String) {
        val map = loadMap()
        if (map.has(messageKey)) {
            map.remove(messageKey)
            saveMap(map)
        }
        if (map.length() == 0) {
            cancelAlarm()
        }
    }

    @Synchronized
    fun pendingCount(): Int = loadMap().length()

    @Synchronized
    fun checkOverdueAndNotify(forceShow: Boolean = false) {
        val map = loadMap()
        if (map.length() == 0) return

        val now = System.currentTimeMillis()
        var overdueCount = 0
        var unnotifiedOverdue = 0
        val keys = map.keys()
        val updatedKeys = mutableListOf<String>()

        while (keys.hasNext()) {
            val k = keys.next()
            val obj = map.optJSONObject(k) ?: continue
            val ts = obj.optLong("ts", now)
            val alreadyNotified = obj.optBoolean("notified", false)
            if (now - ts >= FIVE_MINUTES_MS || forceShow) {
                overdueCount++
                if (!alreadyNotified) {
                    unnotifiedOverdue++
                    updatedKeys.add(k)
                }
            }
        }

        if (unnotifiedOverdue > 0) {
            updatedKeys.forEach { k ->
                map.optJSONObject(k)?.put("notified", true)
            }
            saveMap(map)
            postUnsentNotification(overdueCount)
        }
    }

    private fun scheduleFiveMinuteAlarm() {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = buildAlarmPendingIntent()
            val triggerAt = System.currentTimeMillis() + FIVE_MINUTES_MS
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (_: Exception) {
        }
    }

    private fun cancelAlarm() {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(buildAlarmPendingIntent())
        } catch (_: Exception) {
        }
    }

    private fun buildAlarmPendingIntent(): PendingIntent {
        val intent = Intent(context, UnsentMessageReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            NOTIF_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun postUnsentNotification(count: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Unsent Message Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when KCHAT messages stay unsent for more than 5 minutes"
        }
        nm.createNotificationChannel(channel)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPending = PendingIntent.getActivity(
            context,
            NOTIF_ID + 1,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (count <= 1) {
            "A message has not been sent after 5 minutes. Check your connection."
        } else {
            "$count messages have not been sent after 5 minutes. Check your connection."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("KCHAT · Some messages not sent")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        nm.notify(NOTIF_ID, notification)
    }

    private fun loadMap(): JSONObject {
        val raw = prefs.getString(KEY_MAP, "{}") ?: "{}"
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun saveMap(obj: JSONObject) {
        prefs.edit().putString(KEY_MAP, obj.toString()).apply()
    }
}
