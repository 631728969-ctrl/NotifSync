package com.notifsync.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.notifsync.data.Prefs
import com.notifsync.service.NotifListener
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {

    private lateinit var etServerUrl: EditText
    private lateinit var etToken: EditText
    private lateinit var tvStatus: TextView
    private lateinit var tvStats: TextView
    private lateinit var swEnable: Switch
    private var updateJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)

        // 动态创建 UI（避免复杂的 layout 文件）
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
        }

        layout.addView(TextView(this).apply {
            text = "🔔 NotifSync"
            textSize = 24f
            setPadding(0, 0, 0, 8)
        })
        layout.addView(TextView(this).apply {
            text = "将 Android 通知实时推送到 Mac"
            textSize = 14f
            setPadding(0, 0, 0, 24)
        })

        // 状态
        tvStatus = TextView(this).apply {
            textSize = 16f
            setPadding(0, 0, 0, 16)
        }
        layout.addView(tvStatus)

        // 开关
        swEnable = Switch(this).apply {
            text = "启用同步"
            isChecked = Prefs.isEnabled
            setOnCheckedChangeListener { _, v ->
                Prefs.isEnabled = v
                updateStatus()
            }
        }
        layout.addView(swEnable)

        // 统计
        tvStats = TextView(this).apply {
            textSize = 13f
            setPadding(0, 16, 0, 24)
        }
        layout.addView(tvStats)

        // 服务器配置
        layout.addView(TextView(this).apply {
            text = "Mac 服务器地址"
            textSize = 13f
            setPadding(0, 0, 0, 4)
        })
        etServerUrl = EditText(this).apply {
            hint = "http://192.168.1.x:9876"
            setText(Prefs.serverUrl)
        }
        layout.addView(etServerUrl)

        // Token
        layout.addView(TextView(this).apply {
            text = "API Token（可选）"
            textSize = 13f
            setPadding(0, 16, 0, 4)
        })
        etToken = EditText(this).apply {
            hint = "与 Mac 端相同的 token"
            setText(Prefs.authToken)
        }
        layout.addView(etToken)

        // 保存按钮
        layout.addView(Button(this).apply {
            text = "保存配置"
            setOnClickListener {
                Prefs.serverUrl = etServerUrl.text.toString().trim()
                Prefs.authToken = etToken.text.toString().trim()
                Toast.makeText(this@MainActivity, "已保存", Toast.LENGTH_SHORT).show()
            }
        })

        // 权限按钮
        layout.addView(Button(this).apply {
            text = "开启通知权限"
            setOnClickListener {
                startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
            }
        })

        scroll.addView(layout)
        setContentView(scroll)

        startStatusUpdates()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun startStatusUpdates() {
        updateJob?.cancel()
        updateJob = CoroutineScope(Dispatchers.Main).launch {
            while (isActive) {
                updateStatus()
                delay(3000)
            }
        }
    }

    private fun updateStatus() {
        val listeners = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ) ?: ""

        val hasPermission = listeners.contains(packageName)
        val isRunning = hasPermission && Prefs.isEnabled

        tvStatus.text = when {
            !hasPermission -> "⚠️ 通知权限未授予"
            !Prefs.isEnabled -> "⏸️ 已暂停"
            else -> "🟢 运行中"
        }

        val lastSent = Prefs.lastSentAt
        val lastText = if (lastSent > 0) {
            DateUtils.getRelativeTimeSpanString(lastSent, System.currentTimeMillis(), 0)
        } else "从未"

        tvStats.text = "已推送: ${Prefs.totalSent} 条 · 最后: $lastText"
    }

    override fun onDestroy() {
        updateJob?.cancel()
        super.onDestroy()
    }
}
