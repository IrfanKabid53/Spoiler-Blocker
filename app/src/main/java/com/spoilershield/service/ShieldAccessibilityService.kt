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
    private val scanRunnable = Runnable { scan() }
    private val foregroundRunnable = Runnable { verifyForeground() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = (application as ShieldApplication).repo
        overlays = OverlayManager(this)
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
        if (::overlays.isInitialized) overlays.clearAll(true)
        _connected.value = false
    }

    private fun rebuild(st: AppState) {
        val now = System.currentTimeMillis()
        nextRecheck = now + RECHECK_MS
        val wasRunning = running
        running = ProtectionPolicy.isRunning(st.settings, now)
        val live = if (running) ProtectionPolicy.liveProfiles(st, now) else emptyList()
        packages = ProtectionPolicy.packages(live)
        matcher = if (live.isEmpty()) null else KeywordMatcher(live, st.settings.wholeWord).takeUnless { it.isEmpty }
        if (matcher == null || packages.isEmpty()) overlays.clearAll(!running && wasRunning)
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
            if (!scanPending) scheduleScan(delay)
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
        if (p == null || p !in packages) overlays.clearAll(false)
    }

    private fun scan() {
        scanPending = false
        val m = matcher
        if (!running || m == null) { overlays.clearAll(false); return }
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString()
        if (pkg == null || pkg !in packages) { overlays.clearAll(false); return }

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
                            else if (level == MaskMode.STRICT) Rect().also { root.getBoundsInScreen(it) }
                            else containerBounds(n, level)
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
        overlays.sync(byRect.values.toList())
        warnProfile?.let { if (warnShouldShow(pkg)) overlays.showWarning(it) }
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

    private fun recordOnce(key: String, pkg: String, profile: String, terms: List<String>) {
        val now = System.currentTimeMillis()
        if (recorded.size > 500) recorded.clear()
        val last = recorded[key]
        if (last != null && now - last < 60_000) return
        recorded[key] = now
        val label = labels.getOrPut(pkg) {
            runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
        }
        terms.take(2).forEach { repo.recordDetection(Detection(now, label, profile, it, "screen")) }
    }
}
