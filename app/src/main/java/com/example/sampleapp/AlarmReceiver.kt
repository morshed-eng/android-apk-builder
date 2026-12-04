package com.example.jarvis

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
                val name = "Morshed"
                val msg = "$name, it's time for your work. Where are you? Wake up and turn off the alarm, please."
                tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null)
            }
        }
    }
}
