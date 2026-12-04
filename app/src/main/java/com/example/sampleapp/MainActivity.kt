package com.example.jarvis

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech
    private lateinit var btnAlarm: Button
    private lateinit var btnScreenTime: Button
    private lateinit var editName: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val switchJarvis = findViewById<Switch>(R.id.switchJarvis)
        statusText = findViewById(R.id.textStatus)
        btnAlarm = findViewById(R.id.btnAlarm)
        btnScreenTime = findViewById(R.id.btnScreenTime)
        editName = findViewById(R.id.editName)

        // আগে সেভ করা নাম থাকলে দেখাবে
        val prefs = getSharedPreferences("JarvisPrefs", MODE_PRIVATE)
        editName.setText(prefs.getString("user_name", ""))

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
            }
        }

        try {
            mediaPlayer = MediaPlayer.create(this, R.raw.intro_voice)
            mediaPlayer?.start()
        } catch (e: Exception) {}

        switchJarvis.setOnCheckedChangeListener { _, isOn ->
            // নাম সেভ করা
            val name = editName.text.toString().trim()
            prefs.edit().putString("user_name", name).apply()

            if (isOn) {
                statusText.text = "✅ Jarvis Ready"
                tts.speak("Jarvis is online. Hello $name", TextToSpeech.QUEUE_FLUSH, null, null)
            } else {
                statusText.text = "❌ Jarvis Offline"
                tts.speak("Jarvis is offline", TextToSpeech.QUEUE_FLUSH, null, null)
            }
        }

        btnAlarm.setOnClickListener {
            setAlarm()
            Toast.makeText(this, "Alarm Set!", Toast.LENGTH_SHORT).show()
        }

        btnScreenTime.setOnClickListener {
            val time = getScreenTimeHours()
            statusText.text = "Today's Screen Time: $time hours"
            checkScreenTimeAlert(time)
        }
    }

    private fun setAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java)
        // নামটাও পাস করে দিলাম
        intent.putExtra("user_name", editName.text.toString())
        val pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val triggerTime = SystemClock.elapsedRealtime() + 30000 
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerTime, pendingIntent)
    }

    private fun getScreenTimeHours(): Long {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val currentTime = System.currentTimeMillis()
        val startTime = currentTime - (24 * 60 * 60 * 1000)
        val usageStatsList = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, currentTime)
        var totalTime = 0L
        for (usageStats in usageStatsList) {
            totalTime += usageStats.totalTimeInForeground
        }
        return totalTime / (1000 * 60 * 60)
    }

    private fun checkScreenTimeAlert(hours: Long) {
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
            tts.speak(messages[(hours - 1).toInt()], TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        tts.shutdown()
    }
}
