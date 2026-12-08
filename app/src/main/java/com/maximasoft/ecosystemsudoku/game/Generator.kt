package com.maximasoft.ecosystemsudoku.game

import kotlin.random.Random

enum class Difficulty(
    val label: String,
    val subtitle: String,
    val blurb: String,
    /** Dig until this many givens remain (0 = dig as far as uniqueness allows). */
    val targetGivens: Int,
    /** Must the puzzle be solvable with singles only? */
    val singlesOnly: Boolean,
    /** Prefer puzzles that singles alone can't finish. */
    val preferDeep: Boolean,
    val symmetric: Boolean,
    val baseScore: Int,
    val parSeconds: Int,
) {
    SPROUT("Sprout", "Easy", "A gentle meadow. Every step can be seen.", 32, true, false, true, 1000, 540),
    FOREST("Forest", "Medium", "Fewer clues. Watch who lives next door.", 26, true, false, true, 2000, 780),
    APEX("Apex", "Hard", "Sparse and sharp. Predators shape the board.", 21, false, true, true, 3500, 1140),
    GAIA("Gaia", "Master", "Minimal clues. Only a true keeper balances it.", 15, false, true, false, 5000, 1560);
}

class Puzzle(
    val givens: IntArray,
    val solution: IntArray,
    val difficulty: Difficulty,
    val seed: Long,
)

/**
 * Procedural generator:
 * 1. Builds a complete board that satisfies Sudoku and the predator-prey ban using a randomized
 *    backtracking search with constraint propagation ([Solver] with a random value order).
 * 2. Digs clues out in random (optionally point-symmetric) order, keeping each removal only if
 *    the puzzle still has exactly one solution, and, for the easier tiers, stays solvable by
 *    pure logic (singles).
 */
object Generator {

    fun fullBoard(rng: Random): IntArray {
        while (true) {
            val s = Solver(IntArray(Grid.CELLS), rng, 60_000L)
            if (s.count(1) == 1) return s.firstSolution!!
        }
    }

    fun generate(difficulty: Difficulty, seed: Long): Puzzle {
        val rng = Random(seed)
        var best: Pair<IntArray, IntArray>? = null
        val attempts = if (difficulty.preferDeep) 8 else 1
        repeat(attempts) {
            val solution = fullBoard(rng)
            val givens = dig(solution, difficulty, rng)
            if (!difficulty.preferDeep) return Puzzle(givens, solution, difficulty, seed)
            val deep = !LogicSolver.solvableWithSingles(givens)
            if (deep) return Puzzle(givens, solution, difficulty, seed)
            if (best == null || givens.count { it != 0 } < best!!.first.count { it != 0 }) best = givens to solution
        }
        return Puzzle(best!!.first, best!!.second, difficulty, seed)
    }

    private fun dig(solution: IntArray, d: Difficulty, rng: Random): IntArray {
        val g = solution.copyOf()
        val order = (0 until Grid.CELLS).shuffled(rng)
        var givens = Grid.CELLS
        val done = BooleanArray(Grid.CELLS)
        for (i in order) {
            if (d.targetGivens > 0 && givens <= d.targetGivens) break
            if (done[i]) continue
            val j = 80 - i
            val pair = d.symmetric && j != i
            done[i] = true
            if (pair) done[j] = true
            val vi = g[i]; val vj = g[j]
            g[i] = 0
            if (pair) g[j] = 0
            val ok = Solver.isUnique(g) && (!d.singlesOnly || LogicSolver.solvableWithSingles(g))
            if (ok) {
                givens -= if (pair) 2 else 1
            } else {
                g[i] = vi
                if (pair) g[j] = vj
            }
        }
        return g
    }

    /** Seed for the daily puzzle of a given day (yyyymmdd). Same for every player. */
    fun dailySeed(yyyymmdd: Int): Long = yyyymmdd.toLong() * 7_919L + 104_729L

    val DAILY_DIFFICULTY = Difficulty.FOREST
}
