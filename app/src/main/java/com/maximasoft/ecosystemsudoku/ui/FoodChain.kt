package com.maximasoft.ecosystemsudoku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Ring order: both food chains run around the wheel; the Sun & Water sit in the middle. */
private val RING = listOf(
    Species.CLOVER, Species.CATERPILLAR, Species.FROG, Species.SNAKE, Species.EAGLE,
    Species.FOX, Species.RABBIT, Species.BERRY,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodChainSheet(onDismiss: () -> Unit) {
    val pal = LocalEco.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = pal.card,
    ) {
        FoodChainWheel(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp))
    }
}

@Composable
fun FoodChainWheel(modifier: Modifier = Modifier) {
    val pal = LocalEco.current
    val clock = rememberClock()
    var selected by remember { mutableIntStateOf(-1) }
    val tm = rememberTextMeasurer()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Food Chain Wheel", style = MaterialTheme.typography.headlineSmall, color = pal.text)
        Text(
            "Arrows point from prey to the species that eats it. A predator and its prey may never touch (up, down, left or right).",
            style = MaterialTheme.typography.bodyMedium, color = pal.textSoft, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        Canvas(
            Modifier.fillMaxWidth(0.95f).aspectRatio(1f).pointerInput(Unit) {
                detectTapGestures { p ->
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.width * 0.37f
                    val d = hypot(p.x - c.x, p.y - c.y)
                    selected = if (d < size.width * 0.13f) Species.SUN.ordinal
                    else if (d > r * 0.6f) {
                        var a = atan2(p.y - c.y, p.x - c.x) + PI / 2
                        if (a < 0) a += 2 * PI
                        val idx = ((a / (2 * PI / RING.size)) + 0.5).toInt() % RING.size
                        RING[idx].ordinal
                    } else -1
                }
            }
        ) {
            val t = clock.value
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.width * 0.37f
            val icon = size.width * 0.125f
            fun pos(s: Species): Offset {
                if (s == Species.SUN) return c
                val i = RING.indexOf(s)
                val a = -PI / 2 + i * 2 * PI / RING.size
                return Offset(c.x + cos(a).toFloat() * r, c.y + sin(a).toFloat() * r)
            }
            drawCircle(Brush.radialGradient(listOf(pal.gold.copy(alpha = 0.25f), Color.Transparent), c, r * 1.3f), r * 1.3f, c)
            drawCircle(pal.cardBorder, r, c, style = Stroke(2f))
            // arrows prey -> predator
            for ((pred, prey) in com.maximasoft.ecosystemsudoku.game.Ecosystem.PAIRS) {
                val a = pos(Species.entries[prey]); val b = pos(Species.entries[pred])
                val active = selected == pred || selected == prey
                val col = if (active) pal.danger else pal.moss.copy(alpha = if (selected >= 0) 0.25f else 0.8f)
                val dir = (b - a) / (b - a).getDistance()
                val s = a + dir * icon * 0.62f
                val e = b - dir * icon * 0.62f
                drawLine(col, s, e, if (active) 7f else 5f, StrokeCap.Round)
                val perp = Offset(-dir.y, dir.x)
                val head = Path().apply {
                    moveTo(e.x, e.y)
                    lineTo((e - dir * 22f + perp * 12f).x, (e - dir * 22f + perp * 12f).y)
                    lineTo((e - dir * 22f - perp * 12f).x, (e - dir * 22f - perp * 12f).y)
                    close()
                }
                drawPath(head, col)
                // a little "travelling energy" dot
                val k = ((t * 0.6f) % 1f)
                drawCircle(pal.gold.copy(alpha = if (active || selected < 0) 0.9f else 0.2f), 5f, s + (e - s) * k)
            }
            for (s in Species.entries) {
                val p = pos(s)
                val related = selected < 0 || selected == s.ordinal ||
                    s.prey?.ordinal == selected || s.predator?.ordinal == selected
                val sel = selected == s.ordinal
                drawCircle(if (sel) pal.selected else pal.tileA, icon * 0.6f, p)
                drawCircle(if (sel) pal.gold else pal.cardBorder, icon * 0.6f, p, style = Stroke(if (sel) 5f else 2.5f))
                with(SpeciesArt) { drawSpecies(s, p, icon * (if (sel) 1.0f else 0.9f), t, if (related) 1f else 0.3f) }
                val label = tm.measure(s.shortName, TextStyle(color = pal.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                drawText(label, topLeft = Offset(p.x - label.size.width / 2f, p.y + icon * 0.62f), alpha = if (related) 1f else 0.4f)
            }
        }
        Spacer(Modifier.height(6.dp))
        val s = Species.entries.getOrNull(selected)
        val text = when {
            s == null -> "Tap any species to see who it may never touch."
            s == Species.SUN -> "Sun & Water feed everyone and fear no one. They can sit next to any species."
            else -> buildString {
                append("${s.title} · ${s.role}\n")
                append(s.prey?.let { "Eats ${it.title}. " } ?: "Eats nothing on this board. ")
                append(s.predator?.let { "Hunted by ${it.title}." } ?: "Nothing hunts it.")
                val banned = listOfNotNull(s.prey, s.predator).joinToString(" or ") { it.shortName }
                append("\nNever place it next to $banned.")
            }
        }
        Text(text, style = MaterialTheme.typography.bodyLarge, color = pal.text, textAlign = TextAlign.Center)
    }
}
