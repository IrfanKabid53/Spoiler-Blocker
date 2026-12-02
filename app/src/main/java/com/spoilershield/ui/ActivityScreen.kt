package com.spoilershield.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ActivityScreen(vm: MainViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val now = System.currentTimeMillis()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Spacer(Modifier.height(12.dp))
        ScreenTitle("Timeline", "Activity") { if (st.history.isNotEmpty()) IconTile(Icons.Default.Delete, { vm.clearHistory() }, Sh.Red, "Clear history") }
        Spacer(Modifier.height(6.dp))
        Label("${st.settings.detectedTotal} spoilers detected in total · only app, keyword and time are kept", Modifier.padding(horizontal = 24.dp), Sh.Text3)
        Spacer(Modifier.height(12.dp))
        when {
            !st.settings.historyOn -> EmptyState("History is off", "Detections still shield you, but nothing is recorded. Turn history on in Settings → Privacy.")
            st.history.isEmpty() -> EmptyState("All quiet", "When a spoiler is caught it appears here with the app, matched keyword and time. Post and message text is never saved.")
            else -> LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp), modifier = Modifier.weight(1f)) {
                itemsIndexed(st.history) { i, d -> ActivityTimelineItem(d, now, i == st.history.lastIndex) }
            }
        }
    }
}
