package com.spoilershield.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spoilershield.data.Category
import com.spoilershield.data.IconCache
import com.spoilershield.data.InstalledApp
import com.spoilershield.data.Detection
import com.spoilershield.data.Profile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ───────── Backdrop ─────────

@Composable
fun ShieldBackground(content: @Composable BoxScope.() -> Unit) {
    val stars = remember { val r = Random(7); List(70) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    Box(
        Modifier.fillMaxSize().background(Sh.Bg).drawBehind {
            drawRect(Brush.radialGradient(listOf(Sh.Violet.copy(alpha = 0.26f), Color.Transparent), Offset(size.width * 0.5f, -size.height * 0.02f), size.width * 1.1f))
            drawRect(Brush.radialGradient(listOf(Sh.Cyan.copy(alpha = 0.09f), Color.Transparent), Offset(size.width, size.height * 0.85f), size.width * 0.9f))
            stars.forEach { (x, y, s) -> drawCircle(Color.White.copy(alpha = 0.06f + 0.22f * s), 0.6f + 1.1f * s, Offset(x * size.width, y * size.height)) }
        },
        content = content
    )
}

// ───────── Text helpers ─────────

@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = Sh.Text2) =
    Text(text.uppercase(), modifier, style = Sh.Label.copy(color = color))

@Composable
fun ScreenTitle(kicker: String, title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Label(kicker, color = Sh.Violet2)
            Spacer(Modifier.height(4.dp))
            Text(title, style = Sh.Display)
        }
        trailing?.invoke()
    }
}

// ───────── Buttons ─────────

@Composable
fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, colors: List<Color> = listOf(Sh.Violet, Sh.VioletDeep)) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.alpha(if (enabled) 1f else 0.4f)
            .shadow(if (enabled) 14.dp else 0.dp, shape, ambientColor = colors.first(), spotColor = colors.first())
            .clip(shape).background(Brush.linearGradient(colors))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, style = Sh.Heading.copy(fontSize = 15.sp)) }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Color = Sh.Violet2) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.clip(shape).border(1.dp, accent.copy(alpha = 0.5f), shape).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, style = Sh.Heading.copy(fontSize = 14.sp, color = accent)) }
}

@Composable
fun IconTile(icon: ImageVector, onClick: () -> Unit, tint: Color = Sh.Text, desc: String? = null) {
    Box(
        Modifier.size(42.dp).glass(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, desc, tint = tint, modifier = Modifier.size(20.dp)) }
}

@Composable
fun BackBar(title: String, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(Icons.Default.ArrowBack, onBack, desc = "Back")
        Spacer(Modifier.width(14.dp))
        Text(title, style = Sh.Title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.invoke()
    }
}

// ───────── Chips, pills, stats ─────────

@Composable
fun KeywordChip(text: String, accent: Color = Sh.Violet2, onClick: (() -> Unit)? = null, onRemove: (() -> Unit)? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(50))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(start = 14.dp, end = if (onRemove != null) 6.dp else 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, style = Sh.Body.copy(color = Sh.Text, fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onRemove != null) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.size(22.dp).clip(CircleShape).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Close, "Remove $text", tint = accent, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun StatusPill(active: Boolean, text: String) {
    val c = if (active) Sh.Green else Sh.Text3
    val pulse = if (active && LocalAnim.current == 2) {
        rememberInfiniteTransition(label = "pill").animateFloat(0.35f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "a").value
    } else 1f
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(c.copy(alpha = 0.12f)).border(1.dp, c.copy(alpha = 0.4f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).alpha(pulse).clip(CircleShape).background(c))
        Spacer(Modifier.width(7.dp))
        Label(text, color = c)
    }
}

@Composable
fun StatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier, glyph: @Composable () -> Unit) {
    Column(modifier.glass(RoundedCornerShape(20.dp)).padding(16.dp)) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(accent.copy(alpha = 0.32f), accent.copy(alpha = 0.06f)))),
            contentAlignment = Alignment.Center
        ) { glyph() }
        Spacer(Modifier.height(14.dp))
        Text(value, style = Sh.Display.copy(fontSize = 28.sp))
        Spacer(Modifier.height(2.dp))
        Label(label)
    }
}

