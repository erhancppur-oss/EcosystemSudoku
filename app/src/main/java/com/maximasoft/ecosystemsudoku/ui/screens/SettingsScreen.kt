package com.maximasoft.ecosystemsudoku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maximasoft.ecosystemsudoku.BuildConfig
import com.maximasoft.ecosystemsudoku.data.Settings
import com.maximasoft.ecosystemsudoku.data.ThemeMode
import com.maximasoft.ecosystemsudoku.ui.EcoBackground
import com.maximasoft.ecosystemsudoku.ui.EcoButton
import com.maximasoft.ecosystemsudoku.ui.EcoCard
import com.maximasoft.ecosystemsudoku.ui.RemoveAdsButton
import com.maximasoft.ecosystemsudoku.ui.ScreenHeader
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco

@Composable
fun SettingsScreen(
    s: Settings,
    privacyRequired: Boolean,
    onChange: ((Settings) -> Settings) -> Unit,
    onTutorial: () -> Unit,
    onPrivacy: () -> Unit,
    onBack: () -> Unit,
) {
    val pal = LocalEco.current
    EcoBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            ScreenHeader("Settings", onBack)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val w = Modifier.fillMaxWidth().widthIn(max = 520.dp)
                EcoCard(w) {
                    Text("Theme", style = MaterialTheme.typography.titleLarge, color = pal.text)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (m in ThemeMode.entries) {
                            val on = s.theme == m
                            Text(
                                m.label, textAlign = TextAlign.Center, color = if (on) pal.text else pal.textSoft,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (on) pal.selected else pal.tileB)
                                    .border(if (on) 2.dp else 1.dp, if (on) pal.gold else pal.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { onChange { it.copy(theme = m) } }.padding(vertical = 10.dp, horizontal = 4.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                EcoCard(w) {
                    Toggle("Sound effects", "Wooden clicks, rustling leaves, animal calls", s.sound) { v -> onChange { it.copy(sound = v) } }
                    Toggle("Music", "A quiet kalimba tune with birdsong", s.music) { v -> onChange { it.copy(music = v) } }
                    Toggle("Vibration", "Haptic feedback on placements and Predator Alerts", s.haptics) { v -> onChange { it.copy(haptics = v) } }
                    Toggle("Auto-clear notes", "Placing a species removes it from notes in its row, column, biome and from clashing neighbors", s.autoRemoveNotes) { v -> onChange { it.copy(autoRemoveNotes = v) } }
                    Toggle("Highlight same species", "Show every tile with the selected species", s.highlightSame) { v -> onChange { it.copy(highlightSame = v) } }
                    Toggle("Show timer", "The clock keeps running in the background for scores", s.showTimer) { v -> onChange { it.copy(showTimer = v) } }
                }
                Spacer(Modifier.height(12.dp))
                RemoveAdsButton(w)
                Spacer(Modifier.height(10.dp))
                EcoButton("Replay the tutorial", w, onClick = onTutorial)
                if (privacyRequired) {
                    Spacer(Modifier.height(10.dp))
                    EcoButton("Privacy & ad choices", w, color = pal.frame, onClick = onPrivacy)
                }
                Spacer(Modifier.height(18.dp))
                Text("EcoSystem Sudoku ${BuildConfig.VERSION_NAME}", color = pal.textSoft)
                Text("Developed by Maximasoft", color = pal.textSoft, modifier = Modifier.padding(bottom = 24.dp))
            }
        }
    }
}

@Composable
private fun Toggle(title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val pal = LocalEco.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = pal.text)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = pal.textSoft)
        }
        Switch(value, onChange, colors = SwitchDefaults.colors(checkedTrackColor = pal.moss))
    }
}
