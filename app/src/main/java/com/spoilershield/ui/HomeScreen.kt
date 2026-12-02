package com.spoilershield.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.engine.ProtectionPolicy
import java.util.Calendar

@Composable
fun HomeScreen(vm: MainViewModel, openTab: (Int) -> Unit, open: (Route) -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val perms by vm.perms.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val now = System.currentTimeMillis()
    val live = ProtectionPolicy.liveProfiles(st, now)
    val primary = live.firstOrNull() ?: st.profiles.firstOrNull()
    val on = st.settings.protectionOn
    val running = ProtectionPolicy.isRunning(st.settings, now)
    val appCount = ProtectionPolicy.packages(live).size
    val kwCount = live.sumOf { it.keywords.size }
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when { hour < 5 -> "Late night"; hour < 12 -> "Good morning"; hour < 18 -> "Good afternoon"; else -> "Good evening" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 16.dp)) {
        // Header
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label("Spoiler Shield", color = Sh.Violet2)
                Spacer(Modifier.height(4.dp))
                Text(greeting, style = Sh.Display.copy(fontSize = 26.sp))
                Text(if (running) "Your feeds are being watched for spoilers." else "Protection is resting.", style = Sh.Body)
            }
            StatusPill(running, if (running) "Active" else if (on) "Waiting" else "Off")
            Spacer(Modifier.width(10.dp))
            IconTile(Icons.Default.Settings, { openTab(4) }, desc = "Settings")
        }

        // Hero card
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).glass(accent = if (running) Sh.Green else null).padding(vertical = 22.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedShield(active = on)
            Spacer(Modifier.height(6.dp))
            Label(if (on) "Protection active" else "Protection off", color = if (on) Sh.Green else Sh.Text3)
            Spacer(Modifier.height(6.dp))
            Text((primary?.name ?: "No profile yet").uppercase(), style = Sh.Title.copy(fontSize = 22.sp, textAlign = TextAlign.Center))
            Text("$appCount apps protected · $kwCount keywords", style = Sh.Body)
            if (on && !running) {
                Spacer(Modifier.height(6.dp))
                Text(if (System.currentTimeMillis() < st.settings.pausedUntil) "Paused until ${java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(st.settings.pausedUntil))}" else "Outside your protection schedule", style = Sh.Small.copy(color = Sh.Amber))
            }
            Spacer(Modifier.height(18.dp))
            PowerButton(on) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.toggleProtection() }
            Spacer(Modifier.height(8.dp))
            Label(if (on) "Tap to deactivate" else "Tap to activate")
            if (on && !perms.accessibility) {
                Spacer(Modifier.height(14.dp))
                Column(Modifier.fillMaxWidth().glass(accent = Sh.Amber).padding(12.dp)) {
                    Text("Accessibility access is off, so the shield can't read your apps yet.", style = Sh.Small.copy(color = Sh.Text))
                    Spacer(Modifier.height(8.dp))
                    GhostButton("Finish setup", { open(Route.Onboarding) }, accent = Sh.Amber)
                }
            }
        }

        // Active profile
        Spacer(Modifier.height(18.dp))
        Label("Active profile", Modifier.padding(horizontal = 24.dp), Sh.Text3)
        Spacer(Modifier.height(8.dp))
        if (primary != null) {
            Box(Modifier.padding(horizontal = 20.dp)) {
                ProfileCard(primary, now, onClick = { open(Route.Detail(primary.id)) }, onToggle = { vm.setEnabled(primary.id, it) })
            }
        } else {
            Box(Modifier.padding(horizontal = 20.dp)) { GradientButton("Create your first profile", { open(Route.Wizard(null)) }, Modifier.fillMaxWidth()) }
        }

        // Stats
        Spacer(Modifier.height(18.dp))
        Label("Protection statistics", Modifier.padding(horizontal = 24.dp), Sh.Text3)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Apps protected", "$appCount", Sh.Violet2, Modifier.weight(1f)) { Icon(Icons.Default.Lock, null, tint = Sh.Violet2, modifier = Modifier.size(18.dp)) }
                StatCard("Active keywords", "$kwCount", Sh.Cyan, Modifier.weight(1f)) { Icon(Icons.Default.Search, null, tint = Sh.Cyan, modifier = Modifier.size(18.dp)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Spoilers detected", "${st.settings.detectedTotal}", Sh.Amber, Modifier.weight(1f)) { Icon(Icons.Default.Warning, null, tint = Sh.Amber, modifier = Modifier.size(18.dp)) }
                StatCard("Active profiles", "${live.size}", Sh.Green, Modifier.weight(1f)) { Icon(Icons.Default.Star, null, tint = Sh.Green, modifier = Modifier.size(18.dp)) }
            }
        }

        // Quick actions
        Spacer(Modifier.height(18.dp))
        Label("Quick actions", Modifier.padding(horizontal = 24.dp), Sh.Text3)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard("Profiles", "Manage topics", Sh.Violet2, Icons.Default.Star, { openTab(1) }, Modifier.weight(1f))
                QuickActionCard("Keywords", "Edit trigger terms", Sh.Cyan, Icons.Default.Edit, { primary?.let { open(Route.Keywords(it.id)) } ?: open(Route.Wizard(null)) }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard("Protected Apps", "Choose what to watch", Sh.Green, Icons.Default.Lock, { primary?.let { open(Route.Apps(it.id)) } ?: open(Route.Wizard(null)) }, Modifier.weight(1f))
                QuickActionCard("History", "Detections timeline", Sh.Amber, Icons.Default.DateRange, { openTab(3) }, Modifier.weight(1f))
            }
        }
    }
}
