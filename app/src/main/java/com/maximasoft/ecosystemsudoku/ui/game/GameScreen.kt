package com.maximasoft.ecosystemsudoku.ui.game

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.maximasoft.ecosystemsudoku.EcoApp
import com.maximasoft.ecosystemsudoku.ads.BannerAd
import com.maximasoft.ecosystemsudoku.audio.Sfx
import com.maximasoft.ecosystemsudoku.data.Days
import com.maximasoft.ecosystemsudoku.data.formatTime
import com.maximasoft.ecosystemsudoku.game.GameState
import com.maximasoft.ecosystemsudoku.game.Hint
import com.maximasoft.ecosystemsudoku.game.ScoreBreakdown
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.EcoBackground
import com.maximasoft.ecosystemsudoku.ui.EcoButton
import com.maximasoft.ecosystemsudoku.ui.EcoCard
import com.maximasoft.ecosystemsudoku.ui.FoodChainSheet
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.rememberClock
import com.maximasoft.ecosystemsudoku.ui.theme.LocalEco
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameScreen(vm: GameViewModel, onExit: () -> Unit, onSoundToggle: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val settings by vm.settings.collectAsState()
    val pal = LocalEco.current
    val activity = LocalActivity.current
    val context = LocalContext.current
    val app = context.applicationContext as EcoApp
    val haptic = LocalHapticFeedback.current
    val fx = remember { FxEngine() }
    var showChain by remember { mutableStateOf(false) }
    var showVictory by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { while (true) withFrameNanos { fx.frame(it) } }
    LifecycleResumeEffect(Unit) {
        vm.setRunning(true)
        onPauseOrDispose { vm.setRunning(false) }
    }
    // A fresh puzzle resets the effects
    LaunchedEffect(ui.state?.seed, ui.state?.daily) {
        fx.reset()
        showVictory = ui.state?.won == true
    }

    LaunchedEffect(vm) {
        vm.fx.collect { e ->
            val sound = app.sound
            when (e) {
                is FxEvent.Placed -> {
                    fx.placed(e.cell, e.value)
                    sound.play(Sfx.PLACE, rate = 0.9f + e.value * 0.03f)
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                is FxEvent.PredatorAlert -> {
                    fx.alert(e.cell, e.value, e.others, true, e.text)
                    sound.play(Sfx.ALERT)
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                is FxEvent.Duplicate -> {
                    fx.alert(e.cell, e.value, e.others, false, e.text)
                    sound.play(Sfx.DUPLICATE)
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                is FxEvent.UnitsCompleted -> {
                    fx.completed(e.units)
                    scope.launch { delay(120); sound.play(Sfx.LINE, rate = 1f + (e.units.size - 1) * 0.12f) }
                }
                is FxEvent.Noted -> { fx.noted(e.cell); sound.play(Sfx.NOTE) }
                is FxEvent.Erased -> sound.play(Sfx.ERASE)
                FxEvent.Undone -> sound.play(Sfx.UNDO)
                is FxEvent.HintShown -> { fx.hint(); sound.play(Sfx.HINT) }
                FxEvent.Victory -> {
                    fx.victory()
                    sound.play(Sfx.VICTORY)
                    if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    delay(1800)
                    showVictory = true
                }
                FxEvent.Tap -> sound.play(Sfx.TAP, 0.6f)
            }
        }
    }

    fun leave() {
        vm.closeGame()
        onExit()
    }

    BackHandler { if (showChain) showChain = false else leave() }

    EcoBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            val st = ui.state
            TopBar(ui, settings.sound, settings.showTimer, onBack = ::leave, onPause = vm::togglePause, onChain = { showChain = true }, onSound = onSoundToggle)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.weight(1f, fill = false).widthIn(max = 560.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        EcoBoard(ui, fx, pal, settings, onTap = vm::select, modifier = Modifier.fillMaxSize())
                        if (ui.paused && st != null && !st.won) PausedCover(onResume = vm::togglePause)
                        if (ui.generating || st == null) Generating()
                    }
                    Spacer(Modifier.height(8.dp))
                    if (st != null && !st.won) {
                        Palette(st, ui, onPick = vm::input)
                        Spacer(Modifier.height(8.dp))
                        Tools(
                            ui, st,
                            onUndo = vm::undo, onErase = vm::erase, onNotes = vm::toggleNotes,
                            onHintLong = vm::debugFillAllButOne,
                            onHint = {
                                if (!vm.hint()) {
                                    val act = activity ?: return@Tools
                                    app.ads.showRewarded(act, onReward = {
                                        vm.grantHints(3)
                                        Toast.makeText(context, "Nature's Whisper: +3 hints", Toast.LENGTH_SHORT).show()
                                    }, onUnavailable = {
                                        Toast.makeText(context, "No video available right now. Try again soon.", Toast.LENGTH_SHORT).show()
                                    })
                                }
                            },
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = ui.hint != null, modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(),
                ) {
                    ui.hint?.let { HintPanel(it, onPlant = vm::applyHint, onClose = vm::dismissHint) }
                }
            }
            BannerAd(app.ads)
        }
        val st = ui.state
        if (showVictory && st != null && st.won) {
            VictoryPanel(
                st, ui.score,
                onNext = {
                    val act = activity
                    val go = { showVictory = false; if (st.isDaily) leave() else vm.newGame(st.difficulty) }
                    if (act != null) app.ads.onNaturalBreak(act) { go() } else go()
                },
                onHome = {
                    val act = activity
                    if (act != null) app.ads.onNaturalBreak(act) { leave() } else leave()
                },
            )
        }
    }
    if (showChain) FoodChainSheet { showChain = false }
}

@Composable
private fun TopBar(ui: GameUi, sound: Boolean, showTimer: Boolean, onBack: () -> Unit, onPause: () -> Unit, onChain: () -> Unit, onSound: () -> Unit) {
    val pal = LocalEco.current
    val st = ui.state
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = pal.text) }
        Column(Modifier.weight(1f)) {
            val title = when {
                st == null -> "Growing…"
                st.isDaily -> "Daily Biome"
                else -> "${st.difficulty.label} · ${st.difficulty.subtitle}"
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = pal.text, maxLines = 1)
            if (st != null) {
                val sub = buildString {
                    if (st.isDaily) append(Days.pretty(st.daily)).append(" · ")
                    if (showTimer) append(formatTime((st.elapsedMs / 1000).toInt())).append(" · ")
                    append("Disturbances ${st.mistakes}")
                }
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = pal.textSoft, maxLines = 1)
            }
        }
        IconButton(onClick = onSound) {
            Icon(if (sound) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, if (sound) "Mute" else "Unmute", tint = pal.text)
        }
        IconButton(onClick = onChain) { Icon(Icons.Rounded.Hub, "Food Chain Wheel", tint = pal.moss) }
        IconButton(onClick = onPause, enabled = st != null && !st.won) {
            Icon(if (ui.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (ui.paused) "Resume" else "Pause", tint = pal.text)
        }
    }
}

