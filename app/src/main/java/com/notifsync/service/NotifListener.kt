package com.notifsync.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.notifsync.data.ApiClient
import com.notifsync.data.Prefs
import com.notifsync.ui.MainActivity

class NotifListener : NotificationListenerService() {

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        startForeground()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!Prefs.isEnabled) return
        // 忽略 Android 系统自身通知
        if (sbn.packageName.startsWith("com.android.") &&
            sbn.packageName != "com.android.mms" &&
            sbn.packageName != "com.android.dialer"
        ) return

        ApiClient.send(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // 不处理移除
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Prefs.isEnabled = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        // 如果被系统杀掉，请求重新绑定
        requestRebind(android.content.ComponentName(this, NotifListener::class.java))
    }

    private fun startForeground() {
        val channel = NotificationChannel(
            "notifsync",
            "通知同步",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "保持后台运行以同步通知" }

        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif = Notification.Builder(this, "notifsync")
            .setContentTitle("NotifSync 运行中")
            .setContentText("通知实时同步到电脑")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()

        startForeground(1, notif)
    }
}
