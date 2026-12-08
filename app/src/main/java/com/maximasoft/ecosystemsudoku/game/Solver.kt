package com.maximasoft.ecosystemsudoku.game

import kotlin.random.Random

/**
 * Backtracking solver for Ecosystem Sudoku with constraint propagation:
 * row/column/box masks are kept incrementally, the predator-prey ban is applied from the
 * orthogonal neighbours, and the search always branches on the most constrained cell
 * (minimum remaining values), so forced cells (naked singles) are filled without branching.
 */
class Solver(start: IntArray, private val rng: Random? = null, private val nodeLimit: Long = 400_000L) {
    private val g = start.copyOf()
    private val rowM = IntArray(9)
    private val colM = IntArray(9)
    private val boxM = IntArray(9)
    private var found = 0
    private var limit = 1
    var nodes = 0L
        private set
    var aborted = false
        private set
    var firstSolution: IntArray? = null
        private set

    private val valid: Boolean

    init {
        var ok = isConsistent(g)
        for (i in 0 until Grid.CELLS) {
            val v = g[i]
            if (v != 0) set(i, v)
        }
        valid = ok
    }

    private fun set(i: Int, v: Int) {
        val b = 1 shl (v - 1)
        rowM[Grid.row(i)] = rowM[Grid.row(i)] or b
        colM[Grid.col(i)] = colM[Grid.col(i)] or b
        boxM[Grid.box(i)] = boxM[Grid.box(i)] or b
        g[i] = v
    }

    private fun clear(i: Int, v: Int) {
        val b = (1 shl (v - 1)).inv()
        rowM[Grid.row(i)] = rowM[Grid.row(i)] and b
        colM[Grid.col(i)] = colM[Grid.col(i)] and b
        boxM[Grid.box(i)] = boxM[Grid.box(i)] and b
        g[i] = 0
    }

    private fun cand(i: Int): Int {
        var used = rowM[Grid.row(i)] or colM[Grid.col(i)] or boxM[Grid.box(i)]
        for (n in Grid.NEI[i]) {
            val v = g[n]
            if (v != 0) used = used or Ecosystem.conflict[v - 1]
        }
        return Grid.ALL and used.inv()
    }

    /** Counts solutions up to [limit]. Check [aborted] afterwards: an aborted count is unreliable. */
    fun count(limit: Int): Int {
        if (!valid) return 0
        this.limit = limit
        found = 0
        dfs()
        return found
    }

    private fun dfs(): Boolean {
        if (++nodes > nodeLimit) { aborted = true; return true }
        var best = -1
        var bestMask = 0
        var bestCount = 10
        for (i in 0 until Grid.CELLS) {
            if (g[i] != 0) continue
            val m = cand(i)
            val c = Integer.bitCount(m)
            if (c == 0) return false
            if (c < bestCount) {
                best = i; bestMask = m; bestCount = c
                if (c == 1) break
            }
        }
        if (best == -1) {
            found++
            if (firstSolution == null) firstSolution = g.copyOf()
            return found >= limit
        }
        val order = IntArray(bestCount)
        var k = 0
        var m = bestMask
        while (m != 0) {
            val low = Integer.numberOfTrailingZeros(m)
            order[k++] = low + 1
            m = m and (m - 1)
        }
        rng?.let { r ->
            for (j in order.size - 1 downTo 1) {
                val s = r.nextInt(j + 1)
                val t = order[j]; order[j] = order[s]; order[s] = t
            }
        }
        for (v in order) {
            set(best, v)
            val stop = dfs()
            clear(best, v)
            if (stop) return true
        }
        return false
    }

    companion object {
        /** Exactly one solution? An aborted search counts as "not proven unique". */
        fun isUnique(g: IntArray, nodeLimit: Long = 400_000L): Boolean {
            val s = Solver(g, null, nodeLimit)
            val n = s.count(2)
            return !s.aborted && n == 1
        }

        fun solve(g: IntArray): IntArray? {
            val s = Solver(g, null, 2_000_000L)
            return if (s.count(1) == 1) s.firstSolution else null
        }
    }
}
