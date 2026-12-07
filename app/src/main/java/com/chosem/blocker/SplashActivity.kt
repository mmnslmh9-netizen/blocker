package com.chosem.blocker
import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView

class SplashActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val iv = ImageView(this).apply { setBackgroundColor(Color.parseColor("#060B19")) }
        try {
            val stream = assets.open("poster.jpg")
            val bmp = BitmapFactory.decodeStream(stream)
            if (bmp != null) iv.setImageBitmap(bmp)
        } catch (_: Exception) {}
        setContentView(iv)
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 1600)
    }
}
