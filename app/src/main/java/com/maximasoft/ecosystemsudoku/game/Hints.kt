package com.maximasoft.ecosystemsudoku.game

/** A "Nature's Whisper": a cell to look at, the species that belongs there and why. */
class Hint(
    val kind: Kind,
    val cell: Int,
    val value: Int,
    val title: String,
    val reasons: List<String>,
    /** Cells that explain the hint (blocking predators, duplicates...). */
    val sources: List<Int>,
) {
    enum class Kind { WRONG, LONE_SPECIES, ONLY_HOME, REVEAL }
}

object Hints {

    private fun name(v: Int) = Species.ofValue(v)!!.shortName
    private fun a(v: Int): String {
        val n = name(v)
        return if (n.first().lowercaseChar() in "aeiou") "an $n" else "a $n"
    }

    /** Why value [v] can't go into empty cell [i]: (sentence, source cell, isPredatorReason). */
    fun whyNot(g: IntArray, i: Int, v: Int): Triple<String, Int, Boolean>? {
        for (n in Grid.NEI[i]) {
            val o = g[n]
            if (Ecosystem.clash(v, o)) {
                val sv = Species.ofValue(v)!!
                val rel = if (sv.prey?.value == o) "${name(v)} would eat it" else "${name(o)} would eat it"
                return Triple("${name(v)} can't go here: ${a(o)} is adjacent ($rel).", n, true)
            }
        }
        for (p in Grid.PEERS[i]) if (g[p] == v) {
            val unit = when {
                Grid.row(p) == Grid.row(i) -> "row"
                Grid.col(p) == Grid.col(i) -> "column"
                else -> "biome"
            }
            return Triple("${name(v)} already lives in this $unit.", p, false)
        }
        return null
    }

    fun find(values: IntArray, solution: IntArray, givens: IntArray): Hint {
        // 1. A placed species that does not belong: point it out first.
        for (i in 0 until Grid.CELLS) {
            if (givens[i] == 0 && values[i] != 0 && values[i] != solution[i]) {
                return Hint(
                    Hint.Kind.WRONG, i, solution[i],
                    "This ${name(values[i])} upsets the balance",
                    listOf(
                        "It breaks no rule yet, but the ecosystem can't be completed with it here.",
                        "Erase it and let ${a(solution[i])} live on this tile instead.",
                    ),
                    emptyList(),
                )
            }
        }
        // 2. A logical step, explained.
        when (val step = LogicSolver.nextStep(values)) {
            is LogicSolver.Step.LoneSpecies -> {
                val reasons = (1..9).filter { it != step.value }
                    .mapNotNull { whyNot(values, step.cell, it) }
                    .sortedByDescending { it.third }
                val shown = reasons.take(3)
                return Hint(
                    Hint.Kind.LONE_SPECIES, step.cell, step.value,
                    "Only ${a(step.value)} can live here",
                    shown.map { it.first } +
                        if (reasons.size > 3) listOf("The other ${reasons.size - 3} species are already in this row, column or biome.") else emptyList(),
                    shown.map { it.second }.distinct(),
                )
            }
            is LogicSolver.Step.OnlyHome -> {
                val unit = Grid.unitName(step.unit)
                val others = Grid.UNITS[step.unit].filter { it != step.cell && values[it] == 0 }
                val reasons = others.mapNotNull { c -> whyNot(values, c, step.value)?.let { c to it } }
                    .sortedByDescending { it.second.third }
                val shown = reasons.take(2)
                return Hint(
                    Hint.Kind.ONLY_HOME, step.cell, step.value,
                    "The only home for ${a(step.value)} in this $unit",
                    listOf("Every other open tile in this $unit is blocked for the ${name(step.value)}.") +
                        shown.map { (_, r) -> "Elsewhere: " + r.first.replaceFirstChar { it.uppercase() } },
                    shown.map { it.second.second }.distinct(),
                )
            }
            null -> {}
        }
        // 3. Deep puzzles: reveal the most constrained tile.
        var best = -1
        var bestCount = 10
        for (i in 0 until Grid.CELLS) {
            if (values[i] != 0) continue
            val c = Integer.bitCount(candidatesOf(values, i))
            if (c < bestCount) { bestCount = c; best = i }
        }
        if (best < 0) best = values.indexOfFirst { it == 0 }.coerceAtLeast(0)
        return Hint(
            Hint.Kind.REVEAL, best, solution[best],
            "The forest remembers ${a(solution[best])} here",
            listOf(
                "No single-step logic is visible right now, so Nature's Whisper reveals the most crowded tile.",
                "Only $bestCount species could still live here.",
            ),
            emptyList(),
        )
    }
}
