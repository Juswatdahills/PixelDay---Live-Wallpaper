package com.juswatdahills.pixelday

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar

class WallpaperWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        return try {
            val period = currentPeriod()
            val prefs = applicationContext.getSharedPreferences("pixelday", Context.MODE_PRIVATE)
            val previous = prefs.getString("last_period", null)
            val force = inputData.getBoolean("force", false)
            if (force || previous != period.name) {
                val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.scale(6f, 6f)
                PixelArt.draw(canvas, period)
                WallpaperManager.getInstance(applicationContext).setBitmap(bitmap)
                bitmap.recycle()
                prefs.edit().putString("last_period", period.name).apply()
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun currentPeriod(): DayPeriod {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 6..10 -> DayPeriod.MORNING
            in 11..15 -> DayPeriod.AFTERNOON
            in 16..18 -> DayPeriod.SUNSET
            else -> DayPeriod.NIGHT
        }
    }
}
