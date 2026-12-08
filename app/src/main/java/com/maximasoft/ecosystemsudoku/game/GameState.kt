package com.maximasoft.ecosystemsudoku.game

import org.json.JSONArray
import org.json.JSONObject

/** Immutable snapshot of a game in progress. Arrays are never mutated after construction. */
class GameState(
    val givens: IntArray,
    val solution: IntArray,
    val values: IntArray,
    /** Pencil notes per cell, 9-bit mask (bit k = species value k+1). */
    val notes: IntArray,
    val difficulty: Difficulty,
    val seed: Long,
    /** yyyymmdd for the Daily Biome Challenge, 0 for a regular game. */
    val daily: Int,
    val elapsedMs: Long,
    val mistakes: Int,
    val hintsUsed: Int,
    val hintsLeft: Int,
    val won: Boolean,
) {
    val isDaily get() = daily != 0
    val filled get() = values.count { it != 0 }

    fun copy(
        values: IntArray = this.values,
        notes: IntArray = this.notes,
        elapsedMs: Long = this.elapsedMs,
        mistakes: Int = this.mistakes,
        hintsUsed: Int = this.hintsUsed,
        hintsLeft: Int = this.hintsLeft,
        won: Boolean = this.won,
    ) = GameState(givens, solution, values, notes, difficulty, seed, daily, elapsedMs, mistakes, hintsUsed, hintsLeft, won)

    /** How many of each species are still missing (index 0 = value 1). */
    fun remaining(): IntArray {
        val r = IntArray(9) { 9 }
        for (v in values) if (v != 0) r[v - 1]--
        return r
    }

    fun toJson(): String = JSONObject().apply {
        put("v", 1)
        put("givens", JSONArray(givens.toList()))
        put("solution", JSONArray(solution.toList()))
        put("values", JSONArray(values.toList()))
        put("notes", JSONArray(notes.toList()))
        put("difficulty", difficulty.name)
        put("seed", seed)
        put("daily", daily)
        put("elapsed", elapsedMs)
        put("mistakes", mistakes)
        put("hintsUsed", hintsUsed)
        put("hintsLeft", hintsLeft)
        put("won", won)
    }.toString()

    companion object {
        const val FREE_HINTS = 3

        fun new(p: Puzzle, daily: Int = 0) = GameState(
            p.givens, p.solution, p.givens.copyOf(), IntArray(Grid.CELLS), p.difficulty, p.seed, daily,
            0L, 0, 0, FREE_HINTS, false,
        )

        private fun JSONArray.ints() = IntArray(length()) { getInt(it) }

        fun fromJson(s: String): GameState? = runCatching {
            val o = JSONObject(s)
            GameState(
                o.getJSONArray("givens").ints(),
                o.getJSONArray("solution").ints(),
                o.getJSONArray("values").ints(),
                o.getJSONArray("notes").ints(),
                Difficulty.valueOf(o.getString("difficulty")),
                o.getLong("seed"),
                o.getInt("daily"),
                o.getLong("elapsed"),
                o.getInt("mistakes"),
                o.getInt("hintsUsed"),
                o.getInt("hintsLeft"),
                o.getBoolean("won"),
            ).takeIf { it.values.size == Grid.CELLS && it.solution.size == Grid.CELLS }
        }.getOrNull()
    }
}

/** Score breakdown shown on the victory screen. */
class ScoreBreakdown(
    val base: Int,
    val timeBonus: Int,
    val streakBonus: Int,
    val balanceBonus: Int,
    val streak: Int,
) {
    val total get() = base + timeBonus + streakBonus + balanceBonus

    companion object {
        fun of(s: GameState, streakAfterWin: Int): ScoreBreakdown {
            val d = s.difficulty
            val secs = (s.elapsedMs / 1000).toInt()
            val time = ((d.parSeconds - secs).coerceAtLeast(0) * d.baseScore / d.parSeconds)
            val streak = ((streakAfterWin - 1).coerceAtLeast(0) * 100).coerceAtMost(1000)
            val balance = (1000 - 250 * s.mistakes - 200 * s.hintsUsed).coerceAtLeast(0)
            return ScoreBreakdown(d.baseScore, time, streak, balance, streakAfterWin)
        }
    }
}
