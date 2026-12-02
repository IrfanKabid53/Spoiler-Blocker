package com.spoilershield.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.data.Keywords

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeywordScreen(vm: MainViewModel, id: String, back: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val p = st.profiles.firstOrNull { it.id == id }
    if (p == null) { LaunchedEffect(Unit) { back() }; return }
    val ctx = LocalContext.current
    val accent = Color(p.accent)
    var input by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<String?>(null) }
    var showHow by remember { mutableStateOf(false) }

    fun addRaw(raw: String) {
        val r = Keywords.add(p.keywords, Keywords.parse(raw))
        vm.setKeywords(p.id, r.list)
        msg = "Added ${r.added}" + if (r.duplicates > 0) " · ${r.duplicates} duplicate${if (r.duplicates == 1) "" else "s"} skipped" else ""
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val text = ctx.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText().take(200_000) }
            addRaw(text)
        }.onFailure { msg = "Couldn't read that file" }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            ctx.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { it.write(p.keywords.joinToString("\n")) }
            msg = "Exported ${p.keywords.size} keywords"
        }.onFailure { msg = "Export failed" }
    }

    val shown = remember(p.keywords, query) { if (query.isBlank()) p.keywords else p.keywords.filter { it.contains(query.trim(), ignoreCase = true) } }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar("Keywords", back) { StatusPill(true, "${p.keywords.size} terms") }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Label(p.name, color = accent)
            ShieldTextField(input, { input = it }, "Add keywords — comma or new-line separated", Modifier.fillMaxWidth(), singleLine = false)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GradientButton("Add", { if (input.isNotBlank()) { addRaw(input); input = "" } }, Modifier.weight(1f), colors = listOf(accent, Sh.VioletDeep))
                GhostButton("Import", { importer.launch(arrayOf("text/*")) }, accent = accent)
                GhostButton("Export", { exporter.launch("${p.name.lowercase().replace(Regex("[^a-z0-9]+"), "-")}-keywords.txt") }, accent = accent)
            }
            msg?.let { Text(it, style = Sh.Small.copy(color = Sh.Green)) }
            ShieldTextField(query, { query = it }, "Search keywords", Modifier.fillMaxWidth(), leading = Icons.Default.Search)

            if (shown.isEmpty()) {
                Text(if (p.keywords.isEmpty()) "No keywords yet. Add the names, characters and phrases that would spoil it for you." else "No keyword matches \"$query\".", style = Sh.Body)
            } else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shown.forEach { k ->
                    KeywordChip(k, accent, onClick = { editing = k }, onRemove = { vm.setKeywords(p.id, p.keywords - k) })
                }
            }
            if (p.keywords.isNotEmpty()) GhostButton("Remove all keywords", { vm.setKeywords(p.id, emptyList()) }, Modifier.fillMaxWidth(), Sh.Red)

            Column(Modifier.fillMaxWidth().glass().padding(16.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("How keyword filtering works", style = Sh.Heading, modifier = Modifier.weight(1f))
                    TextButton({ showHow = !showHow }) { Text(if (showHow) "Hide" else "Show", color = accent) }
                }
                if (showHow) Text(
                    "• Matching is case-insensitive and ignores punctuation, so \"Avengers: Doomsday\" also matches \"avengers doomsday\".\n" +
                        "• Phrases match as a whole phrase. By default whole words only (\"RDJ\" won't match \"RDJX\"); switch to partial matching in Settings to catch \"doom\" inside \"Doomsday\".\n" +
                        "• If several keywords appear in the same content they are all reported.\n" +
                        "• Short or very common words (like \"Avengers\" or \"Ending\") will shield more content. Remove any that are too broad.\n" +
                        "• Everything is compared on your device; nothing is uploaded.",
                    style = Sh.Body
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editing?.let { old ->
        var text by remember(old) { mutableStateOf(old) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit keyword") },
            text = { ShieldTextField(text, { text = it }, "Keyword", Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton({
                    val t = text.trim()
                    if (t.isNotEmpty() && t != old) {
                        val others = p.keywords - old
                        val r = Keywords.add(others, listOf(t))
                        if (r.duplicates > 0) msg = "That keyword already exists"
                        else vm.setKeywords(p.id, p.keywords.map { if (it == old) t else it })
                    }
                    editing = null
                }) { Text("Save", color = accent) }
            },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel") } },
            containerColor = Sh.Elev, titleContentColor = Sh.Text
        )
    }
}
