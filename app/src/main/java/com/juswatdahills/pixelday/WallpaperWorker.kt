package com.juswatdahills.pixelday

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WallpaperWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val force = inputData.getBoolean("force", false)
        return if (WallpaperApplier.apply(applicationContext, force)) Result.success() else Result.retry()
    }
}
