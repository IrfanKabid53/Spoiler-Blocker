package com.spoilershield.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Design tokens for the "cinematic futuristic protection" identity. */
object Sh {
    val Bg = Color(0xFF080910)
    val Bg2 = Color(0xFF10121C)
    val Card = Color(0xFF151824)
    val Elev = Color(0xFF1C2030)
    val Violet = Color(0xFF8B5CF6)
    val VioletDeep = Color(0xFF6D28D9)
    val Violet2 = Color(0xFFA78BFA)
    val Cyan = Color(0xFF60A5FA)
    val Green = Color(0xFF34D399)
    val Amber = Color(0xFFF59E0B)
    val Red = Color(0xFFF87171)
    val Text = Color(0xFFF4F4F8)
    val Text2 = Color(0xFFA0A4B8)
    val Text3 = Color(0xFF666A80)
    val Line = Color(0x24FFFFFF)

    // Typography scale
    val Display = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp, color = Text)
    val Title = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp, color = Text)
    val Heading = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp, color = Text)
    val Body = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, color = Text2)
    val Small = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, color = Text2)
    val Label = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 1.6.sp, color = Text2)

    val RCard: Shape = RoundedCornerShape(22.dp)
    val RChip: Shape = RoundedCornerShape(12.dp)
}

/** 0 = off, 1 = reduced, 2 = full */
val LocalAnim = compositionLocalOf { 2 }

fun Modifier.glass(shape: Shape = Sh.RCard, accent: Color? = null): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Sh.Card, Sh.Bg2)), shape)
    .border(
        1.dp,
        Brush.linearGradient(listOf((accent ?: Color.White).copy(alpha = if (accent != null) 0.55f else 0.14f), Color.White.copy(alpha = 0.04f))),
        shape
    )

@Composable
fun ShieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Sh.Violet, onPrimary = Color.White, secondary = Sh.Cyan,
            background = Sh.Bg, onBackground = Sh.Text, surface = Sh.Card, onSurface = Sh.Text,
            surfaceVariant = Sh.Elev, onSurfaceVariant = Sh.Text2, outline = Sh.Line, error = Sh.Red
        ),
        content = content
    )
}
