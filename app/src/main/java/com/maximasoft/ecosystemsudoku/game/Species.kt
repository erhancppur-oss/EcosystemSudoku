package com.maximasoft.ecosystemsudoku.game

/**
 * The nine species that replace the digits 1..9. On the board a cell stores `ordinal + 1`
 * (0 means empty), so a [Species] maps 1:1 to a classic Sudoku digit.
 */
enum class Species(val title: String, val role: String, val shortName: String) {
    SUN("Sun & Water", "Abiotic Base", "Sun"),
    CLOVER("Clover", "Producer", "Clover"),
    BERRY("Berry Bush", "Producer", "Berry"),
    CATERPILLAR("Caterpillar", "Primary Consumer", "Caterpillar"),
    RABBIT("Rabbit", "Primary Consumer", "Rabbit"),
    FROG("Frog", "Secondary Consumer", "Frog"),
    SNAKE("Snake", "Tertiary Consumer", "Snake"),
    FOX("Fox", "Predator", "Fox"),
    EAGLE("Eagle", "Apex Predator", "Eagle");

    val value: Int get() = ordinal + 1
    val bit: Int get() = 1 shl ordinal

    /** What this species eats, or null for the sun and the plants. */
    val prey: Species? get() = Ecosystem.preyOf[ordinal]?.let { entries[it] }

    /** Who eats this species, or null for the top of each chain. */
    val predator: Species? get() = Ecosystem.predatorOf[ordinal]?.let { entries[it] }

    companion object {
        fun ofValue(v: Int): Species? = if (v in 1..9) entries[v - 1] else null
    }
}

/** Food chain data and the predator-prey adjacency rule. */
object Ecosystem {
    /** (predator, prey) by ordinal. */
    val PAIRS: List<Pair<Int, Int>> = listOf(
        Species.CATERPILLAR.ordinal to Species.CLOVER.ordinal,
        Species.RABBIT.ordinal to Species.BERRY.ordinal,
        Species.FROG.ordinal to Species.CATERPILLAR.ordinal,
        Species.SNAKE.ordinal to Species.FROG.ordinal,
        Species.FOX.ordinal to Species.RABBIT.ordinal,
        Species.EAGLE.ordinal to Species.SNAKE.ordinal,
    )

    val preyOf: Array<Int?> = arrayOfNulls<Int>(9).also { a -> PAIRS.forEach { (p, q) -> a[p] = q } }
    val predatorOf: Array<Int?> = arrayOfNulls<Int>(9).also { a -> PAIRS.forEach { (p, q) -> a[q] = p } }

    /** conflict[s] = bitmask of species (by ordinal) that may never touch species s orthogonally. */
    val conflict: IntArray = IntArray(9).also { m ->
        PAIRS.forEach { (p, q) -> m[p] = m[p] or (1 shl q); m[q] = m[q] or (1 shl p) }
    }

    /** True when values a and b (1..9) form a predator-prey pair. */
    fun clash(a: Int, b: Int): Boolean =
        a in 1..9 && b in 1..9 && (conflict[a - 1] and (1 shl (b - 1))) != 0

    /** "Fox eats Rabbit" phrasing for two clashing values. */
    fun describe(a: Int, b: Int): String {
        val sa = Species.ofValue(a)!!
        val sb = Species.ofValue(b)!!
        return if (sa.prey == sb) "${sa.shortName} eats ${sb.shortName}" else "${sb.shortName} eats ${sa.shortName}"
    }
}
