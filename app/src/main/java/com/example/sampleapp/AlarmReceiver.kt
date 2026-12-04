package com.example.jarvis

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // অ্যাপ থেকে পাঠানো নামটা নিচ্ছি, না পেলে ডিফল্ট "Sir" বলবে
        val name = intent.getStringExtra("user_name") ?: "Sir"
        
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
                val msg = "$name, it's time for your work. Where are you? Wake up and turn off the alarm, please."
                tts.speak(msg, TextToSpeech.QUEUE_FLUSH, null, null)
            }
        }
    }
}
