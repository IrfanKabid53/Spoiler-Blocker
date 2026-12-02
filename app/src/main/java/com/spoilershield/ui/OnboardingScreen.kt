package com.spoilershield.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun OnboardingScreen(vm: MainViewModel, onDone: () -> Unit) {
    val perms by vm.perms.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedShield(active = perms.accessibility, size = 170.dp)
            Label("Spoiler Shield", color = Sh.Violet2)
            Spacer(Modifier.height(4.dp))
            Text("Watch it fresh.", style = Sh.Display.copy(fontSize = 34.sp, textAlign = TextAlign.Center))
            Spacer(Modifier.height(6.dp))
            Text("Keep using your apps. Spoiler Shield covers posts, messages and notifications that match your keywords. Here is what it needs, and why:", style = Sh.Body.copy(textAlign = TextAlign.Center))
        }
        PermissionsList(perms)
        Text("Nothing is enabled silently: each button opens Android's own settings and you decide. Without these permissions the app still works as a keyword manager, but it can't shield anything.", style = Sh.Small)
        GradientButton(if (perms.accessibility) "Enter the Shield" else "Continue without enabling", onDone, Modifier.fillMaxWidth())
    }
}
