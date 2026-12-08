package com.maximasoft.ecosystemsudoku.game

/**
 * A human-style solver used to grade puzzles and to build hints. It only uses the two
 * techniques a player can see directly on the board, both under the full rule set
 * (Sudoku + predator-prey ban):
 *  - Lone species  (naked single): a tile where only one species can live.
 *  - Only home     (hidden single): a row, column or biome where a species fits one tile only.
 */
object LogicSolver {

    sealed class Step(val cell: Int, val value: Int) {
        class LoneSpecies(cell: Int, value: Int) : Step(cell, value)
        class OnlyHome(cell: Int, value: Int, val unit: Int) : Step(cell, value)
    }

    /** The next logical step on [g], or null if singles are not enough. */
    fun nextStep(g: IntArray): Step? {
        val cands = IntArray(Grid.CELLS) { candidatesOf(g, it) }
        for (i in 0 until Grid.CELLS) {
            if (g[i] == 0 && Integer.bitCount(cands[i]) == 1) {
                return Step.LoneSpecies(i, Integer.numberOfTrailingZeros(cands[i]) + 1)
            }
        }
        // Prefer boxes, then rows, then columns: biomes read most naturally in this game.
        val unitOrder = (18 until 27) + (0 until 9) + (9 until 18)
        for (u in unitOrder) {
            val cells = Grid.UNITS[u]
            var present = 0
            for (c in cells) if (g[c] != 0) present = present or (1 shl (g[c] - 1))
            for (v in 1..9) {
                val b = 1 shl (v - 1)
                if (present and b != 0) continue
                var spot = -1
                var count = 0
                for (c in cells) if (g[c] == 0 && cands[c] and b != 0) { count++; spot = c }
                if (count == 1) return Step.OnlyHome(spot, v, u)
            }
        }
        return null
    }

    /** True if the puzzle can be finished with singles alone. */
    fun solvableWithSingles(start: IntArray): Boolean {
        val g = start.copyOf()
        while (true) {
            if (g.none { it == 0 }) return true
            val s = nextStep(g) ?: return false
            g[s.cell] = s.value
        }
    }
}
