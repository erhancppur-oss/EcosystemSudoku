package com.maximasoft.ecosystemsudoku.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maximasoft.ecosystemsudoku.ui.art.Pics.cover
import com.maximasoft.ecosystemsudoku.ui.art.Pics.pic
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.geometry.CornerRadius
import kotlin.math.sin

/** Running clock in seconds for idle animations. */
@Composable
fun rememberClock(): androidx.compose.runtime.State<Float> {
    val t = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { t.floatValue = (it - start) / 1e9f }
    }
    return t
}

private val LEAF_TINT = ColorFilter.tint(Color(0xFF7FC24A), BlendMode.Modulate)

/** Gradient sky with slowly drifting leaves and (at night) fireflies. */
@Composable
fun EcoBackground(content: @Composable BoxScope.() -> Unit) {
    val pal = LocalEco.current
    val clock = rememberClock()
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(pal.bgTop, pal.bgBottom)))) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            cover(if (pal.night) "f_night" else "f_day")
            // a light mist keeps the text readable
            val v = pal.bgTop
            drawRect(Brush.verticalGradient(0f to v.copy(alpha = 0.62f), 0.35f to v.copy(alpha = 0.45f), 0.7f to v.copy(alpha = if (pal.night) 0.25f else 0.52f), 1f to v.copy(alpha = if (pal.night) 0.1f else 0.42f)))
            if (pal.night) {
                for (k in 0 until 18) {
                    val x = ((k * 97 % 100) / 100f + sin(t * 0.13f + k) * 0.05f) * size.width
                    val y = ((k * 53 % 100) / 100f + sin(t * 0.17f + k * 2) * 0.04f) * size.height
                    val a = 0.45f + 0.4f * sin(t * 1.7f + k * 1.3f)
                    val r = (10 + k % 4 * 3).dp.toPx()
                    pic("p_glow", Offset(x - r, y - r), Size(r * 2, r * 2), a)
                }
            }
            for (k in 0 until 9) {
                val period = 14f + k * 2.3f
                val p = ((t + k * 5.1f) % period) / period
                val x = ((k * 37 % 100) / 100f) * size.width + sin(p * 9f + k) * 40f
                val y = -30f + p * (size.height + 60f)
                rotate(p * 540f + k * 40f, Offset(x, y)) {
                    val w = (9 + k % 3 * 3).dp.toPx()
                    val f = 0.3f + 0.7f * kotlin.math.abs(sin(p * 11f + k))
                    pic("p_leaf", Offset(x - w, y - w * f), Size(w * 2, w * 2 * f), if (pal.night) 0.45f else 0.9f, LEAF_TINT)
                }
            }
        }
        content()
    }
}

/** Big tactile button with a spring press. */
@Composable
fun EcoButton(
    text: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    color: Color = LocalEco.current.moss,
    textColor: Color = if (LocalEco.current.night) Color(0xFF0C1712) else Color.White,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.94f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .scale(s)
            .shadow(if (enabled) 6.dp else 0.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(0f to color.lighten(0.34f), 0.1f to color.lighten(0.16f), 0.55f to color, 1f to color.darken(0.22f)), shape)
            .drawWithContent {
                // glossy top, shaded lower lip
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.03f)), endY = size.height * 0.48f), Offset(4.dp.toPx(), 2.dp.toPx()), Size(size.width - 8.dp.toPx(), size.height * 0.46f), CornerRadius(15.dp.toPx()))
                drawRect(Color.Black.copy(alpha = 0.16f), Offset(0f, size.height - 4.dp.toPx()), Size(size.width, 4.dp.toPx()))
                drawContent()
            }
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable(src, null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, null, tint = textColor.copy(alpha = if (enabled) 1f else 0.5f), modifier = Modifier.size(22.dp))
                Box(Modifier.size(10.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text, color = textColor.copy(alpha = if (enabled) 1f else 0.5f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (sub != null) Text(sub, color = textColor.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

fun Color.lighten(f: Float) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)

@Composable
fun EcoCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalEco.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(pal.card, shape)
            .border(1.dp, pal.cardBorder, shape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    val pal = LocalEco.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = pal.text)
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = pal.text, modifier = Modifier.weight(1f))
        actions()
    }
}
