package com.juswatdahills.pixelday

import android.app.Activity
import android.app.AlarmManager
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(Color.rgb(12, 19, 34))
        }
        val title = TextView(this).apply {
            text = "PIXELDAY"; textSize = 36f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Eight scenes. One changing world."; textSize = 16f
            setTextColor(Color.rgb(200, 214, 235)); gravity = Gravity.CENTER; setPadding(8, 14, 8, 24)
        }
        status = TextView(this).apply {
            textSize = 15f; setTextColor(Color.rgb(255, 220, 150)); gravity = Gravity.CENTER
            setPadding(8, 8, 8, 24)
        }
        val applyButton = Button(this).apply {
            text = "Apply wallpaper for right now"
            setOnClickListener {
                val ok = WallpaperApplier.apply(this@MainActivity, true)
                Toast.makeText(this@MainActivity, if (ok) "Wallpaper applied" else "Could not apply wallpaper", Toast.LENGTH_SHORT).show()
                status.text = currentStatus()
            }
        }
        val enableButton = Button(this).apply {
            text = "Enable automatic changes"
            setOnClickListener { enableAutomaticChanges() }
        }
        val disableButton = Button(this).apply {
            text = "Disable automatic changes"
            setOnClickListener {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("auto_enabled", false).apply()
                PixelDayAlarm.cancel(this@MainActivity)
                status.text = currentStatus()
                Toast.makeText(this@MainActivity, "Automatic changes disabled", Toast.LENGTH_SHORT).show()
            }
        }
        val note = TextView(this).apply {
            text = "Scenes are stored on your phone and work offline. For reliable automatic changes, allow Alarms & reminders and set PixelDay battery use to Unrestricted."
            textSize = 13f; setTextColor(Color.rgb(165, 180, 205)); gravity = Gravity.CENTER
            setPadding(8, 22, 8, 0)
        }
        listOf(title, subtitle, status, applyButton, enableButton, disableButton, note).forEach {
            root.addView(it, fullWidth())
        }
        setContentView(root)
        WallpaperApplier.apply(this, false)
        if (isAutoEnabled()) PixelDayAlarm.scheduleNext(this)
        status.text = currentStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized && isAutoEnabled()) {
            PixelDayAlarm.scheduleNext(this)
            status.text = currentStatus()
        }
    }

    private fun enableAutomaticChanges() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("auto_enabled", true).apply()
        WallpaperApplier.apply(this, true)
        PixelDayAlarm.scheduleNext(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarm = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!alarm.canScheduleExactAlarms()) {
                try {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                    Toast.makeText(this, "Allow Alarms & reminders for on-time scene changes.", Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    Toast.makeText(this, "Allow PixelDay under Settings > Apps > Special app access > Alarms & reminders.", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "Automatic offline changes enabled.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "Automatic offline changes enabled.", Toast.LENGTH_LONG).show()
        }
        status.text = currentStatus()
    }

    private fun isAutoEnabled() =
        getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("auto_enabled", false)

    private fun fullWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 10 }

    private fun currentStatus(): String {
        val scene = SceneSchedule.sceneFor(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        return "Current scene: ${scene.label}\nAutomatic changes: " + if (isAutoEnabled()) "ON" else "OFF"
    }

    companion object { const val PREFS = "pixelday" }
}
