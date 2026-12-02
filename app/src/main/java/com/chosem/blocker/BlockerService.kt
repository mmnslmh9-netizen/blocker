package com.chosem.blocker
import android.accessibilityservice.AccessibilityService
import android.content.*
import android.view.accessibility.AccessibilityEvent
class BlockerService : AccessibilityService() {
    companion object { var uPkg: String? = null; var uTime = 0L }
    private var last = 0L
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val p = e?.packageName?.toString() ?: return
        if (p == "com.chosem.blocker" || p == packageName || p == "com.android.systemui" || p.contains("launcher")) return
        val pr = getSharedPreferences("blocker_prefs", 0)
        if (!pr.getBoolean("is_active", false)) return
        val isSet = p == "com.android.settings" || p.contains("packageinstaller")
        val txt = e.text?.any { val s = it.toString(); s.contains("חוסם") || s.contains("מנהל") || s.contains("Admin") }
        if (!pr.getStringSet("blocked_apps", emptySet())!!.contains(p) && !(isSet&&txt==true)) return
        val target = if (isSet && txt == true) "settings_guard" else p
        if (target == uPkg && System.currentTimeMillis() - uTime < 60000L) return
        if (System.currentTimeMillis() - last > 700L) {
            last = System.currentTimeMillis()
            performGlobalAction(GLOBAL_ACTION_HOME)
            try {
                startActivity(Intent(this, BlockActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("pkg", target)
                })
            } catch (_: Exception) {}
        }
    }
    override fun onInterrupt() {}
}