@Composable
private fun Palette(st: GameState, ui: GameUi, onPick: (Int) -> Unit) {
    val pal = LocalEco.current
    val remaining = st.remaining()
    val clock = rememberClock()
    val selVal = if (ui.selected >= 0) st.values[ui.selected] else 0
    val notes = if (ui.selected >= 0) st.notes[ui.selected] else 0
    Row(Modifier.fillMaxWidth().widthIn(max = 560.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (s in Species.entries) {
            val left = remaining[s.ordinal]
            val done = left <= 0
            val active = if (ui.notesMode) notes and s.bit != 0 else selVal == s.value
            val src = remember { MutableInteractionSource() }
            var bump by remember { mutableStateOf(0) }
            val scale by animateFloatAsState(if (bump % 2 == 1) 1.12f else 1f, spring(0.35f, Spring.StiffnessMedium), label = "chip", finishedListener = { if (bump % 2 == 1) bump++ })
            Column(
                Modifier
                    .weight(1f)
                    .scale(scale)
                    .shadow(if (done) 0.dp else 3.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) pal.selected else pal.card)
                    .border(if (active) 2.dp else 1.dp, if (active) pal.gold else pal.cardBorder, RoundedCornerShape(12.dp))
                    .clickable(src, null, enabled = !done || ui.notesMode) { bump++; onPick(s.value) }
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(2.dp)) {
                    with(SpeciesArt) { drawSpecies(s, center, size.minDimension, clock.value, if (done && !ui.notesMode) 0.3f else 1f) }
                }
                Text(
                    if (done) "✓" else "$left", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = if (done) pal.moss else pal.textSoft,
                )
            }
        }
    }
}

