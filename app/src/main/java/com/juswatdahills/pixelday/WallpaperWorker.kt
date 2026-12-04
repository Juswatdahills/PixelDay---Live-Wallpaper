package com.juswatdahills.pixelday

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar

internal data class Scene(val index: Int, val label: String)
internal object SceneSchedule {
    fun sceneFor(hour: Int): Scene = when (hour) {
        in 0..1 -> Scene(0, "Late night")
        in 2..3 -> Scene(1, "Deep night")
        4 -> Scene(2, "Pre-dawn")
        5 -> Scene(3, "Sunrise")
        in 6..8 -> Scene(4, "Early morning")
        in 9..12 -> Scene(5, "Midday")
        in 13..15 -> Scene(6, "Afternoon")
        in 16..17 -> Scene(7, "Sunset")
        else -> Scene(8, "Evening")
    }
}

class WallpaperWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val scene = SceneSchedule.sceneFor(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        val prefs = applicationContext.getSharedPreferences("pixelday", Context.MODE_PRIVATE)
        val previous = prefs.getInt("last_scene", -1)
        val force = inputData.getBoolean("force", false)
        if (!force && previous == scene.index) return Result.success()

        val fileName = SCENE_FILES[scene.index]
        val tile = try {
            applicationContext.assets.open("wallpapers/$fileName").use {
                BitmapFactory.decodeStream(it)
            } ?: return Result.failure()
        } catch (_: Exception) {
            return Result.failure()
        }

        return try {
            val output = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val edgeColor = tile.getPixel(0, 0)
            canvas.drawColor(edgeColor)
            val scale = minOf(
                output.width.toFloat() / tile.width,
                output.height.toFloat() / tile.height
            )
            val drawWidth = (tile.width * scale).toInt()
            val drawHeight = (tile.height * scale).toInt()
            val left = (output.width - drawWidth) / 2
            val top = (output.height - drawHeight) / 2
            val destination = Rect(left, top, left + drawWidth, top + drawHeight)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(tile, null, destination, paint)

            WallpaperManager.getInstance(applicationContext).setBitmap(output)
            prefs.edit()
                .putInt("last_scene", scene.index)
                .putString("last_scene_label", scene.label)
                .apply()
            output.recycle()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            tile.recycle()
        }
    }

    companion object {
        private val SCENE_FILES = arrayOf(
            "scene_01_late_night.webp",
            "scene_02_deep_night.webp",
            "scene_03_pre_dawn.webp",
            "scene_04_sunrise.webp",
            "scene_05_early_morning.webp",
            "scene_06_midday.webp",
            "scene_07_afternoon.webp",
            "scene_08_sunset.webp",
            "scene_09_evening.webp"
        )
    }
}
