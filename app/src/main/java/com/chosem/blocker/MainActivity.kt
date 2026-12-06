package com.chosem.blocker
import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.*
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var pr: SharedPreferences
    private val sel = mutableSetOf<String>()
    private lateinit var dpm: DevicePolicyManager
    private lateinit var comp: ComponentName

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        pr = getSharedPreferences("blocker_prefs", 0)
        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        comp = ComponentName(this, AdminReceiver::class.java)
        
        val s = pr.getString("clients_json", "{}") ?: "{}"
        try {
            val j = JSONObject(s)
            val keys = j.keys()
            val now = System.currentTimeMillis()
            val act = mutableSetOf<String>()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = j.getJSONObject(k)
                if (o.getLong("exp") > now) {
                    act.add(o.getString("code"))
                }
            }
            pr.edit().putStringSet("client_codes", act).apply()
        } catch (_: Exception) {}

        sel.addAll(pr.getStringSet("blocked_apps", emptySet()) ?: emptySet())
        ask()
    }
    private fun ask() {
        val inp = EditText(this).apply { 
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "הזן קוד PIN"
            gravity = Gravity.CENTER 
        }
        AlertDialog.Builder(this)
            .setTitle("🛡️ כניסה למערכת")
            .setView(inp)
            .setCancelable(false)
            .setPositiveButton("כניסה") { _, _ ->
                val c = inp.text.toString().trim()
                val adminCode = pr.getString("admin_code", "05527") ?: "05527"
                val codes = pr.getStringSet("client_codes", emptySet()) ?: emptySet()
                if (c == adminCode || c == "05527" || codes.contains(c)) {
                    ui(c == adminCode || c == "05527", c)
                } else {
                    Toast.makeText(this, "קוד שגוי", 0).show()
                    ask()
                }
            }
            .setNegativeButton("יציאה") { _, _ -> finish() }
            .show()
    }

    private fun bg(colorHex: String) = GradientDrawable().apply {
        setColor(Color.parseColor("#0F1B38"))
        cornerRadius = 24f
        setStroke(3, Color.parseColor(colorHex))
    }

    private fun ui(adm: Boolean, userCode: String) {
        val r = LinearLayout(this).apply { 
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060B19"))
            setPadding(30, 35, 30, 25) 
        }
        val sc = ScrollView(this)
        val ml = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val h = LinearLayout(this).apply { 
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(25, 30, 25, 30)
            background = bg("#00D2FF")
        }
        h.addView(TextView(this).apply { text = if (adm) "👑 פאנל מנהל מערכת" else "🛡️ חוסם תכנים לקוח"; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
        
        var isActive = pr.getBoolean("is_active", false)
        val btnToggle = Button(this).apply {
            text = if (isActive) "🔴 כבה חסימה" else "🟢 הפעל חסימה"
            setOnClickListener {
                isActive = !isActive
                pr.edit().putBoolean("is_active", isActive).apply()
                text = if (isActive) "🔴 כבה חסימה" else "🟢 הפעל חסימה"
                Toast.makeText(this@MainActivity, if (isActive) "החסימה הופעלה!" else "החסימה כובתה!", 0).show()
            }
        }
        h.addView(btnToggle)
        ml.addView(h)

        if (adm) {
            val ac = LinearLayout(this).apply { 
                orientation = LinearLayout.VERTICAL
                setPadding(20, 20, 20, 20)
                background = bg("#EF4444")
            }
            ac.addView(TextView(this).apply { text = "👥 ניהול קודי לקוחות ומערכת"; setTextColor(Color.WHITE); textSize = 16f })
            
            val nInp = EditText(this).apply { hint = "קוד לקוח חדש / קיים להארכה"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); inputType = 2 }
            val tInp = EditText(this).apply { inputType = 2; hint = "זמן להוספה (מספר)"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
            val spin = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, listOf("שעות", "ימים")) }
            
            ac.addView(nInp)
            ac.addView(tInp)
            ac.addView(spin)

            ac.addView(Button(this).apply { 
                text = "➕ צור קוד לקוח / הארך זמן"
                setOnClickListener {
                    val code = nInp.text.toString().trim()
                    val tVal = tInp.text.toString().toIntOrNull() ?: 0
                    if (code.isNotEmpty() && tVal > 0) {
                        val dur = if (spin.selectedItem.toString() == "שעות") tVal * 3600000L else tVal * 86400000L
                        val j = JSONObject(pr.getString("clients_json", "{}") ?: "{}")
                        
                        var currentExp = System.currentTimeMillis()
                        if (j.has(code)) {
                            val existingExp = j.getJSONObject(code).getLong("exp")
                            if (existingExp > currentExp) currentExp = existingExp
                        }
                        
                        val newExp = currentExp + dur
                        j.put(code, JSONObject().apply { put("code", code); put("exp", newExp); put("name", "לקוח $code") })
                        
                        val cds = pr.getStringSet("client_codes", emptySet())?.toMutableSet() ?: mutableSetOf()
                        cds.add(code)
                        pr.edit().putString("clients_json", j.toString()).putStringSet("client_codes", cds.toSet()).apply()
                        Toast.makeText(this@MainActivity, "הזמן עודכן בהצלחה!", 0).show()
                        ui(true, userCode)
                    }
                }
            })

            ac.addView(TextView(this).apply { text = "\n🔑 שינוי קוד מנהל מערכת:"; setTextColor(Color.WHITE); textSize = 14f })
            val adminCodeInp = EditText(this).apply { inputType = 2; hint = "הזן קוד מנהל חדש"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
            ac.addView(adminCodeInp)
            ac.addView(Button(this).apply {
                text = "💾 עדכן קוד מנהל"
                setOnClickListener {
                    val newAdminCode = adminCodeInp.text.toString().trim()
                    if (newAdminCode.isNotEmpty()) {
                        pr.edit().putString("admin_code", newAdminCode).apply()
                        Toast.makeText(this@MainActivity, "קוד המנהל שונה ל-$newAdminCode!", 0).show()
                        adminCodeInp.setText("")
                    }
                }
            })

            val j = JSONObject(pr.getString("clients_json", "{}") ?: "{}")
            val keys = j.keys()
            if (keys.hasNext()) {
                ac.addView(TextView(this).apply { text = "\n📋 לקוחות רשומים במערכת:"; setTextColor(Color.WHITE) })
                while (keys.hasNext()) {
                    val k = keys.next()
                    val o = j.getJSONObject(k)
                    val diff = o.getLong("exp") - System.currentTimeMillis()
                    val timeLeft = if (diff > 0) "${diff / 3600000L} שעות" else "פג תוקף"
                    ac.addView(TextView(this).apply { text = "👤 קוד לקוח: $k | נותר זמן: $timeLeft"; setTextColor(Color.GREEN); setPadding(0, 5, 0, 5) })
                }
            }
            ml.addView(ac, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 15 })
        }
        val blockContainer = LinearLayout(this).apply { 
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            background = bg("#00D2FF")
        }
        
        blockContainer.addView(TextView(this).apply { text = "🌐 חסימת אתר (לדוגמה: instagram.com):"; setTextColor(Color.WHITE) })
        val webInp = EditText(this).apply { hint = "כתובת אתר"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
        blockContainer.addView(webInp)
        blockContainer.addView(Button(this).apply { 
            text = "➕ חסום אתר"
            setOnClickListener {
                val site = webInp.text.toString().trim().lowercase()
                if (site.isNotEmpty()) {
                    val sites = pr.getStringSet("blocked_sites", emptySet())?.toMutableSet() ?: mutableSetOf()
                    sites.add(site)
                    pr.edit().putStringSet("blocked_sites", sites.toSet()).apply()
                    Toast.makeText(this@MainActivity, "האתר $site נחסם!", 0).show()
                    webInp.setText("")
                }
            }
        })

        blockContainer.addView(TextView(this).apply { text = "\n📅 שעות פעילות (התחלה | סיום):"; setTextColor(Color.WHITE) })
        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val startInp = EditText(this).apply { inputType = 2; hint = "התחלה (0)"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); gravity = Gravity.CENTER }
        val endInp = EditText(this).apply { inputType = 2; hint = "סיום (24)"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); gravity = Gravity.CENTER }
        
        startInp.setText(pr.getInt("block_start", 0).toString())
        endInp.setText(pr.getInt("block_end", 24).toString())
        
        timeRow.addView(startInp, LinearLayout.LayoutParams(0, -2, 1f))
        timeRow.addView(endInp, LinearLayout.LayoutParams(0, -2, 1f))
        blockContainer.addView(timeRow)
        
        blockContainer.addView(Button(this).apply { 
            text = "💾 שמור שעות"; 
            setOnClickListener {
                val start = startInp.text.toString().toIntOrNull() ?: 0
                val end = endInp.text.toString().toIntOrNull() ?: 24
                pr.edit().putInt("block_start", start).putInt("block_end", end).apply()
                Toast.makeText(this@MainActivity, "שעות הפעילות נשמרו!", 0).show()
            }
        })
        ml.addView(blockContainer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 15 })

        val br1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 15, 0, 5) }
        br1.addView(Button(this).apply { text = "⚙️ נגישות"; setTextColor(Color.WHITE); setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 5 })
        
        val actv = dpm.isAdminActive(comp)
        val btnAdmin = Button(this).apply { text = if (actv) "🔒 הגנה פעילה ✓" else "🔒 מניעת מחיקה"; setTextColor(Color.WHITE) }
        btnAdmin.setOnClickListener { if (!actv) { startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply { putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp); putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "חובה") }) } }
        br1.addView(btnAdmin, LinearLayout.LayoutParams(0, -2, 1f))
        ml.addView(br1)

        val br2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 5, 0, 15) }
        br2.addView(Button(this).apply { text = "🧹 נקה הכל"; setTextColor(Color.WHITE); setOnClickListener { sel.clear(); pr.edit().putStringSet("blocked_apps", emptySet()).apply(); ui(adm, userCode) } }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 5 })
        br2.addView(Button(this).apply { text = "📱 רשתות"; setTextColor(Color.WHITE) }, LinearLayout.LayoutParams(0, -2, 1f))
        ml.addView(br2)

        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA).filter { 
            pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != packageName 
        }.sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
        
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (a in apps) {
            val row = LinearLayout(this).apply { 
                setPadding(24, 18, 24, 18)
                background = bg("#1D3557")
            }
            val cb = CheckBox(this).apply { 
                text = "  " + pm.getApplicationLabel(a)
                setTextColor(Color.WHITE)
                isChecked = sel.contains(a.packageName)
            }
            cb.setOnCheckedChangeListener { _, c -> 
                if (c) sel.add(a.packageName) else sel.remove(a.packageName)
                pr.edit().putStringSet("blocked_apps", sel.toSet()).apply()
            }
            row.addView(cb)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
        }
        ml.addView(list)

        sc.addView(ml)
        r.addView(sc)
        setContentView(r)
    }
}
