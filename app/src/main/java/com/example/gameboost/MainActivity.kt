package com.example.gameboost

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.content.ClipData
import android.content.ClipboardManager
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var info: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 80, 40, 40)
        }

        info = TextView(this).apply { textSize = 18f }
        layout.addView(info)

        val refresh = Button(this).apply {
            text = "بروزرسانی اطلاعات"
            setOnClickListener { updateInfo() }
        }
        layout.addView(refresh)

        val boost = Button(this).apply {
            text = "Boost (آزاد کردن رم)"
            setOnClickListener { boostMemory() }
        }
        layout.addView(boost)

        val dns = Button(this).apply {
            text = "تنظیم DNS"
            setOnClickListener { openDns() }
        }
        layout.addView(dns)

        setContentView(layout)
        updateInfo()
    }

    private fun updateInfo() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val totalMb = mem.totalMem / 1048576
        val freeMb = mem.availMem / 1048576

        val bat = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val temp = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0

        info.text = "رم کل: $totalMb MB\nرم آزاد: $freeMb MB\nباتری: $level%\nدمای باتری: $temp °C"
    }

    private fun boostMemory() {
        val before = freeMem()
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = packageManager
        val apps = pm.getInstalledApplications(0)
        for (app in apps) {
            if (app.packageName != packageName) {
                am.killBackgroundProcesses(app.packageName)
            }
        }
        Thread.sleep(500)
        val after = freeMem()
        updateInfo()
        Toast.makeText(this, "آزاد شد: ${after - before} MB", Toast.LENGTH_LONG).show()
    }

    private fun freeMem(): Long {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        return mem.availMem / 1048576
    }

    private fun openDns() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("dns", "one.one.one.one"))
        Toast.makeText(this, "آدرس DNS کپی شد. در صفحه‌ی بعد Private DNS را روی Hostname بگذارید و paste کنید", Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }
}
