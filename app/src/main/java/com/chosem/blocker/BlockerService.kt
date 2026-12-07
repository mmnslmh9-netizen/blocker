package com.chosem.blocker
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.util.Calendar

class BlockerService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == "com.chosem.blocker") return

        val pr = getSharedPreferences("blocker_prefs", Context.MODE_PRIVATE)
        if (!pr.getBoolean("is_active", false)) return

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val start = pr.getInt("block_start", 0)
        val end = pr.getInt("block_end", 24)
        val inTime = if (start <= end) hour in start until end else hour >= start || hour < end
        if (!inTime) return

        val blockedApps = pr.getStringSet("blocked_apps", emptySet()) ?: emptySet()
        if (blockedApps.contains(pkg)) {
            val intent = Intent(this, BlockActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(intent)
        }
    }

    override fun onInterrupt() {}
}
