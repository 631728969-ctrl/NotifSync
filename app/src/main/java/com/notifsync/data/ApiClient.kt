package com.notifsync.data

import android.app.Notification
import android.os.Bundle
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    private val JSON = "application/json; charset=utf-8".toMediaType()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun send(sbn: StatusBarNotification) {
        val url = Prefs.serverUrl
        if (url.isBlank()) return
        if (!Prefs.isEnabled) return

        val json = buildNotifJson(sbn)
        scope.launch {
            try {
                val body = JSONObject().apply {
                    put("notifications", JSONArray().apply { put(json) })
                }.toString()

                val req = Request.Builder()
                    .url("$url/notifications")
                    .post(body.toRequestBody(JSON))
                    .apply {
                        val token = Prefs.authToken
                        if (token.isNotBlank()) {
                            addHeader("Authorization", "Bearer $token")
                        }
                    }
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        Prefs.lastSentAt = System.currentTimeMillis()
                        Prefs.totalSent += 1
                    }
                }
            } catch (e: IOException) {
                // 网络不可达，静默跳过
            }
        }
    }

    private fun buildNotifJson(sbn: StatusBarNotification): JSONObject {
        val n = sbn.notification
        val extras = n.extras

        val appName = sbn.packageName.let { pkg ->
            // 映射常见包名到人类可读名称
            when {
                pkg == "com.tencent.mm" -> "WeChat"
                pkg == "com.tencent.wework" -> "WeCom"
                pkg == "com.ss.android.lark" -> "Feishu"
                pkg == "com.alibaba.android.rimet" -> "DingTalk"
                pkg.startsWith("com.android.") -> "System"
                else -> pkg.substringAfterLast(".")
            }
        }

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        val content = if (bigText.isNotBlank()) bigText else text

        val timestamp = Instant.ofEpochMilli(sbn.postTime)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

        return JSONObject().apply {
            put("appName", appName)
            put("title", title)
            put("content", content)
            put("timestamp", timestamp)
            put("packageName", sbn.packageName)
            put("category", n.category ?: "")
            put("id", sbn.id)
            put("tag", sbn.tag ?: "")
        }
    }
}
