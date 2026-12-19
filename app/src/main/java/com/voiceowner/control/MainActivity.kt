package com.voiceowner.control

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val requestCode = 41
    private val handler = Handler(Looper.getMainLooper())
    private val refreshStatus = object : Runnable {
        override fun run() {
            if (::status.isInitialized) {
                status.text = getSharedPreferences("voice_owner", MODE_PRIVATE)
                    .getString("status", "Ожидание не запущено")
            }
            handler.postDelayed(this, 600)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 48, 28, 24)
        }
        val title = TextView(this).apply {
            text = "VOICE OWNER CONTROL"
            textSize = 25f
        }
        status = TextView(this).apply {
            textSize = 17f
            setPadding(0, 28, 0, 28)
            text = "Ожидание не запущено"
        }
        val start = Button(this).apply {
            text = "Запустить ожидание"
            setOnClickListener { requestAndStart() }
        }
        val stop = Button(this).apply {
            text = "Остановить ожидание"
            setOnClickListener {
                stopService(Intent(this@MainActivity, WakeWordService::class.java))
                status.text = "Ожидание остановлено"
            }
        }
        val accessibility = Button(this).apply {
            text = "Настроить управление экраном"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val info = TextView(this).apply {
            textSize = 14f
            setPadding(0, 20, 0, 0)
            text = "Кодовая фраза: «Треш 26»\n\nПервый этап управления: назад, домой, последние приложения, уведомления, быстрые настройки и прокрутка. Для этого Android попросит отдельно включить службу специальных возможностей.\n\nВажно: кодовая фраза сама по себе не подтверждает личность. Голосовая проверка владельца ещё разрабатывается, поэтому команды пока остаются заблокированными."
        }
        root.addView(title)
        root.addView(status)
        root.addView(start)
        root.addView(stop)
        root.addView(accessibility)
        root.addView(info)
        setContentView(root)
    }

    private fun requestAndStart() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            requestPermissions(missing.toTypedArray(), requestCode)
        } else startWakeService()
    }

    private fun startWakeService() {
        val intent = Intent(this, WakeWordService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        status.text = "Служба запускается. Произнесите: «Треш 26»"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) startWakeService()
            else Toast.makeText(this, "Для голосового ожидания нужен доступ к микрофону", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(refreshStatus)
        handler.post(refreshStatus)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshStatus)
        super.onPause()
    }
}
