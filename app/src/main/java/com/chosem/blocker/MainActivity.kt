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
        
        // ניקוי לקוחות שפג תוקפם
        val s = pr.getString("clients_json", "{}") ?: "{}"
        try {
            val j = JSONObject(s)
            val keys = j.keys()
            val now = System.currentTimeMillis()
            val rem = mutableListOf<String>()
            val act = mutableSetOf<String>()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = j.getJSONObject(k)
                if (o.getLong("exp") > 0 && now > o.getLong("exp")) rem.add(k) else act.add(o.getString("code"))
            }
            if (rem.isNotEmpty()) {
                rem.forEach { j.remove(it) }
                pr.edit().putString("clients_json", j.toString()).putStringSet("client_codes", act).apply()
            }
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
                val codes = pr.getStringSet("client_codes", emptySet()) ?: emptySet()
                if (c == "1122" || codes.contains(c)) {
                    ui(c == "1122")
                } else {
                    Toast.makeText(this, "קוד שגוי", 0).show()
                    ask()
                }
            }
            .setNegativeButton("יציאה") { _, _ -> finish() }
            .show()
    }

    private fun ui(adm: Boolean) {
        val r = LinearLayout(this).apply { 
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060B19"))
            setPadding(36, 40, 36, 24) 
        }
        val sc = ScrollView(this)
        val ml = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // כותרת עליונה עם מתג הפעלה ראשי
        val h = LinearLayout(this).apply { 
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(30, 36, 30, 36)
            background = GradientDrawable().apply { setColor(Color.parseColor("#0F1B38")); cornerRadius = 32f; setStroke(3, Color.parseColor("#00D2FF")) }
        }
        h.addView(TextView(this).apply { text = if (adm) "👑 פאנל מנהל" else "🛡️ לקוח פעיל"; textSize = 24f; setTextColor(Color.WHITE) })
        
        val sw = Switch(this).apply { 
            text = "חסימה פעילה"
            setTextColor(Color.WHITE)
            isChecked = pr.getBoolean("is_active", false)
        }
        sw.setOnCheckedChangeListener { _, on -> pr.edit().putBoolean("is_active", on).apply() }
        h.addView(sw)
        ml.addView(h)

        // חלק מנהל בלבד - יצירת לקוחות חדשים
        if (adm) {
            val ac = LinearLayout(this).apply { 
                orientation = LinearLayout.VERTICAL
                setPadding(24, 24, 24, 24)
                background = GradientDrawable().apply { setColor(Color.parseColor("#0F1B38")); cornerRadius = 32f; setStroke(3, Color.parseColor("#EF4444")) }
            }
            val nInp = EditText(this).apply { hint = "שם הלקוח"; setTextColor(Color.WHITE) }
            val cInp = EditText(this).apply { inputType = 2; hint = "קוד PIN ללקוח"; setTextColor(Color.WHITE) }
            val tInp = EditText(this).apply { inputType = 2; hint = "זמן במספר"; setTextColor(Color.WHITE) }
            val spin = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, listOf("שעות", "ימים")) }
            
            ac.addView(nInp)
            ac.addView(cInp)
            ac.addView(tInp)
            ac.addView(spin)

            ac.addView(Button(this).apply { 
                text = "➕ צור לקוח"
                setOnClickListener {
                    val name = nInp.text.toString().trim()
                    val code = cInp.text.toString().trim()
                    val tVal = tInp.text.toString().toIntOrNull() ?: 0
                    if (name.isNotEmpty() && code.isNotEmpty() && tVal > 0) {
                        val dur = if (spin.selectedItem.toString() == "שעות") tVal * 3600000L else tVal * 86400000L
                        val j = JSONObject(pr.getString("clients_json", "{}") ?: "{}")
                        j.put(name, JSONObject().apply { put("code", code); put("exp", System.currentTimeMillis() + dur); put("name", name) })
                        val cds = pr.getStringSet("client_codes", emptySet())?.toMutableSet() ?: mutableSetOf()
                        cds.add(code)
                        pr.edit().putString("clients_json", j.toString()).putStringSet("client_codes", cds.toSet()).apply()
                        ui(true)
                    }
                }
            })

            val j = JSONObject(pr.getString("clients_json", "{}") ?: "{}")
            val keys = j.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = j.getJSONObject(k)
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(TextView(this).apply { text = "👤 $k (PIN: ${o.getString("code")})"; setTextColor(Color.WHITE) }, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(Button(this).apply { 
                    text = "X"
                    setOnClickListener {
                        j.remove(k)
                        val cds = pr.getStringSet("client_codes", emptySet())?.toMutableSet() ?: mutableSetOf()
                        cds.remove(o.getString("code"))
                        pr.edit().putString("clients_json", j.toString()).putStringSet("client_codes", cds.toSet()).apply()
                        ui(true)
                    }
                })
                ac.addView(row)
            }
            ml.addView(ac, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })
        }

        // חלק משותף (גם למנהל וגם ללקוח) - כפתורי מערכת ורשימת אפליקציות לחסימה
        val br = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 18, 0, 16) }
        br.addView(Button(this).apply { 
            text = "נגישות"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(Color.parseColor("#0F1B38")); cornerRadius = 32f; setStroke(3, Color.parseColor("#1D3557")) }
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 8 })

        val actv = dpm.isAdminActive(comp)
        br.addView(Button(this).apply { 
            text = if (actv) "פעיל ✓" else "מניעת מחיקה"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(Color.parseColor("#0F1B38")); cornerRadius = 32f; setStroke(3, Color.parseColor("#1D3557")) }
            setOnClickListener {
                if (!actv) {
                    startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply { 
                        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "חובה") 
                    })
                }
            }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        ml.addView(br)

        // רשימת האפליקציות לחסימה (מופיעה גם למנהל וגם ללקוח)
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA).filter { 
            pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != packageName 
        }.sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
        
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        for (a in apps) {
            val row = LinearLayout(this).apply { 
                setPadding(24, 18, 24, 18)
                background = GradientDrawable().apply { setColor(Color.parseColor("#0F1B38")); cornerRadius = 32f; setStroke(3, Color.parseColor("#1D3557")) }
            }
            row.addView(CheckBox(this).apply { 
                text = " " + pm.getApplicationLabel(a)
                setTextColor(Color.WHITE)
                isChecked = sel.contains(a.packageName)
                setOnCheckedChangeListener { _, c -> 
                    if (c) sel.add(a.packageName) else sel.remove(a.packageName)
                    pr.edit().putStringSet("blocked_apps", sel.toSet()).apply()
                }
            })
            list.addView(row)
        }
        ml.addView(list)

        sc.addView(ml)
        r.addView(sc)
        setContentView(r)
    }
}
