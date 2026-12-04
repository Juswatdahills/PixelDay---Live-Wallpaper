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
            setBackgroundColor(Color.rgb(12, 19, 34))
        }
        val title = TextView(this).apply { text = "PIXELDAY"; textSize = 36f; setTextColor(Color.WHITE); gravity = Gravity.CENTER }
        val subtitle = TextView(this).apply {
            text = "Nine scenes. One changing world."; textSize = 16f
            setTextColor(Color.rgb(200, 214, 235)); gravity = Gravity.CENTER; setPadding(8, 14, 8, 24)
        }
        status = TextView(this).apply {
            textSize = 15f; setTextColor(Color.rgb(255, 220, 150)); gravity = Gravity.CENTER
            setPadding(8, 8, 8, 24)
        }
        val applyButton = Button(this).apply {
            text = "Apply wallpaper for right now"
            setOnClickListener { runWallpaperWorker(true) }
        }
        val enableButton = Button(this).apply {
            text = "Enable automatic changes"
            setOnClickListener {
                enableAutomaticChanges()
                status.text = currentStatus(true)
                Toast.makeText(this@MainActivity, "Automatic changes enabled", Toast.LENGTH_LONG).show()
            }
        }
        val disableButton = Button(this).apply {
            text = "Disable automatic changes"
            setOnClickListener {
                WorkManager.getInstance(this@MainActivity).cancelUniqueWork(AUTO_WORK)
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("auto_enabled", false).apply()
                status.text = currentStatus(false)
                Toast.makeText(this@MainActivity, "Automatic changes disabled", Toast.LENGTH_SHORT).show()
            }
        }
        val note = TextView(this).apply {
            text = "Nine scenes change throughout the day. Android may delay background updates. For more reliable changes, allow PixelDay to run in the background and set its battery use to Unrestricted."
            textSize = 13f; setTextColor(Color.rgb(165, 180, 205)); gravity = Gravity.CENTER
            setPadding(8, 22, 8, 0)
        }
        listOf(title, subtitle, status, applyButton, enableButton, disableButton, note).forEach {
            root.addView(it, fullWidth())
        }
        setContentView(root)
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (prefs.getBoolean("auto_enabled", false)) enableAutomaticChanges()
        runWallpaperWorker(false)
        status.text = currentStatus(prefs.getBoolean("auto_enabled", false))
    }

    private fun enableAutomaticChanges() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("auto_enabled", true).apply()
        val periodic = PeriodicWorkRequestBuilder<WallpaperWorker>(15, TimeUnit.MINUTES).addTag(AUTO_WORK).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(AUTO_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
        runWallpaperWorker(false)
    }

    private fun runWallpaperWorker(force: Boolean) {
        val request = OneTimeWorkRequestBuilder<WallpaperWorker>()
            .setInputData(androidx.work.workDataOf("force" to force)).build()
        WorkManager.getInstance(this).enqueueUniqueWork("pixelday_apply_now", ExistingWorkPolicy.REPLACE, request)
        if (force) Toast.makeText(this, "Applying current scene…", Toast.LENGTH_SHORT).show()
    }

    private fun fullWidth() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        .apply { bottomMargin = 10 }

    private fun currentStatus(enabled: Boolean): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val scene = SceneSchedule.sceneFor(hour)
        return "Current scene: ${scene.label}\nAutomatic changes: " + if (enabled) "ON" else "OFF"
    }

    companion object { const val PREFS = "pixelday"; const val AUTO_WORK = "pixelday_auto_wallpaper" }
}
