package com.example.jarvis

import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var tts: TextToSpeech
    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var gemini: GenerativeModel
    private var isTorchOn = false
    private lateinit var statusText: TextView
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val editName = findViewById<EditText>(R.id.editName)
        val switchJarvis = findViewById<Switch>(R.id.switchJarvis)
        val btnTorch = findViewById<Button>(R.id.btnTorch)
        val btnStartOrb = findViewById<Button>(R.id.btnStartOrb)
        statusText = findViewById(R.id.textStatus)

        // ⚠️ এখানে আপনার API Key বসান
        gemini = GenerativeModel("gemini-1.5-flash", "YOUR_API_KEY_HERE")
        
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts.language = Locale.US }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.get(0)?.lowercase()
                if (text != null && text.contains("jarvis")) {
                    handleCommand(text.replace("jarvis", "").trim())
                }
            }
            override fun onError(error: Int) {}
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            mediaPlayer = MediaPlayer.create(this, R.raw.intro_voice)
            mediaPlayer?.start()
        } catch (e: Exception) {}

        switchJarvis.setOnCheckedChangeListener { _, isOn ->
            if (isOn) {
                statusText.text = "✅ Jarvis Ready"
                tts.speak("Jarvis is online", TextToSpeech.QUEUE_FLUSH, null, null)
                speechRecognizer.startListening(speechIntent)
            } else {
                statusText.text = "❌ Jarvis Offline"
                tts.speak("Jarvis is offline", TextToSpeech.QUEUE_FLUSH, null, null)
                speechRecognizer.stopListening()
            }
        }

        btnTorch.setOnClickListener { toggleFlashlight() }
        btnStartOrb.setOnClickListener { 
            startService(Intent(this, FloatingOrbService::class.java)) 
        }
    }

    // 🎯 প্রথম ২০টি ফিচারের মেইন হ্যান্ডলার
    private fun handleCommand(command: String) {
        // ফিচার ১, ২, ৪, ৫, ২১ (টর্চ/মিউজিক লোকাল)
        if (command.contains("flashlight") || command.contains("torch")) {
            toggleFlashlight()
            tts.speak("Toggling flashlight", TextToSpeech.QUEUE_FLUSH, null, null)
        } else if (command.contains("play")) {
            playSong(command.replace("play", "").replace("song", "").trim())
        } else {
            // ফিচার ৩, ৬-২০ (Gemini API দিয়ে সব বুদ্ধিমত্তা)
            MainScope().launch {
                try {
                    // Gemini-কে বলা হচ্ছে সে যেন বাংলা/বাংলিশ/হিন্দি বোঝে, 
                    // তথ্য দেয়, গল্প লিখে, কোড করে, গণনা করে, সারাংশ ও অনুবাদ করে
                    val prompt = """
                        You are Jarvis, an advanced AI assistant. 
                        You understand Bengali, English, and Hindi perfectly.
                        You can:
                        1. Understand natural language.
                        2. Recognize voice commands (via app input).
                        3. Support multilingual (Bengali, English, Hindi).
                        4. Remember context (within this session).
                        5. Search and answer questions.
                        6. Be creative (write stories/poems).
                        7. Help with coding.
                        8. Do math and logic.
                        9. Summarize and translate.
                        10. Explain step-by-step.
                        11. Do creative writing and brainstorming.
                        12. Voice-to-text (you receive text from voice).
                        13. Draft messages/emails.
                        14. Real-time translation.
                        15. Transcribe and summarize meetings (if text provided).
                        16. Detect emotion (from text).
                        17. Give empathetic answers.
                        18. Personalize answers (remember user name: ${findViewById<EditText>(R.id.editName).text}).
                        19. Proactive suggestions.
                        20. Learn from feedback.

                        Answer in the same language the user asked. 
                        If the user asks for code, provide code. 
                        If they ask for math, solve it step-by-step.
                        Always be helpful and polite.

                        User's command: $command
                    """.trimIndent()
                    
                    val response = gemini.generateContent(prompt)
                    val reply = response.text ?: "I didn't get that."
                    
                    tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, null)
                    statusText.text = reply
                    
                } catch (e: Exception) {
                    tts.speak("Sorry, I couldn't connect to Gemini.", TextToSpeech.QUEUE_FLUSH, null, null)
                }
            }
        }
    }

    private fun toggleFlashlight() {
        val cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
        try {
            val cameraId = cameraManager.cameraIdList[0]
            isTorchOn = !isTorchOn
            cameraManager.setTorchMode(cameraId, isTorchOn)
        } catch (e: Exception) {}
    }

    private fun playSong(songName: String) {
        val cursor = contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, null, null, null, null)
        if (cursor != null && cursor.moveToFirst()) {
            val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            do {
                val title = cursor.getString(titleCol).lowercase()
                if (songName.isEmpty() || title.contains(songName)) {
                    val uri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, cursor.getString(idCol))
                    startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "audio/*"))
                    return
                }
            } while (cursor.moveToNext())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
        speechRecognizer.destroy()
        mediaPlayer?.release()
    }
}
