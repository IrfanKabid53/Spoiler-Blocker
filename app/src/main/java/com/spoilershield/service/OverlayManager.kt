package com.spoilershield.service

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import com.spoilershield.data.MaskMode

data class OverlayRequest(
    val key: String,
    val mode: MaskMode,
    val rect: Rect,
    val terms: List<String>,
    val profileName: String
)

/**
 * Draws shields using TYPE_ACCESSIBILITY_OVERLAY windows. This window type is granted to enabled
 * accessibility services and needs NO "display over other apps" permission. Each shield only covers
 * its own rectangle; the rest of the screen stays fully interactive.
 */
class OverlayManager(private val ctx: Context, private val onScroll: () -> Unit, private val onAdded: () -> Unit) {
    private class Holder(val view: SpoilerOverlayView, val lp: WindowManager.LayoutParams, var rect: Rect)

    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val holders = HashMap<String, Holder>()
    private val revealed = HashSet<String>()
    private val handler = Handler(Looper.getMainLooper())
    private var warning: TextView? = null
    private val hideWarning = Runnable { removeWarning() }

    val hasOverlays get() = holders.isNotEmpty()
    val warningShown get() = warning != null
    fun rects(): List<Rect> = holders.values.map { it.rect }

    fun sync(reqs: List<OverlayRequest>) {
        val keep = HashSet<String>()
        for (r in reqs) {
            if (r.key in revealed) continue
            keep += r.key
            val h = holders[r.key]
            if (h == null) add(r) else {
                if (h.rect != r.rect) move(h, r.rect)
                h.view.bind(r)
            }
        }
        val it = holders.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.key !in keep) { safeRemove(e.value.view); it.remove() }
        }
    }

    fun showWarning(profile: String) {
        removeWarning()
        val d = ctx.resources.displayMetrics.density
        val tv = TextView(ctx).apply {
            text = "SHIELD  ·  possible spoiler for $profile"
            setTextColor(0xFFF4F4F8.toInt())
            textSize = 12f
            letterSpacing = 0.04f
            setPadding((16 * d).toInt(), (10 * d).toInt(), (16 * d).toInt(), (10 * d).toInt())
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 40 * d
                setColor(0xEE151030.toInt())
                setStroke((1 * d).toInt(), 0xAA8B5CF6.toInt())
            }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (72 * d).toInt() }
        runCatching { wm.addView(tv, lp); warning = tv; handler.postDelayed(hideWarning, 3500) }
    }

    fun clearAll(resetRevealed: Boolean) {
        holders.values.forEach { safeRemove(it.view) }
        holders.clear()
        removeWarning()
        if (resetRevealed) revealed.clear()
    }

    private fun removeWarning() {
        handler.removeCallbacks(hideWarning)
        warning?.let { w -> runCatching { wm.removeView(w) } }
        warning = null
    }

    private fun add(r: OverlayRequest) {
        val view = SpoilerOverlayView(ctx, {
            revealed += r.key
            holders.remove(r.key)?.let { safeRemove(it.view) }
        }, onScroll)
        view.bind(r)
        val lp = WindowManager.LayoutParams(
            r.rect.width(), r.rect.height(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = r.rect.left
            y = r.rect.top
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        runCatching {
            wm.addView(view, lp)
            holders[r.key] = Holder(view, lp, Rect(r.rect))
            onAdded()
        }
    }

    private fun move(h: Holder, rect: Rect) {
        h.lp.x = rect.left; h.lp.y = rect.top; h.lp.width = rect.width(); h.lp.height = rect.height()
        h.rect = Rect(rect)
        runCatching { wm.updateViewLayout(h.view, h.lp) }
    }

    private fun safeRemove(v: android.view.View) { runCatching { wm.removeView(v) } }
}
