package com.spoilershield.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.spoilershield.ShieldApplication
import com.spoilershield.data.AppState
import com.spoilershield.data.Detection
import com.spoilershield.data.MaskMode
import com.spoilershield.data.ShieldRepository
import com.spoilershield.engine.KeywordMatcher
import com.spoilershield.engine.ProtectionPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Event-driven scanner. It does nothing unless protection is running, only reads windows of the
 * selected apps, debounces bursts of events, caps traversal size, and never stores any text.
 */
class ShieldAccessibilityService : AccessibilityService() {
    companion object {
        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected
        private const val MAX_NODES = 1500
        private const val MAX_TEXT = 1200
        private const val RECHECK_MS = 20_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private lateinit var repo: ShieldRepository
    private lateinit var overlays: OverlayManager
    private var matcher: KeywordMatcher? = null
    private var packages: Set<String> = emptySet()
    private var nextRecheck = 0L
    private var running = false
    private var strictSeen = false
    private val labels = HashMap<String, String>()
    private val recorded = HashMap<String, Long>()
    private var autoScroll = true
    private var lastAuto = 0L
    private var autoCount = 0
    private var ocr: OcrScanner? = null
    private var scanImages = false
    private var textActive: List<OverlayRequest> = emptyList()
    private var ocrActive: List<OverlayRequest> = emptyList()
    private var ocrPending = false
    private var lastOcr = 0L
    private val ocrRunnable = Runnable { runOcr() }
    private val scanRunnable = Runnable { scan() }
    private val foregroundRunnable = Runnable { verifyForeground() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = (application as ShieldApplication).repo
        overlays = OverlayManager(this, { scrollPast() }, { onShieldAdded() })
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = s
        s.launch { repo.state.collect { rebuild(it) } }
        _connected.value = true
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        shutdown()
        return super.onUnbind(intent)
    }

    private fun shutdown() {
        handler.removeCallbacksAndMessages(null)
        scope?.cancel(); scope = null
        if (::overlays.isInitialized) clearOverlays(true)
        ocr?.close(); ocr = null
        _connected.value = false
    }

    private fun rebuild(st: AppState) {
        val now = System.currentTimeMillis()
        nextRecheck = now + RECHECK_MS
        val wasRunning = running
        running = ProtectionPolicy.isRunning(st.settings, now)
        val live = if (running) ProtectionPolicy.liveProfiles(st, now) else emptyList()
        packages = ProtectionPolicy.packages(live)
        autoScroll = st.settings.autoScroll
        scanImages = running && st.settings.scanImages
        if (scanImages && ocr == null) ocr = OcrScanner(this)
        if (!scanImages) { ocrActive = emptyList(); handler.removeCallbacks(ocrRunnable); ocrPending = false }
        matcher = if (live.isEmpty()) null else KeywordMatcher(live, st.settings.wholeWord).takeUnless { it.isEmpty }
        if (matcher == null || packages.isEmpty()) clearOverlays(!running && wasRunning)
        else if (running) scheduleScan(100)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val now = System.currentTimeMillis()
        if (now >= nextRecheck) rebuild(repo.state.value)
        if (!running || matcher == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg in packages) {
            val delay = when {
                event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED -> 60L
                strictSeen -> 90L
                else -> 220L
            }
            if (event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED && ocrActive.isNotEmpty()) {
                // Image shields are positioned from a screenshot, so they are stale once the content moves.
                ocrActive = emptyList()
                ocr?.reset()
            }
            if (!scanPending) scheduleScan(delay)
            if (scanImages) scheduleOcr(700)
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && overlays.hasOverlays) {
            handler.removeCallbacks(foregroundRunnable)
            handler.postDelayed(foregroundRunnable, 350)
        }
    }

    private var scanPending = false

    private fun scheduleScan(delay: Long) {
        scanPending = true
        handler.removeCallbacks(scanRunnable)
        handler.postDelayed(scanRunnable, delay)
    }

    private fun verifyForeground() {
        val p = rootInActiveWindow?.packageName?.toString()
        if (p == null || p !in packages) clearOverlays(false)
    }

    private fun scan() {
        scanPending = false
        val m = matcher
        if (!running || m == null) { clearOverlays(false); return }
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString()
        if (pkg == null || pkg !in packages) { clearOverlays(false); return }

        val dm = resources.displayMetrics
        val screen = Rect(0, 0, dm.widthPixels, dm.heightPixels)
        val byRect = LinkedHashMap<String, OverlayRequest>()
        var warnProfile: String? = null
        var strict = false
        val stack = java.util.ArrayDeque<AccessibilityNodeInfo>()
        stack.push(root)
        var visited = 0
        val r = Rect()

        while (stack.isNotEmpty() && visited < MAX_NODES) {
            val n = stack.pop()
            visited++
            if (!n.isVisibleToUser) continue
            val raw = n.text ?: n.contentDescription
            if (!n.isEditable && raw != null && raw.length > 1) {
                val text = if (raw.length > MAX_TEXT) raw.subSequence(0, MAX_TEXT) else raw
                val hits = m.match(text)
                if (hits.isNotEmpty()) {
                    val level = MaskMode.entries[hits.maxOf { it.level.ordinal }]
                    val terms = hits.flatMap { it.terms }.distinct().take(4)
                    val profile = hits.first().profileName
                    val key = "$pkg|${text.toString().hashCode()}"
                    recordOnce(key, pkg, profile, terms)
                    when (level) {
                        MaskMode.WARNING -> warnProfile = profile
                        else -> {
                            if (level == MaskMode.STRICT) strict = true
                            n.getBoundsInScreen(r)
                            val rect = if (level == MaskMode.TEXT_SHIELD) Rect(r).also { it.inset(-6, -4) }
                            else postBounds(n, level, root)
                            if (rect.intersect(screen) && rect.width() > 40 && rect.height() > 20) {
                                val gk = rect.flattenToString()
                                val prev = byRect[gk]
                                byRect[gk] = if (prev == null) OverlayRequest(key, level, rect, terms, profile)
                                else prev.copy(terms = (prev.terms + terms).distinct().take(4))
                            }
                        }
                    }
                }
            }
            for (i in n.childCount - 1 downTo 0) n.getChild(i)?.let { stack.push(it) }
        }
        strictSeen = strict
        textActive = byRect.values.toList()
        overlays.sync(textActive + ocrActive)
        warnProfile?.let { if (warnShouldShow(pkg)) overlays.showWarning(it) }
    }


    private fun textNodeCount(node: AccessibilityNodeInfo, cap: Int = 4): Int {
        var count = 0
        val st = java.util.ArrayDeque<AccessibilityNodeInfo>()
        st.push(node)
        var seen = 0
        while (st.isNotEmpty() && seen < 40 && count < cap) {
            val x = st.pop(); seen++
            val t = x.text
            if (t != null && t.length > 3) count++
            for (i in 0 until x.childCount) x.getChild(i)?.let { st.push(it) }
        }
        return count
    }

    /**
     * Finds the whole post: the feed item holding the match plus the media / action bar items
     * that follow it (feeds are flat lists, so caption and media are siblings, not nested).
     * Full-screen pages (reels, story viewers) resolve to the whole app window.
     */
    private fun postBounds(node: AccessibilityNodeInfo, level: MaskMode, root: AccessibilityNodeInfo): Rect {
        val screenH = resources.displayMetrics.heightPixels
        val window = Rect().also { root.getBoundsInScreen(it) }
        var item = node
        var parent = node.parent
        var steps = 0
        while (parent != null && !parent.isScrollable && steps < 15) { item = parent; parent = parent.parent; steps++ }
        if (parent == null || !parent.isScrollable) {
            return if (level == MaskMode.STRICT) window else containerBounds(node, level)
        }
        val rect = Rect().also { item.getBoundsInScreen(it) }
        if (rect.height() > screenH * 0.85f) return window
        var idx = -1
        for (i in 0 until parent.childCount) if (parent.getChild(i) == item) { idx = i; break }
        if (idx < 0) return rect
        val tmp = Rect()
        var sawMedia = false
        var taken = 0
        for (i in idx + 1 until parent.childCount) {
            if (taken >= 3) break
            val sib = parent.getChild(i) ?: break
            if (!sib.isVisibleToUser) break
            sib.getBoundsInScreen(tmp)
            if (tmp.height() <= 0 || rect.height() + tmp.height() > screenH * 1.25f) break
            val mediaLike = tmp.height() >= screenH * 0.18f && textNodeCount(sib) <= 2
            if (sawMedia) {
                if (tmp.height() < screenH * 0.16f) rect.union(tmp)
                break
            }
            if (mediaLike) { rect.union(tmp); sawMedia = true; taken++ }
            else if (tmp.height() < screenH * 0.25f && taken < 2) { rect.union(tmp); taken++ }
            else break
        }
        return rect
    }

    /** Climbs to the enclosing post/message-sized container (never the whole list or screen). */
    private fun containerBounds(node: AccessibilityNodeInfo, level: MaskMode): Rect {
        val screenH = resources.displayMetrics.heightPixels
        val limit = if (level == MaskMode.STRICT) 0.92f else 0.6f
        val best = Rect().also { node.getBoundsInScreen(it) }
        var cur = node.parent
        var steps = 0
        val tmp = Rect()
        while (cur != null && steps < 8) {
            cur.getBoundsInScreen(tmp)
            if (tmp.height() > screenH * limit) break
            best.set(tmp)
            cur = cur.parent
            steps++
        }
        return best
    }

    private var lastWarn = 0L
    private fun warnShouldShow(pkg: String): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastWarn < 8000) return false
        lastWarn = now
        return true
    }

    private fun onShieldAdded() {
        if (!autoScroll || !running) return
        val now = System.currentTimeMillis()
        if (now - lastAuto > 10_000) autoCount = 0
        if (autoCount >= 5 || now - lastAuto < 1200) return
        autoCount++; lastAuto = now
        handler.postDelayed({ if (running && overlays.hasOverlays) scrollPast() }, 450)
    }

    /** Scrolls the biggest scrollable area forward; falls back to a swipe gesture (reels, pagers). */
    fun scrollPast() {
        val root = rootInActiveWindow
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0L
        if (root != null) {
            val st = java.util.ArrayDeque<AccessibilityNodeInfo>()
            st.push(root)
            val r = Rect()
            var visited = 0
            while (st.isNotEmpty() && visited < MAX_NODES) {
                val n = st.pop(); visited++
                if (!n.isVisibleToUser) continue
                if (n.isScrollable) {
                    n.getBoundsInScreen(r)
                    val a = r.width().toLong() * r.height()
                    if (a > bestArea) { bestArea = a; best = n }
                }
                for (i in 0 until n.childCount) n.getChild(i)?.let { st.push(it) }
            }
        }
        if (best?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true) return
        val dm = resources.displayMetrics
        val path = android.graphics.Path().apply {
            moveTo(dm.widthPixels / 2f, dm.heightPixels * 0.72f)
            lineTo(dm.widthPixels / 2f, dm.heightPixels * 0.28f)
        }
        val g = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 260)).build()
        runCatching { dispatchGesture(g, null, null) }
    }

    private fun clearOverlays(resetRevealed: Boolean) {
        ocrActive = emptyList(); textActive = emptyList()
        overlays.clearAll(resetRevealed)
    }

    private fun scheduleOcr(delay: Long) {
        if (ocrPending || ocr?.supported != true) return
        ocrPending = true
        handler.postDelayed(ocrRunnable, delay)
    }

    private fun runOcr() {
        ocrPending = false
        val scanner = ocr ?: return
        val m = matcher
        if (!scanImages || !running || m == null) return
        val since = System.currentTimeMillis() - lastOcr
        if (since < 2000) { ocrPending = true; handler.postDelayed(ocrRunnable, 2000 - since); return }
        if (overlays.warningShown || scanner.busy) { scheduleOcr(1500); return }
        val pkg = rootInActiveWindow?.packageName?.toString()
        if (pkg == null || pkg !in packages) return
        lastOcr = System.currentTimeMillis()
        scanner.scan { blocks -> if (blocks != null) onOcrResult(pkg, blocks, m) }
    }

    private fun onOcrResult(pkg: String, blocks: List<OcrBlock>, m: KeywordMatcher) {
        if (!running || !scanImages) return
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return
        val covered = overlays.rects()
        val reqs = LinkedHashMap<String, OverlayRequest>()
        var warnProfile: String? = null
        for (b in blocks) {
            if (covered.any { it.contains(b.rect.centerX(), b.rect.centerY()) }) continue
            val hits = m.match(b.text)
            if (hits.isEmpty()) continue
            val level = MaskMode.entries[hits.maxOf { it.level.ordinal }]
            val terms = hits.flatMap { it.terms }.distinct().take(4)
            val profile = hits.first().profileName
            val key = "$pkg|ocr|${KeywordMatcher.normalize(b.text).hashCode()}"
            recordOnce(key, pkg, profile, terms, "image")
            if (level == MaskMode.WARNING) { warnProfile = profile; continue }
            val rect = if (level == MaskMode.TEXT_SHIELD) Rect(b.rect).also { it.inset(-8, -6) }
            else nodeAt(root, b.rect.centerX(), b.rect.centerY())?.let { postBounds(it, level, root) }
                ?: Rect(b.rect).also { it.inset(-12, -12) }
            val screen = Rect(0, 0, resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
            if (rect.intersect(screen) && rect.width() > 40 && rect.height() > 20) {
                val gk = rect.flattenToString()
                if (reqs.values.none { it.rect.flattenToString() == gk })
                    reqs[key] = OverlayRequest(key, level, rect, terms, profile)
            }
        }
        // Shields hide the pixels beneath them, so keep earlier ones until the screen scrolls.
        val merged = LinkedHashMap<String, OverlayRequest>()
        ocrActive.forEach { merged[it.key] = it }
        merged.putAll(reqs)
        ocrActive = merged.values.toList()
        overlays.sync(textActive + ocrActive)
        warnProfile?.let { if (warnShouldShow(pkg)) overlays.showWarning(it) }
    }

    /** Deepest visible accessibility node containing the point. */
    private fun nodeAt(root: AccessibilityNodeInfo, x: Int, y: Int): AccessibilityNodeInfo? {
        var best: AccessibilityNodeInfo? = null
        val st = java.util.ArrayDeque<AccessibilityNodeInfo>()
        st.push(root)
        val r = Rect()
        var visited = 0
        while (st.isNotEmpty() && visited < MAX_NODES) {
            val n = st.pop(); visited++
            if (!n.isVisibleToUser) continue
            n.getBoundsInScreen(r)
            if (!r.contains(x, y)) continue
            best = n
            for (i in 0 until n.childCount) n.getChild(i)?.let { st.push(it) }
        }
        return best
    }

    private fun recordOnce(key: String, pkg: String, profile: String, terms: List<String>, source: String = "screen") {
        val now = System.currentTimeMillis()
        if (recorded.size > 500) recorded.clear()
        val last = recorded[key]
        if (last != null && now - last < 60_000) return
        recorded[key] = now
        val label = labels.getOrPut(pkg) {
            runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        }
        terms.take(2).forEach { repo.recordDetection(Detection(now, label, profile, it, source)) }
    }
}
