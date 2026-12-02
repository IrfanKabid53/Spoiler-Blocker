package com.spoilershield.ui

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spoilershield.data.*
import java.util.Calendar

private const val STEPS = 7
private val stepTitles = listOf("Category", "Name", "Keywords", "Apps", "Protection level", "Expiry", "Review")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardScreen(vm: MainViewModel, editId: String?, close: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val existing = remember(editId) { st.profiles.firstOrNull { it.id == editId } }
    val ctx = LocalContext.current

    var step by remember { mutableIntStateOf(if (existing != null) 1 else 0) }
    var category by remember { mutableStateOf(existing?.category ?: Category.MOVIE) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var keywords by remember { mutableStateOf(existing?.keywords ?: emptyList()) }
    var kwInput by remember { mutableStateOf("") }
    var pkgs by remember { mutableStateOf(existing?.packages ?: emptySet()) }
    var level by remember { mutableStateOf(existing?.level ?: st.settings.defaultLevel) }
    var expires by remember { mutableStateOf(existing?.expiresAt) }
    var expLabel by remember { mutableStateOf(if (existing?.expiresAt == null) "None" else "Custom") }
    var accent by remember { mutableLongStateOf(existing?.accent ?: Category.MOVIE.accent) }
    val col = Color(accent)

    // Pre-select installed well-known apps for new profiles once the app list is ready.
    var preselected by remember { mutableStateOf(existing != null) }
    LaunchedEffect(apps) {
        if (!preselected && apps.isNotEmpty()) { pkgs = apps.map { it.pkg }.filter { it in Presets.KNOWN_SOCIAL }.toSet(); preselected = true }
    }

    val canNext = when (step) { 1 -> name.isNotBlank(); 2 -> keywords.isNotEmpty(); else -> true }
    val progress by animateFloatAsState((step + 1f) / STEPS, label = "progress")

    fun save() {
        val id = existing?.id ?: vm.newId()
        vm.saveProfile(Profile(id, name.trim(), category, keywords, pkgs, level, accent, true, expires, existing?.createdAt ?: System.currentTimeMillis()))
        close()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar(if (existing != null) "Edit profile" else "New profile", { if (step > (if (existing != null) 1 else 0)) step-- else close() }) { Label("${step + 1} / $STEPS") }
        // Animated progress indicator
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Sh.Elev)) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(col, Sh.Cyan))))
        }
        Spacer(Modifier.height(10.dp))
        Label(stepTitles[step], Modifier.padding(horizontal = 24.dp), col)

        AnimatedContent(
            targetState = step, modifier = Modifier.weight(1f),
            transitionSpec = {
                if (targetState > initialState) (slideInHorizontally { it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 5 } + fadeOut())
                else (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { it / 5 } + fadeOut())
            }, label = "wizard"
        ) { s ->
            when (s) {
                0 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("What are you protecting yourself from?", style = Sh.Display.copy(fontSize = 26.sp))
                    Category.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { c ->
                                val sel = c == category
                                val a = Color(c.accent)
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (sel) a.copy(alpha = 0.16f) else Sh.Card)
                                        .border(1.dp, if (sel) a else Sh.Line, RoundedCornerShape(20.dp))
                                        .clickable { category = c; accent = c.accent }.padding(16.dp)
                                ) {
                                    ProfileGlyph(c, a, 48.dp)
                                    Spacer(Modifier.height(12.dp))
                                    Text(c.label, style = Sh.Heading)
                                    Label(c.tag, color = if (sel) a else Sh.Text3)
                                }
                            }
                        }
                    }
                }
                1 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Name it.", style = Sh.Display.copy(fontSize = 26.sp))
                    ShieldTextField(name, { name = it.take(60) }, "e.g. Avengers: Doomsday", Modifier.fillMaxWidth())
                    if (category == Category.MOVIE && existing == null) {
                        Column(Modifier.fillMaxWidth().glass(accent = Sh.Violet).clickable {
                            name = Presets.DOOMSDAY_NAME; keywords = Presets.DOOMSDAY_KEYWORDS
                        }.padding(16.dp)) {
                            Label("Ready-made preset", color = Sh.Violet2)
                            Text("Avengers: Doomsday", style = Sh.Heading)
                            Text("Tap to fill in the name and ${Presets.DOOMSDAY_KEYWORDS.size} suggested keywords. You can edit them next.", style = Sh.Small)
                        }
                    }
                    Label("Accent colour")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Presets.ACCENTS.forEach { a ->
                            Box(Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(a))
                                .border(3.dp, if (a == accent) Color.White else Color.Transparent, androidx.compose.foundation.shape.CircleShape).clickable { accent = a })
                        }
                    }
                }
                2 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Add the words that would spoil it.", style = Sh.Display.copy(fontSize = 26.sp))
                    ShieldTextField(kwInput, { kwInput = it }, "Comma or new-line separated", Modifier.fillMaxWidth(), singleLine = false)
                    GhostButton("Add keywords", {
                        keywords = Keywords.add(keywords, Keywords.parse(kwInput)).list; kwInput = ""
                    }, accent = col)
                    Label("${keywords.size} keywords")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        keywords.forEach { k -> KeywordChip(k, col, onRemove = { keywords = keywords - k }) }
                    }
                }
                3 -> Column(Modifier.fillMaxSize()) {
                    Text("Which apps should be shielded?", style = Sh.Display.copy(fontSize = 26.sp), modifier = Modifier.padding(20.dp))
                    AppPicker(vm, pkgs, col, { pkgs = it }, Modifier.weight(1f))
                }
                4 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("How strong should the shield be?", style = Sh.Display.copy(fontSize = 26.sp))
                    MaskMode.entries.forEachIndexed { i, m ->
                        val sel = m == level
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (sel) col.copy(alpha = 0.14f) else Sh.Card)
                                .border(1.dp, if (sel) col else Sh.Line, RoundedCornerShape(20.dp)).clickable { level = m }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = 0.12f + 0.07f * i)), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", style = Sh.Title.copy(color = col))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column { Text(m.label, style = Sh.Heading); Text(m.blurb, style = Sh.Small) }
                        }
                    }
                }
                5 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Until when? (optional)", style = Sh.Display.copy(fontSize = 26.sp))
                    Text("Protection for this profile switches itself off at the date you choose, for example after you've watched the film.", style = Sh.Body)
                    fun inDays(d: Int) = System.currentTimeMillis() + d * 86_400_000L
                    ChoiceRow(listOf("None", "1 day", "3 days", "1 week", "2 weeks", "1 month"), expLabel, { it }, {
                        expLabel = it
                        expires = when (it) { "1 day" -> inDays(1); "3 days" -> inDays(3); "1 week" -> inDays(7); "2 weeks" -> inDays(14); "1 month" -> inDays(30); else -> null }
                    }, col)
                    GhostButton("Pick a date…", {
                        val c = Calendar.getInstance().apply { timeInMillis = expires ?: System.currentTimeMillis() }
                        DatePickerDialog(ctx, { _, y, m, d ->
                            expLabel = "Custom"
                            expires = Calendar.getInstance().apply { set(y, m, d, 23, 59, 0) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    }, accent = col)
                    Text(if (expires == null) "No expiry — runs until you turn it off." else "Ends " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(expires!!)), style = Sh.Body.copy(color = Sh.Text))
                }
                else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Ready to shield.", style = Sh.Display.copy(fontSize = 26.sp))
                    Row(Modifier.fillMaxWidth().glass(accent = col).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProfileGlyph(category, col, 60.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Label(category.label, color = col)
                            Text(name.uppercase(), style = Sh.Heading.copy(fontSize = 18.sp))
                            Text("${keywords.size} keywords · ${pkgs.size} apps · ${level.label}", style = Sh.Small)
                            Text(if (expires == null) "No expiry" else "Ends " + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(expires!!)), style = Sh.Small)
                        }
                    }
                    if (pkgs.isEmpty()) Text("No apps selected yet — the shield won't scan anything until you pick at least one.", style = Sh.Small.copy(color = Sh.Amber))
                }
            }
        }

        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step < STEPS - 1) {
                GradientButton("Continue", { step++ }, Modifier.weight(1f), enabled = canNext, colors = listOf(col, Sh.VioletDeep))
            } else {
                GradientButton(if (existing != null) "Save changes" else "Create & activate", { save() }, Modifier.weight(1f), enabled = name.isNotBlank() && keywords.isNotEmpty(), colors = listOf(Sh.Green, Color(0xFF059669)))
            }
        }
    }
}