@Composable
fun QuickActionCard(title: String, sub: String, accent: Color, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.glass(RoundedCornerShape(20.dp), accent.copy(alpha = 0.5f)).clickable(onClick = onClick)) {
        Box(Modifier.size(90.dp).align(Alignment.TopEnd).drawBehind {
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.30f), Color.Transparent)), radius = size.minDimension)
        })
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(18.dp))
            Text(title, style = Sh.Heading)
            Text(sub, style = Sh.Small)
        }
    }
}

// ───────── Custom switch ─────────

@Composable
fun ShieldSwitch(checked: Boolean, onChange: (Boolean) -> Unit, accent: Color = Sh.Violet) {
    Switch(
        checked, onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = accent, checkedBorderColor = accent,
            uncheckedThumbColor = Sh.Text2, uncheckedTrackColor = Sh.Elev, uncheckedBorderColor = Sh.Line
        )
    )
}

// ───────── Shield art ─────────

fun shieldPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.5f, 0f)
    cubicTo(w * 0.65f, h * 0.1f, w * 0.85f, h * 0.14f, w, h * 0.14f)
    lineTo(w, h * 0.5f)
    cubicTo(w, h * 0.78f, w * 0.75f, h * 0.93f, w * 0.5f, h)
    cubicTo(w * 0.25f, h * 0.93f, 0f, h * 0.78f, 0f, h * 0.5f)
    lineTo(0f, h * 0.14f)
    cubicTo(w * 0.15f, h * 0.14f, w * 0.35f, h * 0.1f, w * 0.5f, 0f)
    close()
}

@Composable
private fun rememberOrbit(animate: Boolean, periodMs: Int): State<Float> =
    if (animate) rememberInfiniteTransition(label = "orbit").animateFloat(0f, 360f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "deg")
    else remember { mutableStateOf(0f) }

/** Hero shield: glow, orbital rings with satellites, activation pulse. Dims when inactive. */
@Composable
fun AnimatedShield(active: Boolean, modifier: Modifier = Modifier, size: Dp = 200.dp) {
    val anim = LocalAnim.current
    val power by animateFloatAsState(if (active) 1f else 0f, if (anim == 0) snap() else spring(dampingRatio = 0.55f, stiffness = 120f), label = "power")
    val orbit1 by rememberOrbit(anim == 2 && active, 26000)
    val orbit2 by rememberOrbit(anim == 2 && active, 41000)
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(active) {
        if (active && anim > 0) { pulse.snapTo(0f); pulse.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
    }
    Canvas(modifier.size(size)) {
        val c = center
        val r = this.size.minDimension / 2f
        val tint = lerpColor(Sh.Text3, Sh.Violet, power)
        // ambient glow
        drawCircle(Brush.radialGradient(listOf(Sh.Violet.copy(alpha = 0.40f * power), Sh.Cyan.copy(alpha = 0.08f * power), Color.Transparent), c, r), r, c)
        // rings
        rotate(orbit1, c) { drawRing(c, r * 0.96f, tint.copy(alpha = 0.35f), power, 3) }
        rotate(-orbit2, c) { drawRing(c, r * 0.78f, Sh.Cyan.copy(alpha = 0.30f * power + 0.08f), power, 2) }
        // activation pulse
        if (pulse.value < 1f) drawCircle(Sh.Green.copy(alpha = 0.5f * (1f - pulse.value)), r * (0.45f + 0.55f * pulse.value), c, style = Stroke(2.5f))
        // shield
        val sw = r * 0.82f
        val sh = r * 0.98f
        val s = 0.9f + 0.1f * power
        translate(c.x - sw * s / 2f, c.y - sh * s / 2f) {
            scale(s, s, Offset.Zero) {
                val p = shieldPath(sw, sh)
                drawPath(p, Brush.linearGradient(listOf(lerpColor(Sh.Elev, Sh.Violet2, power), lerpColor(Sh.Bg2, Sh.VioletDeep, power)), Offset.Zero, Offset(sw, sh)))
                drawPath(p, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f * power + 0.1f), Color.Transparent)), style = Stroke(2.2f))
                val mark = Path().apply {
                    if (power > 0.5f) { moveTo(sw * 0.3f, sh * 0.47f); lineTo(sw * 0.45f, sh * 0.62f); lineTo(sw * 0.72f, sh * 0.34f) }
                    else { moveTo(sw * 0.3f, sh * 0.34f); lineTo(sw * 0.7f, sh * 0.66f); moveTo(sw * 0.7f, sh * 0.34f); lineTo(sw * 0.3f, sh * 0.66f) }
                }
                drawPath(mark, Color.White.copy(alpha = 0.55f + 0.4f * power), style = Stroke(sw * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))

private fun DrawScope.drawRing(c: Offset, radius: Float, color: Color, power: Float, dots: Int) {
    drawCircle(color, radius, c, style = Stroke(1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 9f))))
    for (i in 0 until dots) {
        val a = (2 * PI * i / dots).toFloat()
        drawCircle(Sh.Violet2.copy(alpha = 0.4f + 0.55f * power), 3.2f, Offset(c.x + radius * cos(a), c.y + radius * sin(a)))
    }
}

