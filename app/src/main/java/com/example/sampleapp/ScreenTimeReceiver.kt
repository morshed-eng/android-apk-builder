package com.example.jarvis

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.usage.UsageStatsManager
import android.speech.tts.TextToSpeech
import java.util.Locale

class ScreenTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val currentTime = System.currentTimeMillis()
        val startTime = currentTime - (24 * 60 * 60 * 1000)
        val usageStatsList = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, currentTime)
        var totalTime = 0L
        for (usageStats in usageStatsList) {
            totalTime += usageStats.totalTimeInForeground
        }
        val hours = totalTime / (1000 * 60 * 60)
        
        val messages = listOf(
            "your screen time hit 1 hour today. 😃", "your screen time hit 2 hours today. 😀",
            "your screen time hit 3 hours today. 😇", "your screen time hit 4 hours today. 😊",
            "your screen time hit 5 hours today. 😝", "your screen time hit 6 hours today. 😜",
            "your screen time hit 7 hours today, put the phone down now! 😡", "your screen time hit 8 hours today, are you serious? 😤",
            "your screen time hit 9 hours today, enough now! 🤬", "your screen time hit 10 hours today, stop it right now! 😠",
            "your screen time hit 11 hours today, i am really angry now! 👿", "your screen time hit 12 hours today, put the phone down or else! 💢",
            "your screen time hit 13 hours today, have you lost your mind? 😾", "your screen time hit 14 hours today, i said put it down! 🤯",
            "your screen time hit 15 hours today, this is too much now! 😖", "your screen time hit 16 hours today, stop staring at the phone! 😫",
            "your screen time hit 17 hours today, i am done telling you! 💥", "your screen time hit 18 hours today, put it down right now! 🔥",
            "your screen time hit 19 hours today, do you even hear me? 😤", "your screen time hit 20 hours today, this is not funny anymore! 😩",
            "your screen time hit 21 hours today, enough is enough! 😑", "your screen time hit 22 hours today, i will take the phone away! 🙄",
            "your screen time hit 23 hours today, last warning! 💣", "your screen time hit 24 hours today, full day on phone, seriously? 😵"
        )
        
        if (hours in 1..24) {
            val tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val ttsObj = TextToSpeech(context, null)
                    ttsObj.language = Locale.US
                    ttsObj.speak(messages[(hours - 1).toInt()], TextToSpeech.QUEUE_FLUSH, null, null)
                }
            }
        }
    }
}
