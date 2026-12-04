package com.juswatdahills.pixelday

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 40, 32, 40)
            setBackgroundColor(Color.rgb(17, 25, 45))
        }

        val title = TextView(this).apply {
            text = "PIXELDAY"
            textSize = 34f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "A little pixel world that changes with your day."
            textSize = 16f
            setTextColor(Color.rgb(205, 216, 235))
            gravity = Gravity.CENTER
            setPadding(8, 18, 8, 36)
        }

        val applyButton = Button(this).apply {
            text = "Preview & set wallpaper"
            setOnClickListener {
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(this@MainActivity, PixelDayWallpaperService::class.java)
                    )
                }
                try {
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    try {
                        startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Open Settings > Wallpapers to choose PixelDay.", Toast.LENGTH_LONG).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Could not open preview. Try Settings > Wallpapers.", Toast.LENGTH_LONG).show()
                }
            }
        }

        val note = TextView(this).apply {
            text = "The scenery updates automatically using your phone's local time."
            textSize = 13f
            setTextColor(Color.rgb(165, 180, 205))
            gravity = Gravity.CENTER
            setPadding(8, 28, 8, 0)
        }

        root.addView(title, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(subtitle, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(applyButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(note, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }
}
