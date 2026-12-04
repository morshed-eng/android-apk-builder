package com.example.jarvis

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("user_name") ?: "Sir"
        
        val tts = TextToSpeech(context, TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                val ttsObj = TextToSpeech(context, null)
                ttsObj.language = Locale.US
                val msg = "$name, it's time for your work. Where are you? Wake up and turn off the alarm, please."
                ttsObj.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null)
            }
        })
    }
}
