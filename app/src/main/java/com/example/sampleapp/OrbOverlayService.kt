package com.example.jarvis

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView

class OrbOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var orbView: ImageView

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        orbView = ImageView(this)
        orbView.setImageResource(android.R.drawable.ic_menu_compass)
        orbView.setBackgroundColor(0xFF00E5FF.toInt())

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 50
        params.y = 100
        windowManager.addView(orbView, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::orbView.isInitialized) windowManager.removeView(orbView)
    }
}
