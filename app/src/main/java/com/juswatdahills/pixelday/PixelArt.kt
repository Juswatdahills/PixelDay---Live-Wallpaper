package com.juswatdahills.pixelday

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

internal enum class DayPeriod { MORNING, AFTERNOON, SUNSET, NIGHT }

internal object PixelArt {
    private val paint = Paint().apply { isAntiAlias = false }

    fun draw(canvas: Canvas, period: DayPeriod) {
        val sky = when (period) {
            DayPeriod.MORNING -> 0xFF83C9E8.toInt()
            DayPeriod.AFTERNOON -> 0xFF55A9D5.toInt()
            DayPeriod.SUNSET -> 0xFFE98A75.toInt()
            DayPeriod.NIGHT -> 0xFF111B3B.toInt()
        }
        val far = when (period) {
            DayPeriod.MORNING -> 0xFF719B91.toInt()
            DayPeriod.AFTERNOON -> 0xFF477D72.toInt()
            DayPeriod.SUNSET -> 0xFF79536B.toInt()
            DayPeriod.NIGHT -> 0xFF29365C.toInt()
        }
        val near = when (period) {
            DayPeriod.MORNING -> 0xFF3D7862.toInt()
            DayPeriod.AFTERNOON -> 0xFF28634E.toInt()
            DayPeriod.SUNSET -> 0xFF493D5E.toInt()
            DayPeriod.NIGHT -> 0xFF172B46.toInt()
        }
        rect(canvas, 0f, 0f, 180f, 320f, sky)
        if (period == DayPeriod.NIGHT) {
            for (x in intArrayOf(18, 42, 73, 112, 151, 164)) {
                for (y in intArrayOf(24, 49, 72, 105)) rect(canvas, x.toFloat(), y.toFloat(), x + 2f, y + 2f, 0xFFFFE9A6.toInt())
            }
            rect(canvas, 126f, 35f, 148f, 57f, 0xFFFFE6A1.toInt())
            rect(canvas, 131f, 30f, 153f, 52f, sky)
        } else {
            val sun = if (period == DayPeriod.SUNSET) 0xFFFFC078.toInt() else 0xFFFFE6A0.toInt()
            val y = when (period) {
                DayPeriod.MORNING -> 65f
                DayPeriod.AFTERNOON -> 48f
                else -> 88f
            }
            rect(canvas, 128f, y, 154f, y + 26f, sun)
        }
        if (period != DayPeriod.NIGHT) {
            cloud(canvas, 25f, 55f)
            cloud(canvas, 85f, 88f)
        }
        rect(canvas, 0f, 166f, 180f, 320f, far)
        for (x in 0..180 step 12) {
            val hillY = 145f + ((x * 7) % 24)
            rect(canvas, x.toFloat(), hillY, x + 18f, 205f, far)
        }
        rect(canvas, 0f, 215f, 180f, 320f, near)
        rect(canvas, 74f, 215f, 105f, 320f, 0xFFB99A72.toInt())
        rect(canvas, 80f, 215f, 99f, 320f, 0xFFD0B184.toInt())
        rect(canvas, 22f, 177f, 60f, 213f, 0xFFE8C58D.toInt())
        rect(canvas, 18f, 172f, 64f, 183f, 0xFF8D5360.toInt())
        rect(canvas, 34f, 193f, 47f, 213f, 0xFF694B50.toInt())
        rect(canvas, 26f, 185f, 32f, 191f, 0xFFB5E5E8.toInt())
        rect(canvas, 49f, 185f, 55f, 191f, 0xFFB5E5E8.toInt())
        tree(canvas, 8f, 197f, near)
        tree(canvas, 145f, 204f, near)
        tree(canvas, 163f, 190f, near)
        for (x in intArrayOf(68, 116, 132, 16)) {
            rect(canvas, x.toFloat(), 246f + (x % 3), x + 3f, 249f + (x % 3), 0xFFFFD98B.toInt())
        }
    }

    private fun cloud(c: Canvas, x: Float, y: Float) {
        val color = 0xFFEAF4F2.toInt()
        rect(c, x + 7, y, x + 26, y + 8, color)
        rect(c, x, y + 7, x + 34, y + 15, color)
    }

    private fun tree(c: Canvas, x: Float, y: Float, leaves: Int) {
        rect(c, x + 8, y + 13, x + 14, y + 35, 0xFF76513F.toInt())
        rect(c, x, y, x + 22, y + 19, leaves)
        rect(c, x + 5, y - 7, x + 18, y + 10, leaves)
    }

    private fun rect(c: Canvas, l: Float, t: Float, r: Float, b: Float, color: Int) {
        paint.color = color
        c.drawRect(RectF(l, t, r, b), paint)
    }
}
