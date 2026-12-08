package com.maximasoft.ecosystemsudoku.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maximasoft.ecosystemsudoku.ads.AdsManager
import com.maximasoft.ecosystemsudoku.ads.BannerAd
import com.maximasoft.ecosystemsudoku.data.ProgressSnapshot
import com.maximasoft.ecosystemsudoku.game.Difficulty
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.EcoBackground
import com.maximasoft.ecosystemsudoku.ui.EcoButton
import com.maximasoft.ecosystemsudoku.ui.FoodChainSheet
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.rememberClock
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    hasSaved: Boolean,
    progress: ProgressSnapshot?,
    ads: AdsManager,
    onContinue: () -> Unit,
    onNew: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onTutorial: () -> Unit,
) {
    val pal = LocalEco.current
    var picker by remember { mutableStateOf(false) }
    var chain by remember { mutableStateOf(false) }
    EcoBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(12.dp))
                Logo()
                Text("EcoSystem Sudoku", style = MaterialTheme.typography.displaySmall, color = pal.text, textAlign = TextAlign.Center)
                Text("Balance nine species. Keep predators away from their prey.", color = pal.textSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(22.dp))
                val w = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                if (hasSaved) {
                    EcoButton("Continue", w, sub = "Return to your biome", icon = Icons.Rounded.PlayArrow, onClick = onContinue)
                    Spacer(Modifier.height(12.dp))
                }
                EcoButton("New Puzzle", w, sub = "Sprout · Forest · Apex · Gaia", icon = Icons.Rounded.Spa, color = if (hasSaved) pal.frame else pal.moss) { picker = true }
                Spacer(Modifier.height(12.dp))
                val streak = progress?.dailyStreak ?: 0
                EcoButton(
                    "Daily Biome Challenge", w,
                    sub = if (streak > 0) "Streak: $streak day${if (streak == 1) "" else "s"} · keep it alive" else "A new seeded puzzle every day",
                    icon = Icons.Rounded.CalendarMonth, color = pal.gold, textColor = androidx.compose.ui.graphics.Color(0xFF2A1C00), onClick = onDaily,
                )
                Spacer(Modifier.height(18.dp))
                Row(w, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallTile("Food Chain", Icons.Rounded.Hub, Modifier.weight(1f)) { chain = true }
                    SmallTile("Stats", Icons.Rounded.BarChart, Modifier.weight(1f), onStats)
                    SmallTile("Tutorial", Icons.Rounded.School, Modifier.weight(1f), onTutorial)
                    SmallTile("Settings", Icons.Rounded.Settings, Modifier.weight(1f), onSettings)
                }
                Spacer(Modifier.height(20.dp))
            }
            BannerAd(ads)
        }
    }
    if (picker) {
        ModalBottomSheet(onDismissRequest = { picker = false }, sheetState = rememberModalBottomSheetState(true), containerColor = pal.card) {
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text("Choose a biome", style = MaterialTheme.typography.headlineSmall, color = pal.text)
                if (hasSaved) Text("Your unfinished puzzle will be left behind.", color = pal.danger, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                val icons = listOf(Species.CLOVER, Species.RABBIT, Species.FOX, Species.EAGLE)
                for (d in Difficulty.entries) {
                    DifficultyRow(d, icons[d.ordinal], progress) { picker = false; onNew(d) }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
    if (chain) FoodChainSheet { chain = false }
}

@Composable
private fun DifficultyRow(d: Difficulty, s: Species, progress: ProgressSnapshot?, onClick: () -> Unit) {
    val pal = LocalEco.current
    val clock = rememberClock()
    val tier = progress?.tiers?.getOrNull(d.ordinal)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(pal.tileA)
            .border(1.dp, pal.cardBorder, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(48.dp)) { with(SpeciesArt) { drawSpecies(s, center, size.minDimension, clock.value) } }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${d.label}  ·  ${d.subtitle}", style = MaterialTheme.typography.titleMedium, color = pal.text, fontWeight = FontWeight.Bold)
            Text(d.blurb, style = MaterialTheme.typography.bodyMedium, color = pal.textSoft)
        }
        if (tier != null && tier.won > 0) Text("${tier.won} ✓", color = pal.moss, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SmallTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val pal = LocalEco.current
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(pal.card).border(1.dp, pal.cardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.material3.Icon(icon, null, tint = pal.moss, modifier = Modifier.size(26.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = pal.text, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** Animated logo: the nine species orbiting a 3x3 parchment board. */
@Composable
private fun Logo() {
    val pal = LocalEco.current
    val clock = rememberClock()
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock.value
            val c = center
            val board = size.minDimension * 0.36f
            drawRoundRect(pal.frame, Offset(c.x - board / 2 - 6f, c.y - board / 2 - 6f), androidx.compose.ui.geometry.Size(board + 12f, board + 12f), androidx.compose.ui.geometry.CornerRadius(18f))
            val cell = board / 3f
            for (k in 0 until 9) {
                val x = c.x - board / 2 + (k % 3) * cell
                val y = c.y - board / 2 + (k / 3) * cell
                drawRect(if ((k % 2) == 0) pal.tileA else pal.tileB, Offset(x, y), androidx.compose.ui.geometry.Size(cell, cell))
            }
            for (k in 1..2) {
                drawLine(pal.lineThick, Offset(c.x - board / 2 + k * cell, c.y - board / 2), Offset(c.x - board / 2 + k * cell, c.y + board / 2), 2.5f)
                drawLine(pal.lineThick, Offset(c.x - board / 2, c.y - board / 2 + k * cell), Offset(c.x + board / 2, c.y - board / 2 + k * cell), 2.5f)
            }
            with(SpeciesArt) {
                drawSpecies(Species.CLOVER, Offset(c.x, c.y), cell * 0.9f, t)
                val r = size.minDimension * 0.4f
                for (i in 0 until 8) {
                    val s = listOf(Species.SUN, Species.BERRY, Species.CATERPILLAR, Species.RABBIT, Species.FROG, Species.SNAKE, Species.FOX, Species.EAGLE)[i]
                    val a = t * 0.25f + i * 2 * PI.toFloat() / 8
                    val p = Offset(c.x + cos(a) * r, c.y + sin(a) * r * 0.92f)
                    drawSpecies(s, p, size.minDimension * 0.17f, t, 1f, i)
                }
            }
        }
    }
}
