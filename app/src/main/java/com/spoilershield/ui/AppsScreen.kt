package com.spoilershield.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.data.Presets

/** Reusable searchable app selector (used by the Protected Apps screen and the profile wizard). */
@Composable
fun AppPicker(vm: MainViewModel, selected: Set<String>, accent: Color, onChange: (Set<String>) -> Unit, modifier: Modifier = Modifier) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) { if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), true) } }
    val (known, others) = remember(filtered) { filtered.partition { it.pkg in Presets.KNOWN_SOCIAL } }

    Column(modifier) {
        ShieldTextField(query, { query = it }, "Search apps", Modifier.fillMaxWidth().padding(horizontal = 20.dp), leading = Icons.Default.Search)
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Label("${selected.size} selected", Modifier.weight(1f), accent)
            GhostButton("Select all", { onChange(selected + filtered.map { it.pkg }) }, accent = accent)
            GhostButton("Clear", { onChange(selected - filtered.map { it.pkg }.toSet()) }, accent = Sh.Text2)
        }
        if (apps.isEmpty()) {
            EmptyState("Looking for your apps…", "Installed apps appear here as soon as they're detected.")
        } else LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f, fill = true)) {
            if (known.isNotEmpty()) {
                item { Label("Detected social & media apps", color = Sh.Text3, modifier = Modifier.padding(vertical = 4.dp)) }
                items(known, key = { "k" + it.pkg }) { a -> ProtectedAppCard(a, a.pkg in selected, accent) { on -> onChange(if (on) selected + a.pkg else selected - a.pkg) } }
                item { Label("All other apps", color = Sh.Text3, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) }
            }
            items(others, key = { "o" + it.pkg }) { a -> ProtectedAppCard(a, a.pkg in selected, accent) { on -> onChange(if (on) selected + a.pkg else selected - a.pkg) } }
        }
    }
}

@Composable
fun AppsScreen(vm: MainViewModel, id: String, back: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val p = st.profiles.firstOrNull { it.id == id }
    if (p == null) { LaunchedEffect(Unit) { back() }; return }
    Column(Modifier.fillMaxSize()) {
        BackBar("Protected apps", back) { StatusPill(true, "${p.packages.size} apps") }
        AppPicker(vm, p.packages, Color(p.accent), { vm.setPackages(p.id, it) }, Modifier.weight(1f))
    }
}
