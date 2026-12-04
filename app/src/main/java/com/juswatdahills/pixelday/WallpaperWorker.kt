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
    override fun doWork(): Result = try {
        val scene = SceneSchedule.sceneFor(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
        val prefs = applicationContext.getSharedPreferences("pixelday", Context.MODE_PRIVATE)
        val previous = prefs.getInt("last_scene", -1)
        val force = inputData.getBoolean("force", false)
        if (force || previous != scene.index) {
            val source = applicationContext.assets.open("wallpapers/pixelday-atlas.webp").use { BitmapFactory.decodeStream(it) }
                ?: return Result.failure()
            val cellW = source.width / 3
            val cellH = source.height / 3
            val tile = Bitmap.createBitmap(source, (scene.index % 3) * cellW, (scene.index / 3) * cellH, cellW, cellH)
            val output = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(tile, null, centerCropRect(tile.width, tile.height, output.width, output.height), paint)
            canvas.drawRect(0f, 0f, 1080f, 2400f, Paint().apply { color = 0x44000000 })
            canvas.drawBitmap(tile, null, fitCenterRect(tile.width, tile.height, output.width, output.height), paint)
            WallpaperManager.getInstance(applicationContext).setBitmap(output)
            source.recycle(); tile.recycle(); output.recycle()
            prefs.edit().putInt("last_scene", scene.index).putString("last_scene_label", scene.label).apply()
        }
        Result.success()
    } catch (_: Exception) { Result.retry() }

    private fun centerCropRect(sw: Int, sh: Int, dw: Int, dh: Int): Rect {
        val scale = maxOf(dw.toFloat() / sw, dh.toFloat() / sh)
        val w = sw * scale; val h = sh * scale
        val left = (dw - w) / 2f; val top = (dh - h) / 2f
        return Rect(left.toInt(), top.toInt(), (left + w).toInt(), (top + h).toInt())
    }
    private fun fitCenterRect(sw: Int, sh: Int, dw: Int, dh: Int): Rect {
        val scale = minOf(dw.toFloat() / sw, dh.toFloat() / sh)
        val w = (sw * scale).toInt(); val h = (sh * scale).toInt()
        val left = (dw - w) / 2; val top = (dh - h) / 2
        return Rect(left, top, left + w, top + h)
    }
}
