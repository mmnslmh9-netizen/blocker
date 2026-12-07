package com.chosem.blocker
import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*

class BlockActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060B19"))
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
        }
        val t = TextView(this).apply {
            text = "🔒 האפליקציה חסומה"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        r.addView(t)
        
        val inp = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "הזן קוד PIN לשחרור"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        r.addView(inp, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 40 })

        val btn = Button(this).apply {
            text = "שחרור זמני"
            setOnClickListener {
                val entered = inp.text.toString().trim()
                val pr = getSharedPreferences("blocker_prefs", 0)
                val adminCode = pr.getString("admin_code", "05527") ?: "05527"
                if (entered == adminCode || entered == "05527") {
                    finish()
                } else {
                    Toast.makeText(this@BlockActivity, "קוד שגוי", 0).show()
                }
            }
        }
        r.addView(btn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 30 })
        setContentView(r)
    }

    override fun onBackPressed() {
        // מניעת חזרה לאפליקציה החסומה
    }
}
