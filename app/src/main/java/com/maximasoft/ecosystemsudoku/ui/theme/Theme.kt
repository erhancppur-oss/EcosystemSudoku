package com.maximasoft.ecosystemsudoku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.maximasoft.ecosystemsudoku.data.ThemeMode

/** Game-specific palette (board, tiles, effects) for the two themes. */
@Immutable
data class EcoPalette(
    val night: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val frame: Color,
    val frameDark: Color,
    val tileA: Color,
    val tileB: Color,
    val tileGiven: Color,
    val lineThin: Color,
    val lineThick: Color,
    val selected: Color,
    val peerHighlight: Color,
    val sameSpecies: Color,
    val text: Color,
    val textSoft: Color,
    val moss: Color,
    val gold: Color,
    val danger: Color,
    val amber: Color,
    val card: Color,
    val cardBorder: Color,
    val vine: Color,
    val bloom: Color,
)

val DayPalette = EcoPalette(
    night = false,
    bgTop = Color(0xFFF3EACB),
    bgBottom = Color(0xFFCFE0B4),
    frame = Color(0xFF7A5A34),
    frameDark = Color(0xFF4E3820),
    tileA = Color(0xFFF8EED4),
    tileB = Color(0xFFEDE6C4),
    tileGiven = Color(0xFFE9DDB6),
    lineThin = Color(0xFFC4AD82),
    lineThick = Color(0xFF6B4F2C),
    selected = Color(0xFFFFD873),
    peerHighlight = Color(0x33E2A93B),
    sameSpecies = Color(0x6688C070),
    text = Color(0xFF1F3A2B),
    textSoft = Color(0xFF55705C),
    moss = Color(0xFF2F6B3F),
    gold = Color(0xFFE2A93B),
    danger = Color(0xFFD6453B),
    amber = Color(0xFFF29D38),
    card = Color(0xFFFFF8E6),
    cardBorder = Color(0xFFD9C79C),
    vine = Color(0xFF3E8E4A),
    bloom = Color(0xFFF28DB2),
)

val NightPalette = EcoPalette(
    night = true,
    bgTop = Color(0xFF0C1712),
    bgBottom = Color(0xFF15301F),
    frame = Color(0xFF2E4A36),
    frameDark = Color(0xFF15241A),
    tileA = Color(0xFF1C2D23),
    tileB = Color(0xFF21362A),
    tileGiven = Color(0xFF263D2F),
    lineThin = Color(0xFF34503F),
    lineThick = Color(0xFF7FA36A),
    selected = Color(0xFF4F6B2E),
    peerHighlight = Color(0x2AF2C45A),
    sameSpecies = Color(0x5566B36A),
    text = Color(0xFFE6EFD8),
    textSoft = Color(0xFF9DB79A),
    moss = Color(0xFF7CC47F),
    gold = Color(0xFFF2C45A),
    danger = Color(0xFFFF6B5E),
    amber = Color(0xFFFFB050),
    card = Color(0xFF1A2B21),
    cardBorder = Color(0xFF35533F),
    vine = Color(0xFF6CCB72),
    bloom = Color(0xFFFFA6D0),
)

val LocalEco = staticCompositionLocalOf { DayPalette }

private val Serif = FontFamily.Serif

private val EcoTypography = Typography(
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
)

@Composable
fun EcoTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val night = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DAY -> false
        ThemeMode.NIGHT -> true
    }
    val p = if (night) NightPalette else DayPalette
    val scheme = if (night) darkColorScheme(
        primary = p.moss, onPrimary = Color(0xFF0C1712), secondary = p.gold, onSecondary = Color(0xFF1A1200),
        background = p.bgTop, surface = p.card, onSurface = p.text, onBackground = p.text,
        surfaceVariant = p.tileB, onSurfaceVariant = p.textSoft, error = p.danger, outline = p.cardBorder,
        surfaceContainer = p.card, surfaceContainerHigh = p.card, surfaceContainerLow = p.card,
    ) else lightColorScheme(
        primary = p.moss, onPrimary = Color.White, secondary = p.gold, onSecondary = Color(0xFF2A1C00),
        background = p.bgTop, surface = p.card, onSurface = p.text, onBackground = p.text,
        surfaceVariant = p.tileB, onSurfaceVariant = p.textSoft, error = p.danger, outline = p.cardBorder,
        surfaceContainer = p.card, surfaceContainerHigh = p.card, surfaceContainerLow = p.card,
    )
    CompositionLocalProvider(LocalEco provides p) {
        MaterialTheme(colorScheme = scheme, typography = EcoTypography, content = content)
    }
}
