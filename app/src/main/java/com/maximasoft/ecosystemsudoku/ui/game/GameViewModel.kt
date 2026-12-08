package com.maximasoft.ecosystemsudoku.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.maximasoft.ecosystemsudoku.EcoApp
import com.maximasoft.ecosystemsudoku.data.GameResult
import com.maximasoft.ecosystemsudoku.data.Settings
import com.maximasoft.ecosystemsudoku.game.Conflict
import com.maximasoft.ecosystemsudoku.game.Difficulty
import com.maximasoft.ecosystemsudoku.game.Ecosystem
import com.maximasoft.ecosystemsudoku.game.GameState
import com.maximasoft.ecosystemsudoku.game.Generator
import com.maximasoft.ecosystemsudoku.game.Grid
import com.maximasoft.ecosystemsudoku.game.Hint
import com.maximasoft.ecosystemsudoku.game.Hints
import com.maximasoft.ecosystemsudoku.game.ScoreBreakdown
import com.maximasoft.ecosystemsudoku.game.conflictsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-shot effects for the board renderer, sounds and haptics. */
sealed interface FxEvent {
    data class Placed(val cell: Int, val value: Int) : FxEvent
    data class PredatorAlert(val cell: Int, val value: Int, val others: List<Int>, val text: String) : FxEvent
    data class Duplicate(val cell: Int, val value: Int, val others: List<Int>, val text: String) : FxEvent
    data class UnitsCompleted(val units: List<Int>) : FxEvent
    data class Noted(val cell: Int) : FxEvent
    data class Erased(val cell: Int) : FxEvent
    data object Undone : FxEvent
    data class HintShown(val cell: Int) : FxEvent
    data object Victory : FxEvent
    data object Tap : FxEvent
}

