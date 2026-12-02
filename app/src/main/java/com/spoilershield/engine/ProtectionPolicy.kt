package com.spoilershield.engine

import com.spoilershield.data.AppState
import com.spoilershield.data.Profile
import com.spoilershield.data.Settings
import java.util.Calendar

/** Decides whether protection is currently running (master switch, pause, schedule) and which profiles are live. */
object ProtectionPolicy {
    fun isRunning(s: Settings, now: Long = System.currentTimeMillis()): Boolean {
        if (!s.protectionOn) return false
        if (now < s.pausedUntil) return false
        if (s.scheduleOn) {
            val c = Calendar.getInstance().apply { timeInMillis = now }
            val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
            if (!inWindow(m, s.scheduleStartMin, s.scheduleEndMin)) return false
        }
        return true
    }

    fun inWindow(m: Int, start: Int, end: Int): Boolean =
        if (start == end) true else if (start < end) m in start until end else (m >= start || m < end)

    fun liveProfiles(st: AppState, now: Long = System.currentTimeMillis()): List<Profile> =
        st.profiles.filter { it.isLive(now) }

    fun packages(profiles: List<Profile>): Set<String> = profiles.flatMapTo(HashSet()) { it.packages }
}
