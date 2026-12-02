package com.spoilershield.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

sealed interface Route {
    data object Tabs : Route
    data object Onboarding : Route
    data object Privacy : Route
    data object Limits : Route
    data class Keywords(val id: String) : Route
    data class Apps(val id: String) : Route
    data class Detail(val id: String) : Route
    data class Wizard(val editId: String?) : Route
}

@Composable
fun ShieldRoot(vm: MainViewModel = viewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val stack = remember { mutableStateListOf<Route>(if (vm.state.value.settings.onboarded) Route.Tabs else Route.Onboarding) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }
    BackHandler(enabled = stack.size > 1 || tab != 0) {
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else tab = 0
    }
    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex) else { stack[0] = Route.Tabs } }

    CompositionLocalProvider(LocalAnim provides st.settings.animation) {
        ShieldBackground {
            AnimatedContent(
                targetState = stack.last(),
                transitionSpec = {
                    val deeper = stack.size > 1 || targetState != Route.Tabs
                    if (st.settings.animation == 0) EnterTransition.None togetherWith ExitTransition.None
                    else if (deeper) (slideInHorizontally { it / 6 } + fadeIn()) togetherWith (fadeOut())
                    else fadeIn() togetherWith (slideOutHorizontally { it / 6 } + fadeOut())
                },
                label = "route"
            ) { route ->
                when (route) {
                    Route.Tabs -> TabsHost(vm, tab, { tab = it }, ::push)
                    Route.Onboarding -> OnboardingScreen(vm, onDone = { vm.markOnboarded(); if (stack.size > 1) pop() else stack[0] = Route.Tabs })
                    Route.Privacy -> PrivacyScreen(::pop)
                    Route.Limits -> LimitsScreen(::pop)
                    is Route.Keywords -> KeywordScreen(vm, route.id, ::pop)
                    is Route.Apps -> AppsScreen(vm, route.id, ::pop)
                    is Route.Detail -> ProfileDetailScreen(vm, route.id, ::pop, ::push)
                    is Route.Wizard -> WizardScreen(vm, route.editId, ::pop)
                }
            }
        }
    }
}

@Composable
private fun TabsHost(vm: MainViewModel, tab: Int, setTab: (Int) -> Unit, push: (Route) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Crossfade(tab, label = "tab") { t ->
                when (t) {
                    0 -> HomeScreen(vm, setTab, push)
                    1 -> ProfilesScreen(vm, push)
                    2 -> ProtectionScreen(vm, push)
                    3 -> ActivityScreen(vm)
                    else -> SettingsScreen(vm, push)
                }
            }
        }
        ShieldNavBar(tab, setTab)
    }
}
