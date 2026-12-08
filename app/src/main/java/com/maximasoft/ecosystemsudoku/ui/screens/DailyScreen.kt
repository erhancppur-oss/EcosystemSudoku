package com.maximasoft.ecosystemsudoku.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maximasoft.ecosystemsudoku.data.Badge
import com.maximasoft.ecosystemsudoku.data.Days
import com.maximasoft.ecosystemsudoku.data.ProgressSnapshot
import com.maximasoft.ecosystemsudoku.ui.EcoBackground
import com.maximasoft.ecosystemsudoku.ui.EcoButton
import com.maximasoft.ecosystemsudoku.ui.EcoCard
import com.maximasoft.ecosystemsudoku.ui.ScreenHeader
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.rememberClock
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco
import java.util.Calendar

@Composable
fun DailyScreen(progress: ProgressSnapshot?, onBack: () -> Unit, onPlay: (Int) -> Unit) {
    val pal = LocalEco.current
    val today = Days.today()
    var month by remember { mutableIntStateOf(today / 100) } // yyyymm
    val done = progress?.dailyDates ?: emptySet()
    val todayDone = today in done
    EcoBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            ScreenHeader("Daily Biome", onBack)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EcoCard(Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = pal.amber, modifier = Modifier.size(34.dp))
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text("${progress?.dailyStreak ?: 0}-day streak", style = MaterialTheme.typography.titleLarge, color = pal.text)
                            Text("Best: ${progress?.bestDailyStreak ?: 0} days · ${done.size} biomes restored", color = pal.textSoft, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    EcoButton(
                        if (todayDone) "Today's biome is balanced ✓" else "Play today · ${Days.pretty(today)}",
                        Modifier.fillMaxWidth(), icon = if (todayDone) null else Icons.Rounded.PlayArrow,
                        enabled = !todayDone, sub = if (todayDone) "A new biome grows tomorrow" else "Forest difficulty · same puzzle for everyone",
                    ) { onPlay(today) }
                }
                Spacer(Modifier.height(14.dp))
                EcoCard(Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { month = prevMonth(month) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month", tint = pal.text) }
                        Text("${Days.monthName(month % 100)} ${month / 100}", Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, color = pal.text)
                        IconButton(onClick = { month = nextMonth(month) }, enabled = month < today / 100) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month", tint = pal.text.copy(alpha = if (month < today / 100) 1f else 0.3f))
                        }
                    }
                    MonthGrid(month, today, done)
                }
                Spacer(Modifier.height(14.dp))
                Text("Biome Badges", style = MaterialTheme.typography.headlineSmall, color = pal.text, modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp))
                Spacer(Modifier.height(8.dp))
                val badges = progress?.badges ?: emptyList()
                for (row in badges.chunked(2)) {
                    Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (b in row) BadgeCard(b, Modifier.weight(1f))
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun prevMonth(ym: Int) = if (ym % 100 == 1) (ym / 100 - 1) * 100 + 12 else ym - 1
private fun nextMonth(ym: Int) = if (ym % 100 == 12) (ym / 100 + 1) * 100 + 1 else ym + 1

@Composable
private fun MonthGrid(ym: Int, today: Int, done: Set<Int>) {
    val pal = LocalEco.current
    val clock = rememberClock()
    val first = Days.cal(ym * 100 + 1)
    val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday first
    val days = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    Row(Modifier.fillMaxWidth()) {
        for (d in listOf("M", "T", "W", "T", "F", "S", "S")) {
            Text(d, Modifier.weight(1f), textAlign = TextAlign.Center, color = pal.textSoft, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
    val cells = offset + days
    for (w in 0 until (cells + 6) / 7) {
        Row(Modifier.fillMaxWidth()) {
            for (k in 0 until 7) {
                val idx = w * 7 + k - offset + 1
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                    if (idx in 1..days) {
                        val date = ym * 100 + idx
                        val isDone = date in done
                        val isToday = date == today
                        Box(
                            Modifier.fillMaxSize().clip(CircleShape)
                                .background(if (isDone) pal.moss.copy(alpha = 0.18f) else Color.Transparent)
                                .border(if (isToday) 2.dp else 0.dp, if (isToday) pal.gold else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDone) {
                                Canvas(Modifier.fillMaxSize().padding(3.dp)) {
                                    with(SpeciesArt) {
                                        drawSpecies(com.maximasoft.ecosystemsudoku.game.Species.CLOVER, center, size.minDimension, clock.value, 1f, idx)
                                    }
                                }
                            } else {
                                Text("$idx", color = if (date > today) pal.textSoft.copy(alpha = 0.4f) else pal.text, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeCard(b: Badge, modifier: Modifier) {
    val pal = LocalEco.current
    val clock = rememberClock()
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (b.earned) pal.card else pal.tileB.copy(alpha = 0.6f))
            .border(if (b.earned) 2.dp else 1.dp, if (b.earned) pal.gold else pal.cardBorder, RoundedCornerShape(16.dp)).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(64.dp)) {
                val r = size.minDimension / 2
                // hexagon emblem
                val path = androidx.compose.ui.graphics.Path().apply {
                    for (i in 0 until 6) {
                        val a = Math.PI / 3 * i - Math.PI / 2
                        val x = center.x + (r * 0.95f * Math.cos(a)).toFloat()
                        val y = center.y + (r * 0.95f * Math.sin(a)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(path, if (b.earned) pal.gold else pal.cardBorder)
                drawCircle(if (b.earned) pal.tileA else pal.tileB, r * 0.7f, center)
                with(SpeciesArt) { drawSpecies(b.species, center, r * 1.2f, if (b.earned) clock.value else 0f, if (b.earned) 1f else 0.25f) }
            }
        }
        Text(b.name, style = MaterialTheme.typography.titleMedium, color = pal.text, textAlign = TextAlign.Center)
        Text(b.description, style = MaterialTheme.typography.bodyMedium, color = pal.textSoft, textAlign = TextAlign.Center, fontSize = 12.sp)
        Text(if (b.earned) "Earned" else b.progress, color = if (b.earned) pal.moss else pal.textSoft, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
