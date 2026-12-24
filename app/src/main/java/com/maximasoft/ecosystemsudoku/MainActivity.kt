package com.maximasoft.ecosystemsudoku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import com.maximasoft.ecosystemsudoku.data.ThemeMode
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.maximasoft.ecosystemsudoku.data.ProgressSnapshot
import com.maximasoft.ecosystemsudoku.data.Settings
import com.maximasoft.ecosystemsudoku.ui.game.GameScreen
import com.maximasoft.ecosystemsudoku.ui.game.GameViewModel
import com.maximasoft.ecosystemsudoku.ui.screens.DailyScreen
import com.maximasoft.ecosystemsudoku.ui.screens.HomeScreen
import com.maximasoft.ecosystemsudoku.ui.screens.SettingsScreen
import com.maximasoft.ecosystemsudoku.ui.screens.StatsScreen
import com.maximasoft.ecosystemsudoku.ui.screens.TutorialScreen
import com.maximasoft.ecosystemsudoku.ui.theme.EcoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class Screen { HOME, GAME, DAILY, STATS, SETTINGS, TUTORIAL }

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val app = application as EcoApp
        app.ads.gatherConsent(this)
        setContent {
            val settings by vm.settings.collectAsState()
            LaunchedEffect(settings.sound, settings.music) {
                app.sound.enabled = settings.sound
                app.music.enabled = settings.music
            }
            val systemDark = isSystemInDarkTheme()
            val night = when (settings.theme) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DAY -> false
                ThemeMode.NIGHT -> true
            }
            LaunchedEffect(night) {
                val t = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    if (night) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                    if (night) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                )
            }
            EcoTheme(settings.theme) { AppRoot(app, vm, settings) }
        }
    }

    override fun onResume() { super.onResume(); (application as EcoApp).music.visible = true }

    override fun onPause() { super.onPause(); (application as EcoApp).music.visible = false }
}

@Composable
private fun AppRoot(app: EcoApp, vm: GameViewModel, settings: Settings) {
    val scope = rememberCoroutineScope()
    val activity = LocalActivity.current
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var tutorialChecked by rememberSaveable { mutableStateOf(false) }
    var tutorialFrom by rememberSaveable { mutableStateOf(Screen.HOME) }
    val progress by remember { app.db.results().all().map { ProgressSnapshot.of(it) } }.collectAsState(null)
    val savedJson by app.settings.savedGame.collectAsState(null)
    val hasSaved = savedJson?.let { com.maximasoft.ecosystemsudoku.game.GameState.fromJson(it) }?.let { !it.won } ?: false

    // First launch: the 15-second playable tutorial.
    LaunchedEffect(Unit) {
        if (!tutorialChecked) {
            tutorialChecked = true
            val s = app.settings.settings.first()
            if (!s.tutorialDone) screen = Screen.TUTORIAL
        }
    }
    // A game screen with no game (process death) falls back to the menu.
    LaunchedEffect(screen) {
        if (screen == Screen.GAME && vm.ui.value.state == null && !vm.ui.value.generating) {
            vm.continueGame { ok -> if (!ok) screen = Screen.HOME }
        }
    }
    if (screen != Screen.HOME && screen != Screen.GAME) BackHandler { screen = Screen.HOME }

    fun update(f: (Settings) -> Settings) = scope.launch { app.settings.update(f) }

    AnimatedContent(screen, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) }, label = "nav") { s ->
        when (s) {
            Screen.HOME -> HomeScreen(
                hasSaved = hasSaved, progress = progress, ads = app.ads,
                onContinue = { vm.continueGame { ok -> if (ok) screen = Screen.GAME } },
                onNew = { d -> vm.newGame(d); screen = Screen.GAME },
                onDaily = { screen = Screen.DAILY },
                onStats = { screen = Screen.STATS },
                onSettings = { screen = Screen.SETTINGS },
                onTutorial = { tutorialFrom = Screen.HOME; screen = Screen.TUTORIAL },
            )
            Screen.GAME -> GameScreen(
                vm,
                onExit = { screen = if (vm.lastWasDaily) Screen.DAILY else Screen.HOME },
                onSoundToggle = { update { it.copy(sound = !it.sound) } },
            )
            Screen.DAILY -> DailyScreen(progress, onBack = { screen = Screen.HOME }, onPlay = { day -> vm.startDaily(day); screen = Screen.GAME })
            Screen.STATS -> StatsScreen(progress, onBack = { screen = Screen.HOME })
            Screen.SETTINGS -> SettingsScreen(
                settings, app.ads.privacyOptionsRequired, onChange = { f -> update(f) },
                onTutorial = { tutorialFrom = Screen.SETTINGS; screen = Screen.TUTORIAL },
                onPrivacy = { activity?.let { app.ads.showPrivacyOptions(it) } },
                onBack = { screen = Screen.HOME },
            )
            Screen.TUTORIAL -> TutorialScreen(app.sound, settings.haptics) {
                update { it.copy(tutorialDone = true) }
                screen = tutorialFrom
            }
        }
    }
}
