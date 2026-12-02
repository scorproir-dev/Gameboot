package com.example.gameboost

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val bg = Color.parseColor("#0F1220")
    private val cardColor = Color.parseColor("#1A1F36")
    private val green = Color.parseColor("#00E676")
    private val blue = Color.parseColor("#40C4FF")
    private val orange = Color.parseColor("#FFAB40")
    private val red = Color.parseColor("#FF5252")
    private val grayText = Color.parseColor("#9EA3B8")

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateInfo()
            handler.postDelayed(this, 2000)
        }
    }

    private lateinit var ramValue: TextView
    private lateinit var ramBar: ProgressBar
    private lateinit var batValue: TextView
    private lateinit var batBar: ProgressBar
    private lateinit var tempValue: TextView
    private lateinit var tempBar: ProgressBar

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun addCard(parent: LinearLayout, title: String, accent: Int): Pair<TextView, ProgressBar> {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(cardColor, 20)
            setPadding(dp(20), dp(16), dp(20), dp(18))
        }
        val titleView = TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(grayText)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }
        val value = TextView(this).apply {
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(accent)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(accent)
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#2C3354"))
        }
        card.addView(titleView)
        card.addView(value)
        card.addView(bar, LinearLayout.LayoutParams(-1, dp(10)).apply { topMargin = dp(10) })
        parent.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
        return Pair(value, bar)
    }

    private fun addButton(parent: LinearLayout, label: String, color: Int, onClick: () -> Unit) {
        val b = Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (color == cardColor) Color.WHITE else Color.parseColor("#0F1220"))
            background = rounded(color, 16)
            setOnClickListener { onClick() }
        }
        parent.addView(b, LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(12) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(40), dp(20), dp(30))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "⚡ GameBoost"
            textSize = 30f
            setTypeface(null, Typeface.BOLD)
            setTextColor(green)
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "بهینه‌ساز بازی"
            textSize = 14f
            setTextColor(grayText)
            gravity = Gravity.CENTER
        }
        content.addView(title, LinearLayout.LayoutParams(-1, -2))
        content.addView(sub, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(24) })

        val ram = addCard(content, "حافظه‌ی رم", blue)
        ramValue = ram.first; ramBar = ram.second
        val bat = addCard(content, "باتری", green)
        batValue = bat.first; batBar = bat.second
        val temp = addCard(content, "دمای باتری", orange)
        tempValue = temp.first; tempBar = temp.second

        addButton(content, "🚀  Boost (آزاد کردن رم)", green) { boostMemory() }
        addButton(content, "🌐  تنظیم DNS", cardColor) { openDns() }
        addButton(content, "📊  پنل شناور (روشن/خاموش)", cardColor) { toggleOverlay() }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            addView(content)
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun memInfo(): ActivityManager.MemoryInfo {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        return mem
    }

    private fun updateInfo() {
        val mem = memInfo()
        val totalMb = mem.totalMem / 1048576
        val freeMb = mem.availMem / 1048576
        val usedPct = (((totalMb - freeMb) * 100) / totalMb).toInt()
        ramValue.text = "آزاد: $freeMb MB از $totalMb MB"
        ramBar.progress = usedPct
        ramBar.progressTintList = ColorStateList.valueOf(if (usedPct > 85) red else blue)

        val bat = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bat?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val temp = (bat?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0

        batValue.text = "$level%"
        batBar.progress = level
        batBar.progressTintList = ColorStateList.valueOf(if (level <= 20) red else green)

        tempValue.text = "$temp °C"
        tempBar.progress = ((temp / 60.0) * 100).toInt().coerceIn(0, 100)
        val tColor = when {
            temp >= 42 -> red
            temp >= 38 -> orange
            else -> green
        }
        tempValue.setTextColor(tColor)
        tempBar.progressTintList = ColorStateList.valueOf(tColor)
    }

    private fun boostMemory() {
        val before = memInfo().availMem / 1048576
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        for (app in packageManager.getInstalledApplications(0)) {
            if (app.packageName != packageName) {
                am.killBackgroundProcesses(app.packageName)
            }
        }
        handler.postDelayed({
            val after = memInfo().availMem / 1048576
            updateInfo()
            val diff = after - before
            val msg = if (diff > 0) "آزاد شد: $diff MB" else "رم از قبل بهینه بود"
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }, 700)
    }

    private fun openDns() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("dns", "one.one.one.one"))
        Toast.makeText(this, "آدرس DNS کپی شد. Private DNS را روی Hostname بگذارید و paste کنید", Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }

    private fun toggleOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "مجوز «نمایش روی سایر اپ‌ها» را برای GameBoost روشن کنید", Toast.LENGTH_LONG).show()
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        }
        val i = Intent(this, OverlayService::class.java)
        if (OverlayService.running) {
            stopService(i)
        } else {
            ContextCompat.startForegroundService(this, i)
        }
    }
}
