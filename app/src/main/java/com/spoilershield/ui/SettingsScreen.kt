package com.spoilershield.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.data.MaskMode

private fun fmt(min: Int) = "%02d:%02d".format(min / 60, min % 60)

@Composable
fun SettingsScreen(vm: MainViewModel, open: (Route) -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val perms by vm.perms.collectAsStateWithLifecycle()
    val s = st.settings
    val ctx = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var licenses by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenTitle("Control room", "Settings")
        Spacer(Modifier.height(18.dp))

        SettingsCard("Protection") {
            Label("Default masking mode for new profiles")
            ChoiceRow(MaskMode.entries, s.defaultLevel, { it.label }, { m -> vm.setSettings { it.copy(defaultLevel = m) } })
            Label("Matching behaviour")
            ChoiceRow(listOf(true, false), s.wholeWord, { if (it) "Whole words" else "Partial" }, { w -> vm.setSettings { it.copy(wholeWord = w) } })
            Text(if (s.wholeWord) "\"RDJ\" matches only the word RDJ." else "\"doom\" also matches Doomsday, but may over-match.", style = Sh.Small)
            ToggleRow("Scan images & videos (OCR)", "Reads text inside pictures and video frames on this device to catch spoilers that have no caption. Needs Android 11+. Uses more battery.", s.scanImages) { v -> vm.setSettings { it.copy(scanImages = v) } }
            ToggleRow("Auto-scroll past spoilers", "When a shield appears, the app scrolls down on its own to move past the spoiler. You can always use the Scroll down button on the shield instead.", s.autoScroll) { v -> vm.setSettings { it.copy(autoScroll = v) } }
            Label("Pause protection")
            val paused = System.currentTimeMillis() < s.pausedUntil
            ChoiceRow(listOf("15 min", "1 hour", "3 hours", "Resume"), if (paused) "" else "Resume", { it }, { c ->
                val ms = when (c) { "15 min" -> 15 * 60_000L; "1 hour" -> 3_600_000L; "3 hours" -> 3 * 3_600_000L; else -> 0L }
                vm.setSettings { it.copy(pausedUntil = if (ms == 0L) 0L else System.currentTimeMillis() + ms) }
            })
            if (paused) Text("Paused until ${java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(s.pausedUntil))}", style = Sh.Small.copy(color = Sh.Amber))
            ToggleRow("Schedule protection", "Only protect between the times below.", s.scheduleOn) { v -> vm.setSettings { it.copy(scheduleOn = v) } }
            if (s.scheduleOn) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("From ${fmt(s.scheduleStartMin)}", {
                    TimePickerDialog(ctx, { _, h, m -> vm.setSettings { it.copy(scheduleStartMin = h * 60 + m) } }, s.scheduleStartMin / 60, s.scheduleStartMin % 60, true).show()
                })
                GhostButton("To ${fmt(s.scheduleEndMin)}", {
                    TimePickerDialog(ctx, { _, h, m -> vm.setSettings { it.copy(scheduleEndMin = h * 60 + m) } }, s.scheduleEndMin / 60, s.scheduleEndMin % 60, true).show()
                })
            }
        }

        SettingsCard("Notifications", Sh.Cyan) {
            Label("Notification filtering")
            ChoiceRow(com.spoilershield.data.NotifMode.entries, s.notifMode, { it.label }, { m -> vm.setSettings { it.copy(notifMode = m) } }, Sh.Cyan)
            Text(s.notifMode.blurb, style = Sh.Small)
            Text("Preview protection: \"Hide previews\" replaces a matching notification with a neutral one that opens the original app. Android doesn't allow editing another app's notification, so this is the closest permitted behaviour.", style = Sh.Small)
        }

        SettingsCard("Privacy", Sh.Green) {
            Text("All scanning happens on this device. The app has no internet permission, no account and no analytics.", style = Sh.Body)
            ToggleRow("Protection history", "Keep a timeline of detections (app, keyword, time only).", s.historyOn) { v -> vm.setSettings { it.copy(historyOn = v) } }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Clear history", { vm.clearHistory() }, accent = Sh.Green)
                GhostButton("Delete all data", { confirmDelete = true }, accent = Sh.Red)
            }
            GhostButton("Privacy information", { open(Route.Privacy) }, Modifier.fillMaxWidth(), Sh.Green)
        }

        SettingsCard("Permissions", Sh.Amber) {
            Text("Accessibility: ${if (perms.accessibility) "enabled" else "not enabled"}\nNotification access: ${if (perms.notificationAccess) "enabled" else "not enabled"}", style = Sh.Body)
            GhostButton("Permission setup", { open(Route.Onboarding) }, Modifier.fillMaxWidth(), Sh.Amber)
        }

        SettingsCard("Appearance") {
            Text("Spoiler Shield uses its cinematic dark theme only.", style = Sh.Small)
            Label("Animation intensity")
            ChoiceRow(listOf(2, 1, 0), s.animation, { when (it) { 2 -> "Full"; 1 -> "Reduced"; else -> "Off" } }, { a -> vm.setSettings { it.copy(animation = a) } })
            Text("Choose Reduced or Off on slower devices to save battery.", style = Sh.Small)
        }

        SettingsCard("About", Sh.Text2) {
            Text("Spoiler Shield 1.0.0", style = Sh.Heading)
            GhostButton("Technical limitations", { open(Route.Limits) }, Modifier.fillMaxWidth())
            GhostButton("Open-source licenses", { licenses = true }, Modifier.fillMaxWidth())
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete all data?") },
        text = { Text("All profiles, keywords, settings and history will be erased from this device.") },
        confirmButton = { TextButton({ vm.deleteAll(); confirmDelete = false }) { Text("Delete everything", color = Sh.Red) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
        containerColor = Sh.Elev, titleContentColor = Sh.Text, textContentColor = Sh.Text2
    )
    if (licenses) AlertDialog(
        onDismissRequest = { licenses = false },
        title = { Text("Open-source licenses") },
        text = { Text("Spoiler Shield is built with these Apache License 2.0 libraries:\n\n• Kotlin and kotlinx.coroutines (JetBrains)\n• AndroidX: Core, Activity, Lifecycle, DataStore\n• Jetpack Compose and Material 3 (Google)\n\nApache 2.0: https://www.apache.org/licenses/LICENSE-2.0") },
        confirmButton = { TextButton({ licenses = false }) { Text("Close", color = Sh.Violet2) } },
        containerColor = Sh.Elev, titleContentColor = Sh.Text, textContentColor = Sh.Text2
    )
}