@Composable
fun PowerButton(on: Boolean, onClick: () -> Unit) {
    val c = if (on) Sh.Green else Sh.Violet
    Box(
        Modifier.size(78.dp).shadow(if (on) 18.dp else 10.dp, CircleShape, ambientColor = c, spotColor = c)
            .clip(CircleShape).background(Brush.linearGradient(listOf(c, if (on) Color(0xFF059669) else Sh.VioletDeep)))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(30.dp)) {
            val w = size.width
            drawArc(Color.White, -60f, 300f, false, Offset(w * 0.1f, w * 0.14f), Size(w * 0.8f, w * 0.8f), style = Stroke(w * 0.1f, cap = StrokeCap.Round))
            drawLine(Color.White, Offset(w * 0.5f, 0f), Offset(w * 0.5f, w * 0.5f), w * 0.1f, StrokeCap.Round)
        }
    }
}

// ───────── Profile art & cards ─────────

@Composable
fun ProfileGlyph(category: Category, accent: Color, size: Dp = 56.dp) {
    Canvas(Modifier.size(size).clip(RoundedCornerShape(size / 3.2f)).background(Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), Sh.Bg2)))) {
        val w = this.size.width; val c = center; val st = Stroke(w * 0.045f, cap = StrokeCap.Round)
        val col = Color.White.copy(alpha = 0.85f)
        when (category) {
            Category.MOVIE -> { drawCircle(col, w * 0.26f, c, style = st); for (i in 0 until 6) { val a = (PI / 3 * i).toFloat(); drawLine(col.copy(alpha = 0.6f), c, Offset(c.x + w * 0.26f * cos(a), c.y + w * 0.26f * sin(a)), w * 0.03f) } }
            Category.TV -> { drawRoundRect(col, Offset(w * 0.2f, w * 0.3f), Size(w * 0.6f, w * 0.42f), androidx.compose.ui.geometry.CornerRadius(w * 0.06f), style = st); drawLine(col, Offset(w * 0.5f, w * 0.3f), Offset(w * 0.36f, w * 0.16f), w * 0.04f, StrokeCap.Round); drawLine(col, Offset(w * 0.5f, w * 0.3f), Offset(w * 0.64f, w * 0.16f), w * 0.04f, StrokeCap.Round) }
            Category.ANIME -> { for (i in 0 until 8) { val a = (PI / 4 * i).toFloat(); val r2 = if (i % 2 == 0) w * 0.32f else w * 0.18f; drawLine(col, c, Offset(c.x + r2 * cos(a), c.y + r2 * sin(a)), w * 0.045f, StrokeCap.Round) }; drawCircle(col, w * 0.06f, c) }
            Category.GAME -> { drawLine(col, Offset(w * 0.5f, w * 0.22f), Offset(w * 0.5f, w * 0.78f), w * 0.1f, StrokeCap.Round); drawLine(col, Offset(w * 0.22f, w * 0.5f), Offset(w * 0.78f, w * 0.5f), w * 0.1f, StrokeCap.Round) }
            Category.SPORTS -> { drawArc(col, 200f, 140f, false, Offset(w * 0.16f, w * 0.3f), Size(w * 0.68f, w * 0.68f), style = st); drawArc(col.copy(alpha = 0.6f), 200f, 140f, false, Offset(w * 0.28f, w * 0.42f), Size(w * 0.44f, w * 0.44f), style = st); drawCircle(col, w * 0.05f, Offset(w * 0.5f, w * 0.3f)) }
            Category.CUSTOM -> { val p = Path(); for (i in 0 until 6) { val a = (PI / 3 * i - PI / 2).toFloat(); val pt = Offset(c.x + w * 0.28f * cos(a), c.y + w * 0.28f * sin(a)); if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }; p.close(); drawPath(p, col, style = st) }
        }
    }
}

