package com.maximasoft.ecosystemsudoku.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maximasoft.ecosystemsudoku.data.ProgressSnapshot
import com.maximasoft.ecosystemsudoku.data.formatTime
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.EcoBackground
import com.maximasoft.ecosystemsudoku.ui.EcoCard
import com.maximasoft.ecosystemsudoku.ui.ScreenHeader
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.rememberClock
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco

@Composable
fun StatsScreen(progress: ProgressSnapshot?, onBack: () -> Unit) {
    val pal = LocalEco.current
    val p = progress
    EcoBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            ScreenHeader("Statistics", onBack)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val w = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                Row(w, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Played", "${p?.played ?: 0}", Modifier.weight(1f))
                    StatTile("Won", "${p?.won ?: 0}", Modifier.weight(1f))
                    StatTile("Win rate", "${p?.winRate ?: 0}%", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(w, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Win streak", "${p?.currentStreak ?: 0}", Modifier.weight(1f))
                    StatTile("Best streak", "${p?.bestStreak ?: 0}", Modifier.weight(1f))
                    StatTile("Daily streak", "${p?.dailyStreak ?: 0}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                EcoCard(w) {
                    Text("Total score", color = pal.textSoft)
                    Text("${p?.totalScore ?: 0}", style = MaterialTheme.typography.headlineMedium, color = pal.gold)
                }
                Spacer(Modifier.height(14.dp))
                val icons = listOf(Species.CLOVER, Species.RABBIT, Species.FOX, Species.EAGLE)
                val clock = rememberClock()
                for (tier in p?.tiers ?: emptyList()) {
                    EcoCard(w) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(44.dp)) {
                                with(SpeciesArt) { drawSpecies(icons[tier.difficulty.ordinal], center, size.minDimension, clock.value) }
                            }
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text("${tier.difficulty.label} · ${tier.difficulty.subtitle}", style = MaterialTheme.typography.titleMedium, color = pal.text, fontWeight = FontWeight.Bold)
                                Text("${tier.won} of ${tier.played} won", color = pal.textSoft, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text("${tier.winRate}%", color = pal.moss, style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(8.dp))
                        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                            drawRoundRect(pal.tileB, Offset.Zero, size, CornerRadius(8f))
                            drawRoundRect(pal.moss, Offset.Zero, Size(size.width * tier.winRate / 100f, size.height), CornerRadius(8f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Mini("Best time", tier.bestSeconds?.let { formatTime(it) } ?: "—", Modifier.weight(1f))
                            Mini("Average", tier.avgSeconds?.let { formatTime(it) } ?: "—", Modifier.weight(1f))
                            Mini("Best score", tier.bestScore?.toString() ?: "—", Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    "Daily Biome games count toward streaks and totals; the tier cards show regular puzzles.",
                    color = pal.textSoft, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = w.padding(bottom = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    val pal = LocalEco.current
    EcoCard(modifier, padding = 12.dp) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = pal.text, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = pal.textSoft, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Mini(label: String, value: String, modifier: Modifier) {
    val pal = LocalEco.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = pal.text, fontWeight = FontWeight.Bold)
        Text(label, color = pal.textSoft, style = MaterialTheme.typography.bodyMedium)
    }
}
