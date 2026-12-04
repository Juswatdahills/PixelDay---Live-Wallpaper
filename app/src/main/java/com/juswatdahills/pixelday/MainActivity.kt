package com.juswatdahills.pixelday

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(Color.rgb(14, 22, 39))
        }
        val title = TextView(this).apply {
            text = "PIXELDAY"
            textSize = 36f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "A tiny pixel world that changes as your day goes on."
            textSize = 16f
            setTextColor(Color.rgb(200, 214, 235))
            gravity = Gravity.CENTER
            setPadding(8, 14, 8, 30)
        }
        status = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.rgb(255, 220, 150))
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 24)
        }
        val applyButton = Button(this).apply {
            text = "Set current wallpaper"
            setOnClickListener {
                val request = OneTimeWorkRequestBuilder<WallpaperWorker>()
                    .setInputData(androidx.work.workDataOf("force" to true))
                    .build()
                WorkManager.getInstance(this@MainActivity).enqueueUniqueWork(
                    "pixelday_apply_now", ExistingWorkPolicy.REPLACE, request
                )
                Toast.makeText(this@MainActivity, "Applying your current scene…", Toast.LENGTH_SHORT).show()
            }
        }
        val enableButton = Button(this).apply {
            text = "Turn on automatic changes"
            setOnClickListener {
                val periodic = PeriodicWorkRequestBuilder<WallpaperWorker>(15, TimeUnit.MINUTES).build()
                WorkManager.getInstance(this@MainActivity).enqueueUniquePeriodicWork(
                    "pixelday_auto_wallpaper", ExistingPeriodicWorkPolicy.UPDATE, periodic
                )
                val first = OneTimeWorkRequestBuilder<WallpaperWorker>()
                    .setInputData(androidx.work.workDataOf("force" to true))
                    .build()
                WorkManager.getInstance(this@MainActivity).enqueueUniqueWork(
                    "pixelday_apply_now", ExistingWorkPolicy.REPLACE, first
                )
                getSharedPreferences("pixelday", MODE_PRIVATE).edit().putBoolean("auto_enabled", true).apply()
                status.text = "Automatic changes are ON"
                Toast.makeText(this@MainActivity, "Automatic wallpaper changes enabled.", Toast.LENGTH_LONG).show()
            }
        }
        val disableButton = Button(this).apply {
            text = "Turn off automatic changes"
            setOnClickListener {
                WorkManager.getInstance(this@MainActivity).cancelUniqueWork("pixelday_auto_wallpaper")
                getSharedPreferences("pixelday", MODE_PRIVATE).edit().putBoolean("auto_enabled", false).apply()
                status.text = "Automatic changes are OFF"
                Toast.makeText(this@MainActivity, "Automatic changes disabled.", Toast.LENGTH_SHORT).show()
            }
        }
        val note = TextView(this).apply {
            text = "Scenes: Morning 6 AM • Afternoon 11 AM • Sunset 4 PM • Night 7 PM\n\nAndroid may delay background updates, so changes can happen a little after each time."
            textSize = 13f
            setTextColor(Color.rgb(165, 180, 205))
            gravity = Gravity.CENTER
            setPadding(8, 24, 8, 0)
        }
        listOf(title, subtitle, status, applyButton, enableButton, disableButton, note).forEach {
            root.addView(it, fullWidth())
        }
        setContentView(root)
        refreshStatus()
    }

    private fun fullWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 10 }

    private fun refreshStatus() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val period = when (hour) {
            in 6..10 -> "Morning"
            in 11..15 -> "Afternoon"
            in 16..18 -> "Sunset"
            else -> "Night"
        }
        val enabled = getSharedPreferences("pixelday", MODE_PRIVATE).getBoolean("auto_enabled", false)
        status.text = "Current scene: $period\nAutomatic changes: " + if (enabled) "ON" else "OFF"
    }
}
