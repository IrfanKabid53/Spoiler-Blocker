package com.spoilershield.service

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.spoilershield.data.MaskMode

/** The shield card drawn over a spoiler. Plain Views: lightweight and safe inside an accessibility overlay window. */
class SpoilerOverlayView(ctx: Context, private val onReveal: () -> Unit, private val onScroll: () -> Unit) : FrameLayout(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private var collapsed = false
    private var lastSig = ""
    private var req: OverlayRequest? = null

    init {
        isClickable = true
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0xFF140F28.toInt(), 0xFF0A0B14.toInt())
        ).apply {
            cornerRadius = 16 * d
            setStroke((1 * d).toInt(), 0x998B5CF6.toInt())
        }
    }

    fun bind(r: OverlayRequest) {
        req = r
        val tight = r.mode == MaskMode.TEXT_SHIELD || r.rect.height() < 190 * d || r.rect.width() < 220 * d
        val compact = tight || collapsed
        val sig = "$compact|${r.terms}|${r.profileName}"
        if (sig == lastSig) return
        lastSig = sig
        removeAllViews()
        if (compact) buildCompact() else buildFull(r)
    }

    private fun buildCompact() {
        val wide = (req?.rect?.width() ?: 0) >= 260 * d
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(label(if (wide) "SPOILER HIDDEN  ·  TAP TO REVEAL" else "SPOILER HIDDEN", 10.5f, 0xFFA78BFA.toInt(), true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { onReveal() }
        }, LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        if (wide) row.addView(pill("Scroll down \u2193", false) { onScroll() }.apply {
            setPadding((12 * d).toInt(), (5 * d).toInt(), (12 * d).toInt(), (5 * d).toInt()); textSize = 11f
        }, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = (10 * d).toInt() })
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    private fun buildFull(r: OverlayRequest) {
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val p = (14 * d).toInt()
            setPadding(p, p, p, p)
        }
        col.addView(label("SHIELD ACTIVATED", 10.5f, 0xFFA78BFA.toInt(), true))
        col.addView(label("Potential spoiler detected.", 17f, 0xFFF4F4F8.toInt(), false).apply { setTypeface(typeface, Typeface.BOLD); topPad(4) })
        col.addView(label("This content may contain spoilers for:", 12f, 0xFFA0A4B8.toInt(), false).apply { topPad(6) })
        col.addView(label(r.profileName, 14f, 0xFFF4F4F8.toInt(), false).apply { setTypeface(typeface, Typeface.BOLD) })
        col.addView(label(r.terms.take(3).joinToString("  ") { "[$it]" }, 12f, 0xFF60A5FA.toInt(), false).apply { topPad(6) })
        val row = LinearLayout(context).apply { gravity = Gravity.CENTER; topPad(10) }
        row.addView(pill("Reveal Content", true) { onReveal() })
        row.addView(View(context), LinearLayout.LayoutParams((8 * d).toInt(), 1))
        row.addView(pill("Keep Hidden", false) { collapsed = true; lastSig = ""; req?.let { bind(it) } })
        col.addView(row)
        val row2 = LinearLayout(context).apply { gravity = Gravity.CENTER; topPad(8) }
        row2.addView(pill("Scroll down \u2193", false) { onScroll() })
        col.addView(row2)
        addView(col, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    private fun label(t: String, sp: Float, color: Int, mono: Boolean) = TextView(context).apply {
        text = t; textSize = sp; setTextColor(color); gravity = Gravity.CENTER
        if (mono) { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); letterSpacing = 0.16f }
    }

    private fun TextView.topPad(dp: Int) { setPadding(paddingLeft, (dp * d).toInt(), paddingRight, paddingBottom) }
    private fun LinearLayout.topPad(dp: Int) { setPadding(paddingLeft, (dp * d).toInt(), paddingRight, paddingBottom) }

    private fun pill(text: String, filled: Boolean, onClick: () -> Unit) = TextView(context).apply {
        this.text = text; textSize = 12f
        setTextColor(if (filled) 0xFFFFFFFF.toInt() else 0xFFD8CCFF.toInt())
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        val h = (10 * d).toInt(); val v = (8 * d).toInt()
        setPadding(h * 2, v, h * 2, v)
        background = GradientDrawable().apply {
            cornerRadius = 40 * d
            if (filled) setColor(0xFF7C3AED.toInt()) else { setColor(0x00000000); setStroke((1 * d).toInt(), 0x888B5CF6.toInt()) }
        }
        setOnClickListener { onClick() }
    }
}