@Composable
fun ProfileCard(profile: Profile, now: Long, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val accent = Color(profile.accent)
    val live = profile.isLive(now)
    Row(
        Modifier.fillMaxWidth().glass(accent = if (live) accent else null).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileGlyph(profile.category, accent)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Label("${profile.category.label} · ${when { profile.isExpired(now) -> "expired"; live -> "active"; else -> "paused" }}", color = if (live) accent else Sh.Text3)
            Spacer(Modifier.height(3.dp))
            Text(profile.name.uppercase(), style = Sh.Heading.copy(fontSize = 17.sp, letterSpacing = 0.4.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text("${profile.keywords.size} keywords · ${profile.packages.size} apps", style = Sh.Small)
            Text(expiryText(profile, now), style = Sh.Small.copy(color = Sh.Text3))
        }
        ShieldSwitch(profile.enabled, onToggle, accent)
    }
}

fun expiryText(p: Profile, now: Long): String = when {
    p.expiresAt == null -> "No expiry"
    p.isExpired(now) -> "Expired"
    else -> "Ends " + android.text.format.DateUtils.getRelativeTimeSpanString(p.expiresAt, now, android.text.format.DateUtils.DAY_IN_MILLIS).toString().lowercase()
}

// ───────── App rows ─────────

@Composable
fun AppIcon(pkg: String, size: Dp = 44.dp) {
    val ctx = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, pkg) { value = IconCache.get(ctx, pkg) }
    Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(Sh.Elev), contentAlignment = Alignment.Center) {
        icon?.let { Image(it, null, Modifier.fillMaxSize()) }
    }
}

@Composable
fun ProtectedAppCard(app: InstalledApp, selected: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) accent.copy(alpha = 0.10f) else Sh.Card, shape)
            .border(1.dp, if (selected) accent.copy(alpha = 0.6f) else Sh.Line, shape)
            .clickable { onToggle(!selected) }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(app.pkg)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(app.label, style = Sh.Heading.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Label(if (selected) "Shielded" else "Not protected", color = if (selected) accent else Sh.Text3)
        }
        ShieldSwitch(selected, onToggle, accent)
    }
}

// ───────── Permission card ─────────

@Composable
fun PermissionCard(icon: ImageVector, title: String, desc: String, granted: Boolean, button: String, optionalNote: String? = null, statusOverride: String? = null, onClick: () -> Unit) {
    val c = if (granted) Sh.Green else Sh.Amber
    Column(Modifier.fillMaxWidth().glass(accent = if (granted) Sh.Green else null).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(if (granted) Icons.Default.Check else icon, null, tint = c, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = Sh.Heading)
                Label(statusOverride ?: if (granted) "Enabled" else optionalNote ?: "Needs setup", color = c)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(desc, style = Sh.Body)
        if (!granted) { Spacer(Modifier.height(12.dp)); GhostButton(button, onClick, accent = Sh.Violet2) }
    }
}

// ───────── History timeline ─────────

