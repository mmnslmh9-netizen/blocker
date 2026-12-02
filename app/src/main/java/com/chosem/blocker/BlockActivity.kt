package com.chosem.blocker
import android.app.Activity
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
class BlockActivity : Activity() {
    override fun onCreate(b: Bundle?) { super.onCreate(b) }
    override fun onResume() {
        super.onResume()
        val pkg = intent.getStringExtra("pkg") ?: ""
        val r = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#060B19")); gravity = Gravity.CENTER; setPadding(60, 60, 60, 60) }
        val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(50, 60, 50, 60); background = GradientDrawable().apply { setColor(Color.parseColor("#0F1B38")); cornerRadius = 40f; setStroke(4, Color.parseColor("#00D2FF")) } }
        c.addView(TextView(this).apply { text = if (pkg == "settings_guard") "🔒 הגדרות מוגנות" else "🛡️ אבטחת אפליקציה"; textSize = 25f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
        val inp = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD; hint = "••••"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE); textSize = 24f; gravity = Gravity.CENTER }
        c.addView(inp)
        c.addView(Button(this).apply {
            text = "פתיחה"
            setOnClickListener {
                val entered = inp.text.toString().trim()
                val pr = getSharedPreferences("blocker_prefs", 0)
                val codes = pr.getStringSet("client_codes", emptySet()) ?: emptySet()
                if (entered == "1122" || codes.contains(entered)) {
                    BlockerService.uPkg = pkg
                    BlockerService.uTime = System.currentTimeMillis()
                    if (pkg != "settings_guard") { packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) } }
                    finish()
                } else { Toast.makeText(this@BlockActivity, "קוד שגוי", 0).show() }
            }
        })
        r.addView(c); setContentView(r)
    }
    override fun onBackPressed() { moveTaskToBack(true); finish() }
}
