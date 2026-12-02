package com.spoilershield.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.data.NotifMode
import com.spoilershield.engine.ProtectionPolicy
import com.spoilershield.service.ShieldAccessibilityService

@Composable
fun ProtectionScreen(vm: MainViewModel, open: (Route) -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val perms by vm.perms.collectAsStateWithLifecycle()
    val connected by ShieldAccessibilityService.connected.collectAsStateWithLifecycle()
    val now = System.currentTimeMillis()
    val running = ProtectionPolicy.isRunning(st.settings, now)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenTitle("Engine", "Protection") { StatusPill(running && connected, if (running && connected) "Scanning" else "Idle") }
        Spacer(Modifier.height(16.dp))

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().glass(accent = if (running && connected) Sh.Green else null).padding(16.dp)) {
                Label("Shield engine", color = if (connected) Sh.Green else Sh.Amber)
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        !perms.accessibility -> "Accessibility isn't enabled, so on-screen text can't be read."
                        !connected -> "Accessibility is enabled but the service hasn't started yet. Toggle it off and on in Android settings if this persists."
                        !st.settings.protectionOn -> "Engine ready. Turn protection on from Home."
                        !running -> "Engine ready but paused or outside the schedule."
                        else -> "Watching the apps in your live profiles. Event-driven, nothing runs while you're in other apps."
                    }, style = Sh.Body
                )
                Spacer(Modifier.height(12.dp))
                GradientButton(if (st.settings.protectionOn) "Turn protection off" else "Turn protection on", { vm.toggleProtection() }, Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(18.dp))
        Label("Permissions", Modifier.padding(horizontal = 24.dp), Sh.Text3)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PermissionsList(perms)
        }

        Spacer(Modifier.height(18.dp))
        SettingsCard("Notifications") {
            Text("What should happen to notifications that contain spoiler keywords?", style = Sh.Body)
            ChoiceRow(NotifMode.entries, st.settings.notifMode, { it.label }, { m -> vm.setSettings { it.copy(notifMode = m) } })
            Text(st.settings.notifMode.blurb, style = Sh.Small)
        }

        Label("Live profiles", Modifier.padding(horizontal = 24.dp), Sh.Text3)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val live = ProtectionPolicy.liveProfiles(st, now)
            if (live.isEmpty()) Text("No live profiles. Create or enable one in Profiles.", style = Sh.Body)
            live.forEach { p ->
                Column(Modifier.fillMaxWidth().glass(accent = Color(p.accent)).padding(16.dp)) {
                    Text(p.name.uppercase(), style = Sh.Heading)
                    Text("${p.packages.size} apps · ${p.keywords.size} keywords · ${p.level.label}", style = Sh.Small)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("Apps", { open(Route.Apps(p.id)) }, accent = Color(p.accent))
                        GhostButton("Keywords", { open(Route.Keywords(p.id)) }, accent = Color(p.accent))
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionsList(perms: com.spoilershield.service.PermissionStatus) {
    val ctx = LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    PermissionCard(
        Icons.Default.Lock, "Accessibility Service",
        "Lets Spoiler Shield read on-screen text in the apps you choose so it can spot your keywords and cover them. Android shows a strong warning for this permission: text is checked in memory on your device and never stored or sent. On Android 13+, if the switch is greyed out, open App info → ⋮ → \"Allow restricted settings\" first.",
        perms.accessibility, "Open Accessibility settings"
    ) { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    PermissionCard(
        Icons.Default.Notifications, "Notification access",
        "Lets Spoiler Shield read the title and text of notifications from protected apps to warn, hide or block spoilers. Notification text is never stored.",
        perms.notificationAccess, "Open Notification access"
    ) { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    if (android.os.Build.VERSION.SDK_INT >= 33) PermissionCard(
        Icons.Default.Notifications, "Post notifications",
        "Needed to show spoiler warnings and the neutral replacement notification when previews are hidden.",
        perms.postNotifications, "Allow"
    ) { launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
    PermissionCard(
        Icons.Default.Info, "Display over other apps",
        "Not required. Shields are drawn as accessibility overlays, which need no extra permission.",
        true, "", statusOverride = "Not required"
    ) {}
}
