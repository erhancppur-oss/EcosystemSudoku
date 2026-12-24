package com.maximasoft.ecosystemsudoku.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "eco_settings")

enum class ThemeMode(val label: String) { SYSTEM("Follow system"), DAY("Sunlit Meadow"), NIGHT("Night Forest") }

data class Settings(
    val sound: Boolean = true,
    val music: Boolean = true,
    val haptics: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val tutorialDone: Boolean = false,
    val autoRemoveNotes: Boolean = true,
    val highlightSame: Boolean = true,
    val showTimer: Boolean = true,
)

/** Settings and the auto-saved game, in Jetpack DataStore. */
class SettingsStore(private val context: Context) {
    private object K {
        val SOUND = booleanPreferencesKey("sound")
        val MUSIC = booleanPreferencesKey("music")
        val HAPTICS = booleanPreferencesKey("haptics")
        val THEME = intPreferencesKey("theme")
        val TUTORIAL = booleanPreferencesKey("tutorial_done")
        val AUTO_NOTES = booleanPreferencesKey("auto_notes")
        val HIGHLIGHT = booleanPreferencesKey("highlight_same")
        val TIMER = booleanPreferencesKey("show_timer")
        val SAVED_GAME = stringPreferencesKey("saved_game")
        val SAVED_DAILY = stringPreferencesKey("saved_daily")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            sound = p[K.SOUND] ?: true,
            music = p[K.MUSIC] ?: true,
                haptics = p[K.HAPTICS] ?: true,
            theme = ThemeMode.entries.getOrElse(p[K.THEME] ?: 0) { ThemeMode.SYSTEM },
            tutorialDone = p[K.TUTORIAL] ?: false,
            autoRemoveNotes = p[K.AUTO_NOTES] ?: true,
            highlightSame = p[K.HIGHLIGHT] ?: true,
            showTimer = p[K.TIMER] ?: true,
        )
    }

    val savedGame: Flow<String?> = context.dataStore.data.map { it[K.SAVED_GAME] }
    val savedDaily: Flow<String?> = context.dataStore.data.map { it[K.SAVED_DAILY] }

    suspend fun savedOnce(daily: Boolean): String? = (if (daily) savedDaily else savedGame).first()

    suspend fun update(f: (Settings) -> Settings) {
        context.dataStore.edit { p ->
            val cur = Settings(
                sound = p[K.SOUND] ?: true,
                music = p[K.MUSIC] ?: true,
                haptics = p[K.HAPTICS] ?: true,
                theme = ThemeMode.entries.getOrElse(p[K.THEME] ?: 0) { ThemeMode.SYSTEM },
                tutorialDone = p[K.TUTORIAL] ?: false,
                autoRemoveNotes = p[K.AUTO_NOTES] ?: true,
                highlightSame = p[K.HIGHLIGHT] ?: true,
                showTimer = p[K.TIMER] ?: true,
            )
            val n = f(cur)
            p[K.SOUND] = n.sound
            p[K.MUSIC] = n.music
            p[K.HAPTICS] = n.haptics
            p[K.THEME] = n.theme.ordinal
            p[K.TUTORIAL] = n.tutorialDone
            p[K.AUTO_NOTES] = n.autoRemoveNotes
            p[K.HIGHLIGHT] = n.highlightSame
            p[K.TIMER] = n.showTimer
        }
    }

    suspend fun saveGame(daily: Boolean, json: String?) {
        val key = if (daily) K.SAVED_DAILY else K.SAVED_GAME
        context.dataStore.edit { p -> if (json == null) p.remove(key) else p[key] = json }
    }
}