@Composable
fun ActivityTimelineItem(d: Detection, now: Long, last: Boolean) {
    val accent = if (d.source == "notification") Sh.Cyan else Sh.Violet2
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(Modifier.width(28.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 18.dp).size(10.dp).clip(CircleShape).background(accent))
            if (!last) Box(Modifier.width(1.dp).weight(1f).background(Sh.Line))
        }
        Column(Modifier.weight(1f).padding(bottom = 12.dp).glass(RoundedCornerShape(16.dp)).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(d.app, style = Sh.Heading.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
                Label(android.text.format.DateUtils.getRelativeTimeSpanString(d.ts, now, android.text.format.DateUtils.MINUTE_IN_MILLIS).toString())
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                KeywordChip(d.term, accent)
                Spacer(Modifier.width(8.dp))
                Text("${d.profile} · ${d.source}", style = Sh.Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ───────── Empty state ─────────

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CompositionLocalProvider(LocalAnim provides 0) { AnimatedShield(false, size = 120.dp) }
        Spacer(Modifier.height(12.dp))
        Text(title, style = Sh.Title)
        Spacer(Modifier.height(6.dp))
        Text(body, style = Sh.Body, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

// ───────── Bottom navigation ─────────

private val navLabels = listOf("Home", "Profiles", "Protection", "Activity", "Settings")

@Composable
private fun NavGlyph(i: Int, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width; val st = Stroke(w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (i) {
            0 -> { val p = Path().apply { moveTo(w * .1f, w * .48f); lineTo(w * .5f, w * .12f); lineTo(w * .9f, w * .48f); moveTo(w * .22f, w * .42f); lineTo(w * .22f, w * .86f); lineTo(w * .78f, w * .86f); lineTo(w * .78f, w * .42f) }; drawPath(p, color, style = st) }
            1 -> { drawRoundRect(color, Offset(w * .08f, w * .18f), Size(w * .84f, w * .22f), androidx.compose.ui.geometry.CornerRadius(w * .06f), style = st); drawRoundRect(color, Offset(w * .08f, w * .5f), Size(w * .84f, w * .22f), androidx.compose.ui.geometry.CornerRadius(w * .06f), style = st); drawLine(color, Offset(w * .2f, w * .88f), Offset(w * .8f, w * .88f), w * .085f, StrokeCap.Round) }
            2 -> drawPath(shieldPath(w * .8f, w * .94f).also { it.translate(Offset(w * .1f, w * .03f)) }, color, style = st)
            3 -> { val p = Path().apply { moveTo(w * .06f, w * .55f); lineTo(w * .3f, w * .55f); lineTo(w * .42f, w * .2f); lineTo(w * .58f, w * .85f); lineTo(w * .7f, w * .55f); lineTo(w * .94f, w * .55f) }; drawPath(p, color, style = st) }
            else -> { for (k in 0 until 3) { val y = w * (0.22f + 0.28f * k); drawLine(color, Offset(w * .08f, y), Offset(w * .92f, y), w * .07f, StrokeCap.Round); drawCircle(Sh.Bg2, w * .1f, Offset(w * (0.3f + 0.2f * k), y)); drawCircle(color, w * .1f, Offset(w * (0.3f + 0.2f * k), y), style = st) } }
        }
    }
}

@Composable
fun ShieldNavBar(selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            navLabels.forEachIndexed { i, l ->
                val sel = i == selected
                val bg by animateColorAsState(if (sel) Sh.Violet.copy(alpha = 0.18f) else Color.Transparent, label = "navbg")
                val tint by animateColorAsState(if (sel) Sh.Violet2 else Sh.Text3, label = "navtint")
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(bg)
                        .border(1.dp, if (sel) Sh.Violet.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(20.dp))
                        .clickable { onSelect(i) }.padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NavGlyph(i, tint)
                    Spacer(Modifier.height(3.dp))
                    Text(l.uppercase(), style = Sh.Label.copy(color = tint, fontSize = 8.5.sp, letterSpacing = 0.8.sp), maxLines = 1)
                }
            }
        }
    }
}

// ───────── Settings helpers ─────────

@Composable
fun SettingsCard(title: String, accent: Color = Sh.Violet2, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(8.dp))
            Label(title, color = accent)
        }
        Column(Modifier.fillMaxWidth().glass().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, style = Sh.Heading.copy(fontSize = 15.sp)); Text(sub, style = Sh.Small) }
        ShieldSwitch(checked, onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, accent: Color = Sh.Violet2) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val sel = o == selected
            Box(
                Modifier.clip(Sh.RChip).background(if (sel) accent.copy(alpha = 0.2f) else Sh.Elev)
                    .border(1.dp, if (sel) accent else Sh.Line, Sh.RChip).clickable { onSelect(o) }.padding(horizontal = 14.dp, vertical = 9.dp)
            ) { Text(label(o), style = Sh.Body.copy(color = if (sel) Sh.Text else Sh.Text2, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, fontSize = 13.sp)) }
        }
    }
}

@Composable
fun ShieldTextField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, singleLine: Boolean = true, leading: ImageVector? = null) {
    val leadingContent: (@Composable () -> Unit)? = leading?.let { icon -> @Composable { Icon(icon, null, tint = Sh.Text3) } }
    OutlinedTextField(
        value, onChange, modifier, singleLine = singleLine, shape = RoundedCornerShape(16.dp),
        placeholder = { Text(placeholder, style = Sh.Body.copy(color = Sh.Text3)) },
        leadingIcon = leadingContent,
        textStyle = Sh.Body.copy(color = Sh.Text, fontSize = 15.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Sh.Violet, unfocusedBorderColor = Sh.Line, cursorColor = Sh.Violet2,
            focusedContainerColor = Sh.Card, unfocusedContainerColor = Sh.Card
        )
    )
}
