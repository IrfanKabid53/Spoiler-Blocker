package com.spoilershield.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.data.MaskMode

@Composable
fun ProfilesScreen(vm: MainViewModel, open: (Route) -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val now = System.currentTimeMillis()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Spacer(Modifier.height(12.dp))
        ScreenTitle("Spoiler topics", "Profiles") { IconTile(Icons.Default.Add, { open(Route.Wizard(null)) }, Sh.Violet2, "New profile") }
        Spacer(Modifier.height(14.dp))
        if (st.profiles.isEmpty()) {
            EmptyState("Nothing guarded yet", "Create a profile for a movie, show, game or match you want to experience spoiler-free.")
            Box(Modifier.padding(horizontal = 40.dp)) { GradientButton("Add profile", { open(Route.Wizard(null)) }, Modifier.fillMaxWidth()) }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                items(st.profiles, key = { it.id }) { p ->
                    ProfileCard(p, now, { open(Route.Detail(p.id)) }, { vm.setEnabled(p.id, it) })
                }
                item { GradientButton("＋  New profile", { open(Route.Wizard(null)) }, Modifier.fillMaxWidth().padding(top = 6.dp)) }
            }
        }
    }
}

@Composable
fun ProfileDetailScreen(vm: MainViewModel, id: String, back: () -> Unit, open: (Route) -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val p = st.profiles.firstOrNull { it.id == id }
    var confirm by remember { mutableStateOf(false) }
    if (p == null) { LaunchedEffect(Unit) { back() }; return }
    val accent = Color(p.accent)
    val now = System.currentTimeMillis()
    Column(Modifier.fillMaxSize()) {
        BackBar("Profile", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.fillMaxWidth().glass(accent = accent).padding(20.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                ProfileGlyph(p.category, accent, 84.dp)
                Spacer(Modifier.height(12.dp))
                Label("${p.category.label} · ${if (p.isLive(now)) "active" else if (p.isExpired(now)) "expired" else "paused"}", color = accent)
                Text(p.name.uppercase(), style = Sh.Title.copy(fontSize = 24.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
                Text("${p.keywords.size} keywords · ${p.packages.size} apps · ${expiryText(p, now)}", style = Sh.Body)
                Spacer(Modifier.height(10.dp))
                ShieldSwitch(p.enabled, { vm.setEnabled(p.id, it) }, accent)
            }
            Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Label("Masking level")
                ChoiceRow(MaskMode.entries, p.level, { it.label }, { vm.setLevel(p.id, it) }, accent)
                Text(p.level.blurb, style = Sh.Small)
            }
            GradientButton("Edit keywords (${p.keywords.size})", { open(Route.Keywords(p.id)) }, Modifier.fillMaxWidth(), colors = listOf(accent, Sh.VioletDeep))
            GhostButton("Choose protected apps (${p.packages.size})", { open(Route.Apps(p.id)) }, Modifier.fillMaxWidth(), accent)
            GhostButton("Edit name, category & expiry", { open(Route.Wizard(p.id)) }, Modifier.fillMaxWidth(), accent)
            GhostButton("Delete profile", { confirm = true }, Modifier.fillMaxWidth(), Sh.Red)
            Spacer(Modifier.height(20.dp))
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete ${p.name}?") },
        text = { Text("Its keywords and app selection will be removed from this device.") },
        confirmButton = { TextButton({ vm.deleteProfile(p.id); confirm = false }) { Text("Delete", color = Sh.Red) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
        containerColor = Sh.Elev, titleContentColor = Sh.Text, textContentColor = Sh.Text2
    )
}
