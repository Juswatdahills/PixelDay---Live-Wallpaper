package com.juswatdahills.pixelday

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import java.util.Calendar

internal data class Scene(val index: Int, val label: String)

internal object SceneSchedule {
    private val boundaries = intArrayOf(0, 2, 5, 6, 9, 13, 16, 18)
    private val labels = arrayOf("Late night", "Pre-dawn", "Sunrise", "Morning", "Midday", "Afternoon", "Sunset", "Evening")

    fun sceneFor(hour: Int): Scene {
        val index = when (hour) {
            in 0..1 -> 0
            in 2..4 -> 1
            5 -> 2
            in 6..8 -> 3
            in 9..12 -> 4
            in 13..15 -> 5
            in 16..17 -> 6
            else -> 7
        }
        return Scene(index, labels[index])
    }

    fun nextBoundaryMillis(now: Calendar = Calendar.getInstance()): Long {
        val next = (now.clone() as Calendar)
        next.set(Calendar.MINUTE, 0)
        next.set(Calendar.SECOND, 0)
        next.set(Calendar.MILLISECOND, 0)
        val currentHour = now.get(Calendar.HOUR_OF_DAY)
        val nextHour = boundaries.firstOrNull { it > currentHour }
        if (nextHour == null) {
            next.add(Calendar.DAY_OF_YEAR, 1)
            next.set(Calendar.HOUR_OF_DAY, 0)
        } else {
            next.set(Calendar.HOUR_OF_DAY, nextHour)
        }
        return next.timeInMillis
    }
}

internal object WallpaperApplier {
    private val files = arrayOf(
        "scene_01_late_night.webp",
        "scene_02_pre_dawn.webp",
        "scene_03_sunrise.webp",
        "scene_04_morning.webp",
        "scene_05_midday.webp",
        "scene_06_afternoon.webp",
        "scene_07_sunset.webp",
        "scene_08_evening.webp"
    )

    fun apply(context: Context, force: Boolean): Boolean {
        val scene = SceneSchedule.sceneFor(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
        if (!force && prefs.getInt("last_scene", -1) == scene.index) return true

        val assetPath = "wallpapers/${files[scene.index]}"
        val targetWidth = context.resources.displayMetrics.widthPixels.coerceAtLeast(720)
        val targetHeight = context.resources.displayMetrics.heightPixels.coerceAtLeast(1600)

        // Read image dimensions first, then decode near the phone's screen resolution.
        // The supplied scenes are 1440x3200; on a 720x1600 phone this uses inSampleSize=2.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
        } catch (_: Exception) {
            return false
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= targetWidth &&
            bounds.outHeight / (sampleSize * 2) >= targetHeight) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        val bitmap = try {
            context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOptions) }
        } catch (_: Exception) {
            null
        } ?: return false

        return try {
            WallpaperManager.getInstance(context).setBitmap(bitmap)
            prefs.edit()
                .putInt("last_scene", scene.index)
                .putString("last_scene_label", scene.label)
                .apply()
            true
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }
}

internal object PixelDayAlarm {
    private const val REQUEST_CODE = 8102

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WallpaperAlarmReceiver::class.java).setAction("com.juswatdahills.pixelday.UPDATE")
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNext(context: Context) {
        val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_enabled", false)) return
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = SceneSchedule.nextBoundaryMillis()
        val operation = pendingIntent(context)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarm.canScheduleExactAlarms()) {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            } else {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
            }
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context))
    }
}

class WallpaperAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_enabled", false)) return
        val pending = goAsync()
        Thread {
            try {
                WallpaperApplier.apply(context.applicationContext, false)
                PixelDayAlarm.scheduleNext(context.applicationContext)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
