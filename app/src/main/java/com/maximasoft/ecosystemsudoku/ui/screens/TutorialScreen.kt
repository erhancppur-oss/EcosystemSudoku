package com.maximasoft.ecosystemsudoku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maximasoft.ecosystemsudoku.audio.Sfx
import com.maximasoft.ecosystemsudoku.audio.SoundFx
import com.maximasoft.ecosystemsudoku.game.Ecosystem
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.EcoBackground
import com.maximasoft.ecosystemsudoku.ui.EcoButton
import com.maximasoft.ecosystemsudoku.ui.EcoCard
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.rememberClock
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val F = Species.FOX.value
private val S = Species.SUN.value
private val R = Species.RABBIT.value
private val C = Species.CLOVER.value

/** A 4x4 board (2x2 biomes) where no Fox touches a Rabbit. */
private val SOLUTION = intArrayOf(
    F, S, R, C,
    C, R, S, F,
    R, C, F, S,
    S, F, C, R,
)
private val PICKS = listOf(Species.SUN, Species.CLOVER, Species.RABBIT, Species.FOX)

private class TStep(val title: String, val body: String, val blanks: Set<Int>, val glow: Int, val done: String)

private val STEPS = listOf(
    TStep(
        "1 · Every species once",
        "Each row, column and biome holds every species exactly once. Tap the glowing tile, then pick the species missing from its row.",
        setOf(2), 2, "Balanced! That row now holds all four species.",
    ),
    TStep(
        "2 · Predators can't touch prey",
        "A Fox eats Rabbits, so they may never sit side by side (up, down, left or right). Try the Fox in the glowing tile and see what happens.",
        setOf(6, 7, 10), 6, "Well done! Every Fox keeps its distance from the Rabbits.",
    ),
    TStep(
        "3 · Your turn",
        "Fill the rest of the biome. Use both rules. Sun & Water and Clover are safe anywhere here.",
        setOf(1, 4, 8, 11, 13, 14), -1, "A perfectly balanced ecosystem. You're ready!",
    ),
)

