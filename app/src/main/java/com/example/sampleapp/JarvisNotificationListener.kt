package com.example.jarvis

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class JarvisNotificationListener : NotificationListenerService() {
    private var tts: TextToSpeech? = null

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val packageName = sbn.packageName ?: ""
        if (packageName == "android" || packageName.contains("systemui")) return
        val appName = getAppName(packageName)
        tts?.speak("You got a message $appName", TextToSpeech.QUEUE_FLUSH, null, null)
    }

    private fun getAppName(packageName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) { packageName }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.shutdown()
    }
}
