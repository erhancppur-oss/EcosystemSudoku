package com.maximasoft.ecosystemsudoku

import com.maximasoft.ecosystemsudoku.game.Difficulty
import com.maximasoft.ecosystemsudoku.game.Ecosystem
import com.maximasoft.ecosystemsudoku.game.Generator
import com.maximasoft.ecosystemsudoku.game.Grid
import com.maximasoft.ecosystemsudoku.game.Hints
import com.maximasoft.ecosystemsudoku.game.LogicSolver
import com.maximasoft.ecosystemsudoku.game.Solver
import com.maximasoft.ecosystemsudoku.game.isConsistent
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorTest {

    private fun assertFullValid(g: IntArray) {
        assertTrue(g.all { it in 1..9 })
        for (u in Grid.UNITS) assertTrue(u.fold(0) { m, c -> m or (1 shl (g[c] - 1)) } == 0x1FF)
        for (i in 0 until 81) for (n in Grid.NEI[i]) assertFalse("clash at $i/$n", Ecosystem.clash(g[i], g[n]))
    }

    @Test
    fun fullBoardsSatisfyBothRules() {
        repeat(30) { assertFullValid(Generator.fullBoard(kotlin.random.Random(it.toLong()))) }
    }

    @Test
    fun everyTierIsUniqueAndConsistent() {
        for (d in Difficulty.entries) {
            for (seed in 1L..6L) {
                val t0 = System.currentTimeMillis()
                val p = Generator.generate(d, seed * 31 + d.ordinal)
                val ms = System.currentTimeMillis() - t0
                assertFullValid(p.solution)
                assertTrue(isConsistent(p.givens))
                assertTrue("unique ${d.name}", Solver.isUnique(p.givens, 5_000_000L))
                assertArrayEquals(p.solution, Solver.solve(p.givens))
                for (i in 0 until 81) if (p.givens[i] != 0) assertTrue(p.solution[i] == p.givens[i])
                if (d.singlesOnly) assertTrue(LogicSolver.solvableWithSingles(p.givens))
                println("${d.name} seed=$seed givens=${p.givens.count { it != 0 }} " +
                    "singles=${LogicSolver.solvableWithSingles(p.givens)} ${ms}ms")
            }
        }
    }

    @Test
    fun dailyIsDeterministic() {
        val s = Generator.dailySeed(20261208)
        val a = Generator.generate(Generator.DAILY_DIFFICULTY, s)
        val b = Generator.generate(Generator.DAILY_DIFFICULTY, s)
        assertArrayEquals(a.givens, b.givens)
    }

    @Test
    fun hintsAlwaysPointAtTheSolution() {
        val p = Generator.generate(Difficulty.APEX, 99)
        val g = p.givens.copyOf()
        var steps = 0
        while (g.any { it == 0 }) {
            val h = Hints.find(g, p.solution, p.givens)
            assertTrue(p.solution[h.cell] == h.value)
            assertTrue(g[h.cell] == 0)
            g[h.cell] = h.value
            steps++
        }
        assertArrayEquals(p.solution, g)
        assertTrue(steps > 0)
    }
}
