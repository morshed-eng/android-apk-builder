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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.util.Locale

val NeonGreen = Color(0xFF39FF14)
val JetBlack = Color(0xFF0A0A0A)

class MainActivity : ComponentActivity() {
    private lateinit var tts: TextToSpeech
    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var gemini: GenerativeModel
    private var isTorchOn = false
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        gemini = GenerativeModel("gemini-1.5-flash", "YOUR_API_KEY_HERE")
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts.language = Locale.US }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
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

        setContent {
            MaterialTheme {
                HomeScreen(
                    onStartListening = { speechRecognizer.startListening(speechIntent) },
                    onToggleTorch = { toggleFlashlight() },
                    onStartOrb = { startService(Intent(this, FloatingOrbService::class.java)) }
                )
            }
        }
    }

    private fun handleCommand(command: String) {
        if (command.contains("flashlight") || command.contains("torch")) {
            toggleFlashlight()
            tts.speak("Toggling flashlight", TextToSpeech.QUEUE_FLUSH, null, null)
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

@Composable
fun HomeScreen(
    onStartListening: () -> Unit,
    onToggleTorch: () -> Unit,
    onStartOrb: () -> Unit
) {
    var geminiToggle by remember { mutableStateOf(true) }
    var torchToggle by remember { mutableStateOf(false) }
    var alarmToggle by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(JetBlack).padding(16.dp)
    ) {
        Text("🤖 Jarvis Core", color = NeonGreen, style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(20.dp))

        ToggleRow("Gemini AI", geminiToggle) { geminiToggle = it }
        ToggleRow("Flashlight", torchToggle) { torchToggle = it; onToggleTorch() }
        ToggleRow("Emergency Alarm", alarmToggle) { alarmToggle = it }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onStartOrb,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
        ) {
            Text("Show 3D Orb", color = JetBlack)
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onStartListening,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
        ) {
            Text("Talk to Jarvis", color = JetBlack)
        }
    }
}

@Composable
fun ToggleRow(title: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = title, color = Color.White)
        Switch(checked = checked, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen))
    }
}
