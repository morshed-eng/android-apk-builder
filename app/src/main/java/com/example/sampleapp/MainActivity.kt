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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val editName = findViewById<EditText>(R.id.editName)
        val switchJarvis = findViewById<Switch>(R.id.switchJarvis)
        val btnTorch = findViewById<Button>(R.id.btnTorch)
        val btnStartOrb = findViewById<Button>(R.id.btnStartOrb)
        statusText = findViewById(R.id.textStatus)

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

        switchJarvis.setOnCheckedChangeListener { _, isOn ->
            if (isOn) {
                statusText.text = "✅ Jarvis Ready"
                speechRecognizer.startListening(speechIntent)
            } else {
                statusText.text = "❌ Jarvis Offline"
                speechRecognizer.stopListening()
            }
        }

        btnTorch.setOnClickListener { toggleFlashlight() }
        btnStartOrb.setOnClickListener { 
            startService(Intent(this, FloatingOrbService::class.java)) 
        }
    }

    private fun handleCommand(command: String) {
        if (command.contains("flashlight") || command.contains("torch")) {
            toggleFlashlight()
        } else if (command.contains("play")) {
            playSong(command.replace("play", "").replace("song", "").trim())
        } else {
            MainScope().launch {
                try {
                    val response = gemini.generateContent(command)
                    tts.speak(response.text ?: "No response", TextToSpeech.QUEUE_FLUSH, null, null)
                } catch (e: Exception) {
                    tts.speak("Internet error", TextToSpeech.QUEUE_FLUSH, null, null)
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
}
