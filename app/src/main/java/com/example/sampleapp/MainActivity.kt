package com.example.jarvis

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener as VoskListener
import org.vosk.android.SpeechService
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech
    private lateinit var editName: EditText
    private lateinit var switchJarvis: Switch
    private lateinit var switchAlarm: Switch
    private lateinit var gemini: GenerativeModel
    
    private var isTorchOn = false
    private var speechRecognizer: SpeechRecognizer? = null
    
    private var voskModel: Model? = null
    private var voskSpeechService: SpeechService? = null
    private var voskRecognizer: Recognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchJarvis = findViewById(R.id.switchJarvis)
        switchAlarm = findViewById(R.id.switchAlarm)
        statusText = findViewById(R.id.textStatus)
        editName = findViewById(R.id.editName)
        val editApiKey = findViewById<EditText>(R.id.editApiKey)

        val btnTorch = findViewById<Button>(R.id.btnTorch)
        val btnScreenTime = findViewById<Button>(R.id.btnScreenTime)
        val btnNotificationPermission = findViewById<Button>(R.id.btnNotificationPermission)
        val btnStartOrb = findViewById<Button>(R.id.btnStartOrb)

        val prefs = getSharedPreferences("JarvisPrefs", MODE_PRIVATE)
        editName.setText(prefs.getString("user_name", ""))
        editApiKey.setText(prefs.getString("api_key", ""))

        setupHourlyScreenTimeAlarm()

        try {
            voskModel = Model("model-en-us")
            voskRecognizer = Recognizer(voskModel, 16000.0f)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        btnStartOrb.setOnClickListener {
            val key = editApiKey.text.toString().trim()
            prefs.edit().putString("api_key", key).apply()
            gemini = GenerativeModel(modelName = "gemini-1.5-flash", apiKey = key)
            
            val intent = Intent(this, OrbOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                startService(intent)
                Toast.makeText(this, "Orb Started", Toast.LENGTH_SHORT).show()
            }
        }

        val savedKey = prefs.getString("api_key", "")
        if (!savedKey.isNullOrEmpty()) {
            gemini = GenerativeModel(modelName = "gemini-1.5-flash", apiKey = savedKey)
        }

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts.language = Locale.US
        }

        try {
            mediaPlayer = MediaPlayer.create(this, R.raw.intro_voice)
            mediaPlayer?.start()
        } catch (e: Exception) {}

        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD") 
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { statusText.text = "🎤 Listening..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                if (switchJarvis.isChecked) speechRecognizer?.startListening(speechIntent)
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    handleCommand(matches[0].lowercase(Locale.getDefault()))
                }
                if (switchJarvis.isChecked) speechRecognizer?.startListening(speechIntent)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        switchJarvis.setOnCheckedChangeListener { _, isOn ->
            val name = editName.text.toString().trim()
            prefs.edit().putString("user_name", name).apply()
            if (isOn) {
                statusText.text = "✅ Jarvis Ready"
                tts.speak("Jarvis is online. Hello $name", TextToSpeech.QUEUE_FLUSH, null, null)
                
                voskRecognizer?.let { rec ->
                    voskSpeechService = SpeechService(rec, 16000.0f)
                    voskSpeechService?.startListening(object : VoskListener {
                        override fun onResult(hypothesis: String?) {
                            if (hypothesis != null && hypothesis.contains("jarvis")) {
                                runOnUiThread { handleCommand(hypothesis) }
                            }
                        }
                        override fun onFinalResult(hypothesis: String?) {}
                        override fun onError(exception: Exception?) {}
                        override fun onTimeout() {}
                    })
                } ?: run {
                    speechRecognizer?.startListening(speechIntent)
                }
            } else {
                statusText.text = "❌ Jarvis Offline"
                tts.speak("Jarvis is offline", TextToSpeech.QUEUE_FLUSH, null, null)
                speechRecognizer?.stopListening()
                voskSpeechService?.stop()
            }
        }

        // অ্যালার্ম অন/অফ করার সুইচ
        switchAlarm.setOnCheckedChangeListener { _, isOn ->
            if (isOn) {
                setAlarm(30) // ৩০ মিনিটের জন্য
                Toast.makeText(this, "Alarm Enabled (30 mins)", Toast.LENGTH_SHORT).show()
            } else {
                cancelAlarm()
                Toast.makeText(this, "Alarm Disabled", Toast.LENGTH_SHORT).show()
            }
        }

        btnTorch.setOnClickListener { toggleFlashlight() }
        btnScreenTime.setOnClickListener { 
            val time = getScreenTimeHours()
            statusText.text = "Today's Screen Time: $time hours"
            checkScreenTimeAlert(time) 
        }
        btnNotificationPermission.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun handleCommand(text: String) {
        if (text.contains("play a song") || text.contains("gan chalao") || text.contains("song play koro")) {
            playSong("")
        } else if (text.contains("play the") && text.contains("song")) {
            val songName = text.substringAfter("play the").substringBefore("song").trim()
            playSong(songName)
        } else if (text.contains("jarvis")) {
            askGemini(text.replace("jarvis", "").trim())
        }
    }

    private fun playSong(songName: String) {
        val musicUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val musicCursor = contentResolver.query(musicUri, null, null, null, null)

        if (musicCursor != null && musicCursor.moveToFirst()) {
            val titleColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val idColumn = musicCursor.getColumnIndex(MediaStore.Audio.Media._ID)
            
            do {
                val title = musicCursor.getString(titleColumn).lowercase(Locale.getDefault())
                if (songName.isEmpty() || title.contains(songName.lowercase(Locale.getDefault()))) {
                    val id = musicCursor.getLong(idColumn)
                    val contentUri = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    
                    val intent = Intent(Intent.ACTION_VIEW)
                    intent.setDataAndType(contentUri, "audio/*")
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(intent)
                    
                    tts.speak("Playing $title", TextToSpeech.QUEUE_FLUSH, null, null)
                    return
                }
            } while (musicCursor.moveToNext())
        }
        tts.speak("Sorry, I couldn't find that song.", TextToSpeech.QUEUE_FLUSH, null, null)
    }

    private fun setAlarm(minutes: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java)
        intent.putExtra("user_name", editName.text.toString())
        val pendingIntent = PendingIntent.getBroadcast(this, 2, intent, PendingIntent.FLAG_IMMUTABLE)
        val triggerTime = SystemClock.elapsedRealtime() + (minutes * 60 * 1000)
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerTime, pendingIntent)
    }

    private fun cancelAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(this, 2, intent, PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
    }

    private fun setupHourlyScreenTimeAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, ScreenTimeReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(this, 1, intent, PendingIntent.FLAG_IMMUTABLE)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.HOUR_OF_DAY, 1)
        alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, AlarmManager.INTERVAL_HOUR, pendingIntent)
    }

    private fun askGemini(prompt: String) {
        if (prompt.isEmpty()) return
        MainScope().launch {
            try {
                val response = gemini.generateContent(prompt)
                response.text?.let { reply ->
                    tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, null)
                    statusText.text = reply
                }
            } catch (e: Exception) {
                tts.speak("Sorry, I couldn't connect to Gemini.", TextToSpeech.QUEUE_FLUSH, null, null)
            }
        }
    }

    private fun toggleFlashlight() {
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            val cameraId = cameraManager.cameraIdList[0]
            isTorchOn = !isTorchOn
            cameraManager.setTorchMode(cameraId, isTorchOn)
        } catch (e: Exception) {}
    }

    private fun getScreenTimeHours(): Long {
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val currentTime = System.currentTimeMillis()
        val startTime = currentTime - (24 * 60 * 60 * 1000)
        val usageStatsList = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, currentTime)
        var totalTime = 0L
        for (usageStats in usageStatsList) totalTime += usageStats.totalTimeInForeground
        return totalTime / (1000 * 60 * 60)
    }

    private fun checkScreenTimeAlert(hours: Long) {
        val messages = listOf("your screen time hit 1 hour today. 😃", "your screen time hit 2 hours today. 😀", "your screen time hit 3 hours today. 😇", "your screen time hit 4 hours today. 😊", "your screen time hit 5 hours today. 😝", "your screen time hit 6 hours today. 😜", "your screen time hit 7 hours today, put the phone down now! 😡", "your screen time hit 8 hours today, are you serious? 😤", "your screen time hit 9 hours today, enough now! 🤬", "your screen time hit 10 hours today, stop it right now! 😠", "your screen time hit 11 hours today, i am really angry now! 👿", "your screen time hit 12 hours today, put the phone down or else! 💢", "your screen time hit 13 hours today, have you lost your mind? 😾", "your screen time hit 14 hours today, i said put it down! 🤯", "your screen time hit 15 hours today, this is too much now! 😖", "your screen time hit 16 hours today, stop staring at the phone! 😫", "your screen time hit 17 hours today, i am done telling you! 💥", "your screen time hit 18 hours today, put it down right now! 🔥", "your screen time hit 19 hours today, do you even hear me? 😤", "your screen time hit 20 hours today, this is not funny anymore! 😩", "your screen time hit 21 hours today, enough is enough! 😑", "your screen time hit 22 hours today, i will take the phone away! 🙄", "your screen time hit 23 hours today, last warning! 💣", "your screen time hit 24 hours today, full day on phone, seriously? 😵")
        if (hours in 1..24) tts.speak(messages[(hours - 1).toInt()], TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        tts.shutdown()
        speechRecognizer?.destroy()
        voskSpeechService?.stop()
    }
}
