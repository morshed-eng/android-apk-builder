package com.example.jarvis

import android.media.MediaPlayer
import android.os.Bundle
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // ১. স্ক্রিনের জিনিসগুলো খুঁজে বের করলাম
        val switchJarvis = findViewById<Switch>(R.id.switchJarvis)
        val textStatus = findViewById<TextView>(R.id.textStatus)

        // ২. অ্যাপ ওপেন হলেই অডিও বাজানোর ব্যবস্থা
        try {
            mediaPlayer = MediaPlayer.create(this, R.raw.intro_voice)
            mediaPlayer?.start()
        } catch (e: Exception) {
            // অডিও না থাকলে অ্যাপ বন্ধ হবে না
        }

        // ৩. সুইচ চাপলে কী হবে সেটা বলে দিলাম
        switchJarvis.setOnCheckedChangeListener { _, isOn ->
            if (isOn) {
                textStatus.text = "✅ Jarvis চালু আছে"
            } else {
                textStatus.text = "❌ Jarvis বন্ধ আছে"
            }
        }
    }

    // অ্যাপ বন্ধ হলে অডিও প্লেয়ারও বন্ধ করে দেবো
    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
