package com.spoilershield.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.spoilershield.ShieldApplication
import com.spoilershield.data.*
import com.spoilershield.service.PermissionStatus
import com.spoilershield.service.Permissions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as ShieldApplication).repo
    val state: StateFlow<AppState> = repo.state

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps

    private val _perms = MutableStateFlow(PermissionStatus())
    val perms: StateFlow<PermissionStatus> = _perms

    init {
        refreshPermissions()
        viewModelScope.launch {
            _apps.value = AppCatalog.load(getApplication())
            seedIfNeeded()
        }
    }

    fun refreshPermissions() { _perms.value = Permissions.status(getApplication()) }

    private fun seedIfNeeded() {
        if (state.value.settings.seeded) return
        val installedKnown = _apps.value.map { it.pkg }.filter { it in Presets.KNOWN_SOCIAL }.toSet()
        val preset = Profile(
            id = UUID.randomUUID().toString(), name = Presets.DOOMSDAY_NAME, category = Category.MOVIE,
            keywords = Presets.DOOMSDAY_KEYWORDS, packages = installedKnown, level = MaskMode.CONTENT_SHIELD,
            accent = Category.MOVIE.accent, enabled = true, expiresAt = null, createdAt = System.currentTimeMillis()
        )
        repo.update { it.copy(profiles = it.profiles + preset, settings = it.settings.copy(seeded = true)) }
    }

    fun toggleProtection() = repo.updateSettings { it.copy(protectionOn = !it.protectionOn, pausedUntil = 0L) }
    fun setSettings(f: (Settings) -> Settings) = repo.updateSettings(f)
    fun markOnboarded() = repo.updateSettings { it.copy(onboarded = true) }

    fun saveProfile(p: Profile) = repo.update { st ->
        if (st.profiles.any { it.id == p.id }) st.copy(profiles = st.profiles.map { if (it.id == p.id) p else it })
        else st.copy(profiles = st.profiles + p)
    }

    fun deleteProfile(id: String) = repo.update { it.copy(profiles = it.profiles.filterNot { p -> p.id == id }) }
    private fun edit(id: String, f: (Profile) -> Profile) = repo.update { st -> st.copy(profiles = st.profiles.map { if (it.id == id) f(it) else it }) }
    fun setEnabled(id: String, on: Boolean) = edit(id) { it.copy(enabled = on) }
    fun setKeywords(id: String, k: List<String>) = edit(id) { it.copy(keywords = k) }
    fun setPackages(id: String, p: Set<String>) = edit(id) { it.copy(packages = p) }
    fun setLevel(id: String, l: MaskMode) = edit(id) { it.copy(level = l) }

    fun newId(): String = UUID.randomUUID().toString()
    fun clearHistory() = repo.clearHistory()
    fun deleteAll() = repo.deleteAll()
}