data class GameUi(
    val state: GameState? = null,
    val selected: Int = -1,
    val notesMode: Boolean = false,
    val hint: Hint? = null,
    val generating: Boolean = false,
    val paused: Boolean = false,
    val score: ScoreBreakdown? = null,
    val canUndo: Boolean = false,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val eco = app as EcoApp
    private val store = eco.settings
    private val dao = eco.db.results()

    val settings: StateFlow<Settings> = store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val _ui = MutableStateFlow(GameUi())
    val ui: StateFlow<GameUi> = _ui.asStateFlow()

    private val _fx = MutableSharedFlow<FxEvent>(extraBufferCapacity = 32)
    val fx: SharedFlow<FxEvent> = _fx.asSharedFlow()

    private val undo = ArrayDeque<Pair<IntArray, IntArray>>()
    private var running = false
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val s = _ui.value
                val st = s.state
                if (running && st != null && !st.won && !s.paused && !s.generating) {
                    _ui.value = s.copy(state = st.copy(elapsedMs = st.elapsedMs + 1000))
                    if ((st.elapsedMs / 1000) % 10 == 0L) scheduleSave()
                }
            }
        }
    }

    /** Lifecycle: the timer only runs while the game screen is resumed. */
    fun setRunning(r: Boolean) {
        running = r
        if (!r) saveNow()
    }

    // ------------------------------------------------------------------ starting games

    fun newGame(d: Difficulty) = start(daily = 0) { Generator.generate(d, System.nanoTime() xor (d.ordinal.toLong() shl 40)) }

    fun startDaily(day: Int) {
        _ui.value = GameUi(generating = true)
        viewModelScope.launch {
            val saved = store.savedOnce(true)?.let { GameState.fromJson(it) }
            if (saved != null && saved.daily == day && !saved.won) {
                open(saved)
            } else {
                start(day) { Generator.generate(Generator.DAILY_DIFFICULTY, Generator.dailySeed(day)) }
            }
        }
    }

    /** Resume the saved regular game. Returns false if there is none. */
    fun continueGame(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = store.savedOnce(false)?.let { GameState.fromJson(it) }
            if (saved != null && !saved.won) { open(saved); onResult(true) } else onResult(false)
        }
    }

    private fun open(s: GameState) {
        undo.clear()
        _ui.value = GameUi(state = s, selected = -1)
    }

    private fun start(daily: Int, make: () -> com.maximasoft.ecosystemsudoku.game.Puzzle) {
        _ui.value = GameUi(generating = true)
        viewModelScope.launch {
            abandonIfInProgress(daily != 0)
            undo.clear()
            val p = withContext(Dispatchers.Default) { make() }
            val s = GameState.new(p, daily)
            _ui.value = GameUi(state = s)
            store.saveGame(daily != 0, s.toJson())
        }
    }

    /** A regular game with real progress that gets replaced counts as a loss (for win rate). */
    private suspend fun abandonIfInProgress(daily: Boolean) {
        if (daily) return
        val saved = store.savedOnce(false)?.let { GameState.fromJson(it) } ?: return
        if (saved.won) return
        val progress = saved.values.indices.count { saved.givens[it] == 0 && saved.values[it] != 0 }
        if (progress >= 3) {
            dao.insert(
                GameResult(
                    finishedAt = System.currentTimeMillis(), difficulty = saved.difficulty.name, won = false,
                    seconds = (saved.elapsedMs / 1000).toInt(), mistakes = saved.mistakes, hints = saved.hintsUsed,
                    score = 0, daily = 0,
                )
            )
        }
        store.saveGame(false, null)
    }

    suspend fun hasSavedGame(): Boolean =
        store.savedOnce(false)?.let { GameState.fromJson(it) }?.let { !it.won } ?: false

    // ------------------------------------------------------------------ input

    fun select(cell: Int) {
        val s = _ui.value
        if (s.state == null || s.state.won) return
        _ui.value = s.copy(selected = if (s.selected == cell) -1 else cell, hint = if (s.hint?.cell == cell) s.hint else null)
        _fx.tryEmit(FxEvent.Tap)
    }

    fun toggleNotes() = _ui.update { it.copy(notesMode = !it.notesMode) }

    fun togglePause() = _ui.update { it.copy(paused = !it.paused) }

    fun dismissHint() = _ui.update { it.copy(hint = null) }

    private fun pushUndo(st: GameState) {
        undo.addLast(st.values to st.notes)
        if (undo.size > 300) undo.removeFirst()
    }

    fun input(value: Int) {
        val ui = _ui.value
        val st = ui.state ?: return
        val cell = ui.selected
        if (st.won || ui.paused || cell < 0 || st.givens[cell] != 0) return

        if (ui.notesMode) {
            if (st.values[cell] != 0) return
            pushUndo(st)
            val notes = st.notes.copyOf()
            notes[cell] = notes[cell] xor (1 shl (value - 1))
            commit(st.copy(notes = notes))
            _fx.tryEmit(FxEvent.Noted(cell))
            return
        }
        if (st.values[cell] == value) { erase(); return }
        place(st, cell, value)
    }

    private fun place(st: GameState, cell: Int, value: Int) {
        val probe = st.values.copyOf().also { it[cell] = 0 }
        val conflicts = conflictsFor(probe, cell, value)
        if (conflicts.isNotEmpty()) {
            val pred = conflicts.filterIsInstance<Conflict.Predator>()
            commit(st.copy(mistakes = st.mistakes + 1))
            if (pred.isNotEmpty()) {
                val o = pred.first()
                _fx.tryEmit(FxEvent.PredatorAlert(cell, value, pred.map { it.cell }, Ecosystem.describe(value, o.other)))
            } else {
                val d = conflicts.filterIsInstance<Conflict.Duplicate>()
                _fx.tryEmit(FxEvent.Duplicate(cell, value, d.map { it.cell }, "Already in this ${d.first().unit}"))
            }
            return
        }
        pushUndo(st)
        val values = st.values.copyOf().also { it[cell] = value }
        val notes = st.notes.copyOf().also { it[cell] = 0 }
        if (settings.value.autoRemoveNotes) {
            val bit = (1 shl (value - 1)).inv()
            for (p in Grid.PEERS[cell]) notes[p] = notes[p] and bit
            val clash = Ecosystem.conflict[value - 1].inv()
            for (n in Grid.NEI[cell]) notes[n] = notes[n] and clash
        }
        val completed = (0 until 27).filter { u -> cell in Grid.UNITS[u] && Grid.UNITS[u].all { values[it] != 0 } }
        val won = values.none { it == 0 }
        val next = st.copy(values = values, notes = notes, won = won)
        _ui.update { it.copy(hint = if (it.hint?.cell == cell) null else it.hint) }
        commit(next)
        _fx.tryEmit(FxEvent.Placed(cell, value))
        if (completed.isNotEmpty()) _fx.tryEmit(FxEvent.UnitsCompleted(completed))
        if (won) onWin(next)
    }

    fun erase() {
        val ui = _ui.value
        val st = ui.state ?: return
        val cell = ui.selected
        if (st.won || cell < 0 || st.givens[cell] != 0) return
        if (st.values[cell] == 0 && st.notes[cell] == 0) return
        pushUndo(st)
        commit(st.copy(values = st.values.copyOf().also { it[cell] = 0 }, notes = st.notes.copyOf().also { it[cell] = 0 }))
        _fx.tryEmit(FxEvent.Erased(cell))
    }

    fun undo() {
        val st = _ui.value.state ?: return
        if (st.won) return
        val (v, n) = undo.removeLastOrNull() ?: return
        commit(st.copy(values = v, notes = n))
        _fx.tryEmit(FxEvent.Undone)
    }

    // ------------------------------------------------------------------ hints

    fun hint(): Boolean {
        val ui = _ui.value
        val st = ui.state ?: return true
        if (st.won) return true
        if (st.hintsLeft <= 0) return false
        val h = Hints.find(st.values, st.solution, st.givens)
        _ui.update { it.copy(hint = h, selected = h.cell, notesMode = false) }
        commit(st.copy(hintsLeft = st.hintsLeft - 1, hintsUsed = st.hintsUsed + 1))
        _fx.tryEmit(FxEvent.HintShown(h.cell))
        return true
    }

    /** Debug builds only: fill every empty tile but one from the solution (testing the victory). */
    fun debugFillAllButOne() {
        if (!com.maximasoft.ecosystemsudoku.BuildConfig.DEBUG) return
        val st = _ui.value.state ?: return
        val empty = st.values.indices.filter { st.values[it] == 0 }
        if (empty.size < 2) return
        val values = st.values.copyOf()
        for (i in empty.drop(1)) values[i] = st.solution[i]
        commit(st.copy(values = values, notes = IntArray(Grid.CELLS)))
        _ui.update { it.copy(selected = empty.first()) }
    }

    fun grantHints(n: Int) {
        val st = _ui.value.state ?: return
        commit(st.copy(hintsLeft = st.hintsLeft + n))
    }

    /** "Plant it": put the hinted species on the board. */
    fun applyHint() {
        val ui = _ui.value
        val h = ui.hint ?: return
        val st = ui.state ?: return
        _ui.update { it.copy(hint = null, selected = h.cell, notesMode = false) }
        if (st.values[h.cell] != 0 && st.values[h.cell] != h.value) {
            pushUndo(st)
            val cleared = st.copy(values = st.values.copyOf().also { it[h.cell] = 0 })
            commit(cleared)
            place(cleared, h.cell, h.value)
        } else if (st.values[h.cell] == 0) {
            place(st, h.cell, h.value)
        }
    }

    // ------------------------------------------------------------------ win & persistence

    private fun onWin(st: GameState) {
        viewModelScope.launch {
            val history = dao.allOnce()
            var streak = 1
            for (r in history.asReversed()) if (r.won) streak++ else break
            val score = ScoreBreakdown.of(st, streak)
            dao.insert(
                GameResult(
                    finishedAt = System.currentTimeMillis(), difficulty = st.difficulty.name, won = true,
                    seconds = (st.elapsedMs / 1000).toInt(), mistakes = st.mistakes, hints = st.hintsUsed,
                    score = score.total, daily = st.daily,
                )
            )
            store.saveGame(st.isDaily, null)
            _ui.update { it.copy(score = score, selected = -1, hint = null) }
            _fx.tryEmit(FxEvent.Victory)
        }
    }

    private fun commit(s: GameState) {
        _ui.update { it.copy(state = s, canUndo = undo.isNotEmpty()) }
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            saveNow()
        }
    }

    private fun saveNow() {
        val st = _ui.value.state ?: return
        if (st.won) return
        eco.appScope.launch { store.saveGame(st.isDaily, st.toJson()) }
    }

    /** Whether the game being closed was a Daily Biome (so "back" returns to the calendar). */
    var lastWasDaily = false
        private set

    fun closeGame() {
        lastWasDaily = _ui.value.state?.isDaily == true
        saveNow()
        _ui.value = GameUi()
        undo.clear()
    }
}
