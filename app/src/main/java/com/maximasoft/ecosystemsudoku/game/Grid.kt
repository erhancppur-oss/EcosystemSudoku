package com.maximasoft.ecosystemsudoku.game

/** Static geometry of a 9x9 board. Cells are indexed 0..80, row-major. */
object Grid {
    const val N = 9
    const val CELLS = 81
    const val ALL = 0x1FF

    fun row(i: Int) = i / 9
    fun col(i: Int) = i % 9
    fun box(i: Int) = (i / 27) * 3 + (i % 9) / 3
    fun index(r: Int, c: Int) = r * 9 + c

    /** Orthogonal neighbours of every cell. */
    val NEI: Array<IntArray> = Array(CELLS) { i ->
        val r = row(i); val c = col(i)
        buildList {
            if (r > 0) add(i - 9)
            if (r < 8) add(i + 9)
            if (c > 0) add(i - 1)
            if (c < 8) add(i + 1)
        }.toIntArray()
    }

    /** The 27 units: rows 0..8, columns 9..17, boxes 18..26. */
    val UNITS: Array<IntArray> = Array(27) { u ->
        when {
            u < 9 -> IntArray(9) { index(u, it) }
            u < 18 -> IntArray(9) { index(it, u - 9) }
            else -> {
                val b = u - 18
                val r0 = (b / 3) * 3; val c0 = (b % 3) * 3
                IntArray(9) { index(r0 + it / 3, c0 + it % 3) }
            }
        }
    }

    /** Every cell sharing a row, column or box with cell i (excluding i). */
    val PEERS: Array<IntArray> = Array(CELLS) { i ->
        (0 until CELLS).filter { j ->
            j != i && (row(j) == row(i) || col(j) == col(i) || box(j) == box(i))
        }.toIntArray()
    }

    fun unitName(u: Int) = when {
        u < 9 -> "row"
        u < 18 -> "column"
        else -> "biome"
    }
}

/**
 * Candidates for a cell under both rule sets: no repeat in row, column or box, and no
 * predator/prey touching an orthogonal neighbour. Returns a 9-bit mask (bit k = value k+1).
 */
fun candidatesOf(g: IntArray, i: Int): Int {
    if (g[i] != 0) return 0
    var used = 0
    for (p in Grid.PEERS[i]) { val v = g[p]; if (v != 0) used = used or (1 shl (v - 1)) }
    for (n in Grid.NEI[i]) { val v = g[n]; if (v != 0) used = used or Ecosystem.conflict[v - 1] }
    return Grid.ALL and used.inv()
}

/** Kinds of rule breaks a placement can cause. */
sealed class Conflict(val cell: Int) {
    class Duplicate(cell: Int, val unit: String) : Conflict(cell)
    class Predator(cell: Int, val other: Int) : Conflict(cell)
}

/** All rule breaks that writing [v] into cell [i] of [g] would cause (ignores what is in i now). */
fun conflictsFor(g: IntArray, i: Int, v: Int): List<Conflict> {
    val out = ArrayList<Conflict>()
    for (n in Grid.NEI[i]) if (Ecosystem.clash(v, g[n])) out += Conflict.Predator(n, g[n])
    for (p in Grid.PEERS[i]) if (g[p] == v) {
        val unit = when {
            Grid.row(p) == Grid.row(i) -> "row"
            Grid.col(p) == Grid.col(i) -> "column"
            else -> "biome"
        }
        out += Conflict.Duplicate(p, unit)
    }
    return out
}

/** True if a full or partial grid breaks no rule. */
fun isConsistent(g: IntArray): Boolean {
    for (i in 0 until Grid.CELLS) {
        val v = g[i]; if (v == 0) continue
        for (p in Grid.PEERS[i]) if (g[p] == v) return false
        for (n in Grid.NEI[i]) if (Ecosystem.clash(v, g[n])) return false
    }
    return true
}