@Composable
fun TutorialScreen(sound: SoundFx, haptics: Boolean, onFinish: () -> Unit) {
    val pal = LocalEco.current
    val haptic = LocalHapticFeedback.current
    val clock = rememberClock()
    var stepIdx by remember { mutableIntStateOf(0) }
    val step = STEPS[stepIdx]
    var values by remember(stepIdx) { mutableStateOf(IntArray(16) { if (it in step.blanks) 0 else SOLUTION[it] }) }
    var selected by remember(stepIdx) { mutableIntStateOf(if (step.glow >= 0) step.glow else -1) }
    var message by remember(stepIdx) { mutableStateOf<Pair<String, Boolean>?>(null) }
    var alertCells by remember(stepIdx) { mutableStateOf(emptyList<Int>()) }
    var alertFrom by remember(stepIdx) { mutableIntStateOf(-1) }
    var alertTime by remember(stepIdx) { mutableFloatStateOf(-10f) }
    var alerted by remember(stepIdx) { mutableStateOf(false) }
    val placedAt = remember(stepIdx) { FloatArray(16) { -10f } }
    val complete = values.all { it != 0 }

    fun place(v: Int) {
        val i = selected
        if (i < 0 || i !in step.blanks || complete) return
        val probe = values.copyOf().also { it[i] = 0 }
        val r = i / 4; val c = i % 4
        val dup = (0 until 16).filter { j ->
            j != i && probe[j] == v && (j / 4 == r || j % 4 == c || (j / 8 == i / 8 && (j % 4) / 2 == c / 2))
        }
        val nei = buildList { if (r > 0) add(i - 4); if (r < 3) add(i + 4); if (c > 0) add(i - 1); if (c < 3) add(i + 1) }
        val clash = nei.filter { Ecosystem.clash(v, probe[it]) }
        if (clash.isNotEmpty()) {
            alertCells = clash; alertFrom = i; alertTime = clock.value; alerted = true
            message = "Predator Alert! ${Ecosystem.describe(v, probe[clash.first()])} — they can't be neighbors. Sun & Water fit here instead." to true
            sound.play(Sfx.ALERT)
            if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        if (dup.isNotEmpty()) {
            alertCells = dup; alertFrom = i; alertTime = clock.value
            message = "That ${Species.ofValue(v)!!.shortName} already lives in this row, column or biome." to true
            sound.play(Sfx.DUPLICATE)
            if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }
        values = probe.also { it[i] = v }
        placedAt[i] = clock.value
        alertCells = emptyList()
        sound.play(Sfx.PLACE)
        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (values.all { it != 0 }) {
            message = step.done to false
            sound.play(if (stepIdx == STEPS.lastIndex) Sfx.VICTORY else Sfx.LINE)
        } else {
            message = (if (stepIdx == 1 && alerted) "Now place the Fox where no Rabbit can reach it." else "Nice! Keep going.") to false
            selected = step.blanks.firstOrNull { values[it] == 0 } ?: -1
        }
    }

    EcoBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("How to Play", style = MaterialTheme.typography.headlineSmall, color = pal.text, modifier = Modifier.weight(1f))
                TextButton(onClick = onFinish) { Text("Skip", color = pal.textSoft) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                repeat(STEPS.size) { k ->
                    Box(Modifier.size(width = if (k == stepIdx) 28.dp else 10.dp, height = 10.dp).clip(CircleShape).background(if (k <= stepIdx) pal.moss else pal.cardBorder))
                }
            }
            AnimatedContent(stepIdx, label = "step") { idx ->
                val s = STEPS[idx]
                EcoCard(Modifier.fillMaxWidth().widthIn(max = 480.dp)) {
                    Text(s.title, style = MaterialTheme.typography.titleLarge, color = pal.moss)
                    Text(s.body, style = MaterialTheme.typography.bodyLarge, color = pal.text)
                }
            }
            Spacer(Modifier.height(14.dp))
            Canvas(
                Modifier.fillMaxWidth(0.82f).widthIn(max = 380.dp).aspectRatio(1f).pointerInput(stepIdx) {
                    detectTapGestures { p ->
                        val cs = size.width / 4f
                        val i = (p.y / cs).toInt().coerceIn(0, 3) * 4 + (p.x / cs).toInt().coerceIn(0, 3)
                        if (i in STEPS[stepIdx].blanks) { selected = i; sound.play(Sfx.TAP, 0.6f) }
                    }
                }
            ) {
                val t = clock.value
                val cs = size.width / 4f
                drawRoundRect(pal.frame, Offset(-8f, -8f), Size(size.width + 16f, size.height + 16f), CornerRadius(20f))
                for (i in 0 until 16) {
                    val x = (i % 4) * cs; val y = (i / 4) * cs
                    val box = (i / 8) * 2 + (i % 4) / 2
                    drawRect(if (box % 3 == 0) pal.tileA else pal.tileB, Offset(x, y), Size(cs, cs))
                    if (i !in step.blanks) drawRect(pal.tileGiven.copy(alpha = 0.5f), Offset(x, y), Size(cs, cs))
                }
                if (selected >= 0 && !complete) {
                    val x = (selected % 4) * cs; val y = (selected / 4) * cs
                    val p = 0.5f + 0.5f * sin(t * 5f)
                    drawRect(pal.selected.copy(alpha = 0.6f + 0.3f * p), Offset(x, y), Size(cs, cs))
                    drawRoundRect(pal.gold, Offset(x + 4f, y + 4f), Size(cs - 8f, cs - 8f), CornerRadius(16f), style = Stroke(5f + 3f * p))
                }
                val age = t - alertTime
                if (age < 1.6f) {
                    val fade = if (age > 1.1f) 1f - (age - 1.1f) / 0.5f else 1f
                    for (c in alertCells + alertFrom) {
                        val x = (c % 4) * cs; val y = (c / 4) * cs
                        drawRect(pal.danger.copy(alpha = (0.2f + 0.2f * sin(age * 18f)) * fade), Offset(x, y), Size(cs, cs))
                        drawRoundRect(pal.danger.copy(alpha = fade), Offset(x + 4f, y + 4f), Size(cs - 8f, cs - 8f), CornerRadius(14f), style = Stroke(6f))
                    }
                    if (alerted) for (o in alertCells) {
                        val a = Offset((alertFrom % 4 + 0.5f) * cs, (alertFrom / 4 + 0.5f) * cs)
                        val b = Offset((o % 4 + 0.5f) * cs, (o / 4 + 0.5f) * cs)
                        val mid = (a + b) / 2f
                        val dir = (b - a) / cs
                        val perp = Offset(-dir.y, dir.x)
                        for (k in -1..1) {
                            val g = min(1f, max(0f, (age - (k + 1) * 0.06f) / 0.18f))
                            val from = mid + perp * (k * cs * 0.16f) - dir * (cs * 0.38f) - perp * (cs * 0.12f)
                            val to = mid + perp * (k * cs * 0.16f) + dir * (cs * 0.38f) + perp * (cs * 0.12f)
                            drawLine(pal.danger.copy(alpha = fade), from, from + (to - from) * g, 9f, StrokeCap.Round)
                        }
                    }
                }
                for (k in 1 until 4) {
                    val w = if (k == 2) 6f else 2f
                    val col = if (k == 2) pal.lineThick else pal.lineThin
                    drawLine(col, Offset(k * cs, 0f), Offset(k * cs, size.height), w)
                    drawLine(col, Offset(0f, k * cs), Offset(size.width, k * cs), w)
                }
                for (i in 0 until 16) {
                    val v = values[i]
                    if (v == 0) continue
                    val pa = t - placedAt[i]
                    val sc = if (pa in 0f..1.2f) 1f - 0.65f * exp(-pa * 7f) * kotlin.math.cos(pa * 22f) else 1f
                    with(SpeciesArt) { drawSpecies(Species.ofValue(v)!!, Offset((i % 4 + 0.5f) * cs, (i / 4 + 0.5f) * cs), cs * 0.8f * sc, t, 1f, i) }
                }
                if (complete) {
                    for (i in 0 until 16) {
                        val c = Offset((i % 4 + 0.5f) * cs, (i / 4 + 0.5f) * cs)
                        val a = 0.18f + 0.1f * sin(t * 2f + i)
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B0).copy(alpha = a), Color.Transparent), c, cs * 0.7f), cs * 0.7f, c)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            message?.let { (m, bad) ->
                Text(
                    m, color = if (bad) pal.danger else pal.moss, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(max = 480.dp).padding(horizontal = 8.dp),
                )
                Spacer(Modifier.height(10.dp))
            }
            if (!complete) {
                Row(Modifier.widthIn(max = 380.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (s in PICKS) {
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(pal.card)
                                .border(1.dp, pal.cardBorder, RoundedCornerShape(14.dp)).clickable { place(s.value) }.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                                with(SpeciesArt) { drawSpecies(s, center, size.minDimension, clock.value) }
                            }
                            Text(s.shortName, style = MaterialTheme.typography.bodyMedium, color = pal.text)
                        }
                    }
                }
            } else {
                EcoButton(
                    if (stepIdx == STEPS.lastIndex) "Start playing" else "Next",
                    Modifier.fillMaxWidth(0.7f),
                ) { if (stepIdx == STEPS.lastIndex) onFinish() else stepIdx++ }
            }
        }
    }
}
