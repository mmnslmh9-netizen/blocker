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
        val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(Color.parseColor("#060B19")) }
        try {
            assets.open("poster.jpg").use { s ->
                val bmp = BitmapFactory.decodeStream(s)
                if (bmp != null) iv.setImageBitmap(bmp) else iv.setImageResource(R.drawable.ic_launcher)
            }
        } catch (t: Throwable) { iv.setImageResource(R.drawable.ic_launcher) }
        setContentView(iv)
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 1600)
    }
}
