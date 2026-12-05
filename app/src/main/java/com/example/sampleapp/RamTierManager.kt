package com.example.jarvis

import android.app.ActivityManager
import android.content.Context

class RamTierManager(context: Context) {
    val tier: Int
    init {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memoryInfo)
        val totalRamGb = memoryInfo.totalMem / (1024 * 1024 * 1024)
        tier = when {
            am.isLowRamDevice || totalRamGb <= 2 -> 1
            totalRamGb <= 3 -> 2
            else -> 3
        }
    }
}