@Composable
private fun Tools(ui: GameUi, st: GameState, onUndo: () -> Unit, onErase: () -> Unit, onNotes: () -> Unit, onHintLong: () -> Unit, onHint: () -> Unit) {
    val pal = LocalEco.current
    Row(Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        ToolButton(Icons.AutoMirrored.Rounded.Undo, "Undo", enabled = ui.canUndo, onClick = onUndo)
        ToolButton(Icons.Rounded.AutoFixHigh, "Erase", onClick = onErase)
        ToolButton(Icons.Rounded.Edit, "Notes", badge = if (ui.notesMode) "ON" else "OFF", active = ui.notesMode, onClick = onNotes)
        ToolButton(
            if (st.hintsLeft > 0) Icons.Rounded.Lightbulb else Icons.Rounded.OndemandVideo, "Whisper",
            badge = if (st.hintsLeft > 0) "${st.hintsLeft}" else "+3", badgeColor = pal.gold, onLongClick = onHintLong, onClick = onHint,
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector, label: String, enabled: Boolean = true, active: Boolean = false, badge: String? = null,
    badgeColor: Color = LocalEco.current.moss, onLongClick: (() -> Unit)? = null, onClick: () -> Unit,
) {
    val pal = LocalEco.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp)) {
        Box {
            Box(
                Modifier.size(52.dp).shadow(3.dp, CircleShape).clip(CircleShape)
                    .background(if (active) pal.moss else pal.card)
                    .border(1.dp, pal.cardBorder, CircleShape)
                    .combinedClickable(enabled = enabled, onLongClick = onLongClick, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, label, tint = (if (active) Color.White else pal.text).copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(26.dp))
            }
            if (badge != null) {
                Text(
                    badge, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp)
                        .clip(RoundedCornerShape(8.dp)).background(if (active) pal.gold else badgeColor).padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = pal.textSoft, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun HintPanel(h: Hint, onPlant: () -> Unit, onClose: () -> Unit) {
    val pal = LocalEco.current
    val clock = rememberClock()
    EcoCard(Modifier.fillMaxWidth().padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(54.dp)) {
                with(SpeciesArt) { drawSpecies(Species.ofValue(h.value)!!, center, size.minDimension, clock.value) }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Nature's Whisper", style = MaterialTheme.typography.bodyMedium, color = pal.gold, fontWeight = FontWeight.Bold)
                Text(h.title, style = MaterialTheme.typography.titleMedium, color = pal.text)
            }
        }
        Spacer(Modifier.height(6.dp))
        for (r in h.reasons) Text("• $r", style = MaterialTheme.typography.bodyMedium, color = pal.text, modifier = Modifier.padding(vertical = 1.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EcoButton("Got it", Modifier.weight(1f), color = pal.tileB, textColor = pal.text, onClick = onClose)
            EcoButton(if (h.kind == Hint.Kind.WRONG) "Fix it" else "Plant it", Modifier.weight(1f), onClick = onPlant)
        }
    }
}

@Composable
private fun PausedCover(onResume: () -> Unit) {
    val pal = LocalEco.current
    Box(
        Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(pal.bgBottom.copy(alpha = 0.97f)).clickable(onClick = onResume),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Resting in the shade", style = MaterialTheme.typography.headlineSmall, color = pal.text)
            Text("The timer is paused.", color = pal.textSoft)
            Spacer(Modifier.height(16.dp))
            EcoButton("Resume", icon = Icons.Rounded.PlayArrow, onClick = onResume)
        }
    }
}

@Composable
private fun Generating() {
    val pal = LocalEco.current
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(pal.bgTop.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = pal.moss)
            Spacer(Modifier.height(12.dp))
            Text("Growing your ecosystem…", color = pal.text, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun VictoryPanel(st: GameState, score: ScoreBreakdown?, onNext: () -> Unit, onHome: () -> Unit) {
    val pal = LocalEco.current
    val clock = rememberClock()
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible = true, enter = scaleIn(spring(0.55f, Spring.StiffnessLow)) + fadeIn()) {
            EcoCard(Modifier.padding(24.dp).widthIn(max = 420.dp), padding = 20.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    for (s in listOf(Species.SUN, Species.CLOVER, Species.RABBIT, Species.FOX, Species.EAGLE)) {
                        Canvas(Modifier.size(40.dp)) { with(SpeciesArt) { drawSpecies(s, center, size.minDimension, clock.value) } }
                    }
                }
                Text(
                    "Balanced Ecosystem!", style = MaterialTheme.typography.headlineMedium, color = pal.moss,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
                Text(
                    if (st.isDaily) "Daily Biome of ${Days.pretty(st.daily)} restored." else "${st.difficulty.label} biome restored in ${formatTime((st.elapsedMs / 1000).toInt())}.",
                    color = pal.textSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                if (score != null) {
                    ScoreRow("Base (${st.difficulty.label})", score.base, 0)
                    ScoreRow("Time · ${formatTime((st.elapsedMs / 1000).toInt())}", score.timeBonus, 1)
                    ScoreRow("Streak · ${score.streak} in a row", score.streakBonus, 2)
                    ScoreRow("Balance · ${st.mistakes} disturbances, ${st.hintsUsed} hints", score.balanceBonus, 3)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.cardBorder))
                    ScoreRow("Total", score.total, 4, big = true)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EcoButton("Home", Modifier.weight(1f), color = pal.tileB, textColor = pal.text, onClick = onHome)
                    EcoButton(if (st.isDaily) "Calendar" else "Next puzzle", Modifier.weight(1f), onClick = onNext)
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: Int, index: Int, big: Boolean = false) {
    val pal = LocalEco.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) {
        delay(250L + index * 280L)
        anim.animateTo(value.toFloat(), tween(700))
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = pal.text, style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium)
        Text(
            (if (big) "" else "+") + anim.value.toInt().toString(),
            color = if (big) pal.gold else pal.moss, fontWeight = FontWeight.Bold,
            style = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
        )
    }
}
