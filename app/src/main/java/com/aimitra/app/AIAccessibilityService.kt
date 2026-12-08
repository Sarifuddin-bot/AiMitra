package com.aimitra.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class AIAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AIAccessibilityService? = null
    }

    private var overlay: View? = null

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        dismissConfirm()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    // ---------- Global actions ----------
    fun back(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun home(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun recents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    // ---------- Gestures ----------
    fun tap(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        return dispatchGesture(g, null, null)
    }

    private fun swipe(x1: Float, y1: Float, x2: Float, y2: Float): Boolean {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 200))
            .build()
        return dispatchGesture(g, null, null)
    }

    fun scroll(down: Boolean): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        return if (down) swipe(w / 2, h * 0.7f, w / 2, h * 0.3f)
        else swipe(w / 2, h * 0.3f, w / 2, h * 0.7f)
    }

    // ---------- Click by text ----------
    fun clickText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = root.findAccessibilityNodeInfosByText(text)
        for (n in nodes) {
            var cur: AccessibilityNodeInfo? = n
            while (cur != null) {
                val isAvatar = cur.className?.contains("ImageView") == true ||
                        cur.contentDescription?.toString()?.contains("photo", ignoreCase = true) == true ||
                        cur.contentDescription?.toString()?.contains("picture", ignoreCase = true) == true
                if (cur.isClickable && cur.isEnabled && !isAvatar) {
                    if (cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                }
                cur = cur.parent
            }
            val r = Rect()
            n.getBoundsInScreen(r)
            if (!r.isEmpty) return tap(r.exactCenterX(), r.exactCenterY())
        }
        return false
    }

    // ---------- Type text ----------
    fun typeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: findEditable(root) ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findEditable(n: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (n == null) return null
        if (n.isEditable) return n
        for (i in 0 until n.childCount) {
            val r = findEditable(n.getChild(i))
            if (r != null) return r
        }
        return null
    }

    // ---------- Read screen (text only, password fields skipped) ----------
    fun readScreen(): String {
        val root = rootInActiveWindow ?: return "(screen nahi padh paya)"
        val sb = StringBuilder()
        val count = intArrayOf(0)
        walk(root, sb, count)
        return if (sb.isEmpty()) "(screen par koi text nahi mila)" else sb.toString()
    }

    private fun walk(n: AccessibilityNodeInfo?, sb: StringBuilder, count: IntArray) {
        if (n == null || count[0] >= 150) return
        if (n.isPassword) return
        if (n.isVisibleToUser) {
            val label = (n.text ?: n.contentDescription)?.toString()
            if (!label.isNullOrBlank() || n.isEditable) {
                val r = Rect()
                n.getBoundsInScreen(r)
                sb.append("- \"").append((label ?: "").take(120)).append("\"")
                if (n.isEditable) sb.append(" [input]")
                if (n.isClickable) sb.append(" [clickable]")
                sb.append(" @").append(r.centerX()).append(",").append(r.centerY()).append("\n")
                count[0]++
            }
        }
        for (i in 0 until n.childCount) walk(n.getChild(i), sb, count)
    }

    // ---------- Confirm overlay (works on top of any app) ----------
    fun showConfirm(msg: String, cb: (Boolean) -> Unit) {
        dismissConfirm()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * d).toInt(), (14 * d).toInt(), (16 * d).toInt(), (10 * d).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F2202030"))
                cornerRadius = 20 * d
            }
        }
        val tv = TextView(this).apply {
            text = msg
            setTextColor(Color.WHITE)
            textSize = 15f
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        val no = Button(this).apply { text = "Nahi" }
        val yes = Button(this).apply { text = "Haan, karo" }
        no.setOnClickListener {
            dismissConfirm()
            cb(false)
        }
        yes.setOnClickListener {
            dismissConfirm()
            cb(true)
        }
        row.addView(no)
        row.addView(yes)
        box.addView(tv)
        box.addView(row)

        val lp = WindowManager.LayoutParams(
            resources.displayMetrics.widthPixels - (32 * d).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        lp.y = (24 * d).toInt()
        wm.addView(box, lp)
        overlay = box
    }

    fun dismissConfirm() {
        val v = overlay ?: return
        overlay = null
        try {
            (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(v)
        } catch (e: Exception) {
        }
    }
}
