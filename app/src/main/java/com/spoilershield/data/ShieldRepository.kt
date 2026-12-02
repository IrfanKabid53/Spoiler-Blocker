package com.spoilershield.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private val Context.shieldStore by preferencesDataStore("spoiler_shield")

/** Single source of truth. State is held in memory (fast reads from services) and persisted to DataStore. */
class ShieldRepository(private val ctx: Context, private val scope: CoroutineScope) {
    private val key = stringPreferencesKey("state_v1")
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state

    init {
        val raw = runBlocking { ctx.shieldStore.data.first()[key] }
        _state.value = raw?.let { runCatching { AppState.fromJson(it) }.getOrNull() } ?: AppState()
    }

    fun update(block: (AppState) -> AppState) {
        _state.updateAndGet(block)
        scope.launch { ctx.shieldStore.edit { it[key] = _state.value.toJson() } }
    }

    fun updateSettings(block: (Settings) -> Settings) = update { it.copy(settings = block(it.settings)) }

    fun recordDetection(d: Detection) = update { st ->
        val s = st.settings.copy(detectedTotal = st.settings.detectedTotal + 1)
        val h = if (s.historyOn) (listOf(d) + st.history).take(200) else st.history
        st.copy(settings = s, history = h)
    }

    fun clearHistory() = update { it.copy(history = emptyList()) }

    fun deleteAll() = update { AppState(settings = Settings(onboarded = true, seeded = true)) }
}
