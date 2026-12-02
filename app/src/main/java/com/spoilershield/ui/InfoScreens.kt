package com.spoilershield.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
private fun InfoPage(title: String, back: () -> Unit, sections: List<Triple<String, String, Color>>) {
    Column(Modifier.fillMaxSize()) {
        BackBar(title, back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.forEach { (h, b, c) ->
                Column(Modifier.fillMaxWidth().glass(accent = c).padding(16.dp)) {
                    Label(h, color = c)
                    Spacer(Modifier.height(6.dp))
                    Text(b, style = Sh.Body)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun PrivacyScreen(back: () -> Unit) = InfoPage(
    "Privacy", back, listOf(
        Triple("Scanned locally", "Your content is scanned locally to detect spoiler keywords. Spoiler Shield does not upload your social media content to a server.", Sh.Green),
        Triple("No network access", "The app does not declare the INTERNET permission, so it technically cannot send data off your device. There is no account, backend, ads, analytics or cloud sync.", Sh.Green),
        Triple("What is stored", "Your profiles, keywords, chosen apps and settings, kept only on this device. If history is on, each detection stores the app name, profile, matched keyword and time. Post, message and notification text is never saved. Only if you switch on image scanning, the app takes in-memory screenshots of the apps you protect to read text from them; they are never saved or sent anywhere.", Sh.Violet2),
        Triple("Your control", "Turn history off, clear it, or delete all data from Settings. Uninstalling removes everything. Auto-backup is disabled for this app.", Sh.Cyan),
        Triple("Honest note about Accessibility", "Android's Accessibility permission technically allows reading on-screen text. Spoiler Shield only reads windows of apps you selected, only while protection is running, and only to compare text with your keywords in memory.", Sh.Amber)
    )
)

@Composable
fun LimitsScreen(back: () -> Unit) = InfoPage(
    "Technical limitations", back, listOf(
        Triple("Only text Android exposes", "The shield reads what apps expose to accessibility. Text inside images, videos, memes and thumbnails isn't visible to it unless you enable image scanning (OCR) in Settings, which reads printed text only. It cannot recognise faces, scenes or characters without text.", Sh.Amber),
        Triple("Covering is approximate", "Shields are drawn as overlay rectangles at the position Android reports. The surrounding post is estimated from the view hierarchy, so a shield may cover more or less than one post, and may lag briefly while you scroll fast.", Sh.Amber),
        Triple("Touches on a shield", "A shield captures touches inside its own rectangle (that's what stops accidental reveals). Everything outside it, including scrolling, navigation and the keyboard, is untouched. Start scrolling from outside the shield.", Sh.Amber),
        Triple("Notifications", "Android doesn't let an app edit another app's notification. Hide previews dismisses the original and posts a neutral one that opens the original app; Block dismisses it. Ongoing and call notifications are never touched.", Sh.Cyan),
        Triple("Apps that hide content", "Banking and some secure or DRM windows block accessibility reading by design, and Spoiler Shield doesn't try to bypass that. Battery optimisers on some phones may stop the service; exclude Spoiler Shield from them if protection stops.", Sh.Cyan),
        Triple("Keyword precision", "Broad words like \"Marvel\" or \"Ending\" will shield unrelated content. Trim your list if it over-triggers.", Sh.Violet2)
    )
)
