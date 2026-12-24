package com.maximasoft.ecosystemsudoku.ui.game

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.Color
import com.maximasoft.ecosystemsudoku.game.Grid
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Particle in board space (units: cells; 0..9 across the grid). */
class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var life: Float, val maxLife: Float, val size: Float,
    var rot: Float, val vr: Float, val kind: Int, val color: Color,
) {
    companion object {
        const val LEAF = 0
        const val POLLEN = 1
        const val PETAL = 2
        const val SPARK = 3
        const val PUFF = 4
        const val RING = 5
    }
}

class Alert(val cell: Int, val value: Int, val others: List<Int>, val start: Float, val predator: Boolean, val text: String)
class Bloom(val unit: Int, val start: Float)
class Firefly(var x: Float, var y: Float, val phase: Float, val speed: Float, val seed: Float)

/**
 * All transient board effects. Time is in seconds; [time] is a Compose state so reading it
 * inside a draw lambda redraws every frame without recomposing.
 */
class FxEngine {
    val time = mutableFloatStateOf(0f)
    val now get() = time.floatValue

    private val rnd = Random(42)
    val placedAt = FloatArray(Grid.CELLS) { -10f }
    val noteAt = FloatArray(Grid.CELLS) { -10f }
    var rippleCell = -1
    var rippleStart = -10f
    val particles = ArrayList<Particle>(256)
    val alerts = ArrayList<Alert>()
    val blooms = ArrayList<Bloom>()
    var shakeStart = -10f
    var hintStart = -10f
    var victoryStart = -1f
    val fireflies = ArrayList<Firefly>()
    private var lastNanos = 0L

    fun frame(nanos: Long) {
        if (lastNanos == 0L) lastNanos = nanos
        val dt = ((nanos - lastNanos) / 1e9f).coerceIn(0f, 0.05f)
        lastNanos = nanos
        val t = now + dt
        step(dt, t)
        time.floatValue = t
    }

    private fun step(dt: Float, t: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            when (p.kind) {
                Particle.LEAF, Particle.PETAL -> {
                    p.vx *= (1f - 1.6f * dt)
                    p.vy = p.vy * (1f - 1.6f * dt) + 2.2f * dt
                    p.vx += sin(t * 4f + p.rot) * 0.6f * dt
                }
                Particle.POLLEN -> {
                    p.vx *= (1f - 2.5f * dt)
                    p.vy = p.vy * (1f - 2.5f * dt) - 0.25f * dt
                }
                else -> {
                    p.vx *= (1f - 3f * dt)
                    p.vy *= (1f - 3f * dt)
                }
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rot += p.vr * dt
        }
        alerts.removeAll { t - it.start > 1.8f }
        blooms.removeAll { t - it.start > 3.2f }
        if (victoryStart >= 0f) {
            for (f in fireflies) {
                f.x += (sin(t * f.speed + f.phase) * 0.6f + cos(t * 0.7f + f.seed) * 0.3f) * dt
                f.y += (cos(t * f.speed * 0.8f + f.phase) * 0.5f - 0.08f) * dt
                if (f.y < -0.5f) f.y = 9.4f
                if (f.x < -0.3f) f.x = 9.3f
                if (f.x > 9.3f) f.x = -0.3f
            }
        }
    }

    // ------------------------------------------------------------------ triggers

    fun placed(cell: Int, value: Int) {
        val t = now
        placedAt[cell] = t
        rippleCell = cell
        rippleStart = t
        val cx = Grid.col(cell) + 0.5f
        val cy = Grid.row(cell) + 0.5f
        val tint = SpeciesArt.tint[value - 1]
        val greens = arrayOf(Color(0xFF66BB6A), Color(0xFF9CCC65), Color(0xFF43A047), Color(0xFFC5E1A5))
        repeat(14) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = 1.2f + rnd.nextFloat() * 2.6f
            particles += Particle(
                cx, cy, cos(a) * sp, sin(a) * sp - 1.2f, 0.9f + rnd.nextFloat() * 0.6f, 1.5f,
                0.13f + rnd.nextFloat() * 0.1f, rnd.nextFloat() * 6f, (rnd.nextFloat() - 0.5f) * 10f,
                Particle.LEAF, if (it % 4 == 0) tint else greens[it % greens.size],
            )
        }
        particles += Particle(cx, cy, 0f, 0f, 0.45f, 0.45f, 1.0f, 0f, 0f, Particle.RING, Color.White)
        repeat(5) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            particles += Particle(cx, cy + 0.3f, cos(a) * 1.3f, sin(a) * 0.5f, 0.5f, 0.5f, 0.34f, 0f, 0f, Particle.PUFF, Color.White)
        }
        repeat(12) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = 0.6f + rnd.nextFloat() * 1.8f
            particles += Particle(
                cx, cy, cos(a) * sp, sin(a) * sp, 0.8f + rnd.nextFloat() * 0.8f, 1.6f,
                0.035f + rnd.nextFloat() * 0.04f, 0f, 0f, Particle.POLLEN,
                if (it % 3 == 0) Color(0xFFFFF59D) else Color(0xFFFFD54F),
            )
        }
    }

    fun noted(cell: Int) { noteAt[cell] = now }

    fun alert(cell: Int, value: Int, others: List<Int>, predator: Boolean, text: String) {
        alerts += Alert(cell, value, others, now, predator, text)
        if (predator) shakeStart = now
        val cx = Grid.col(cell) + 0.5f
        val cy = Grid.row(cell) + 0.5f
        repeat(if (predator) 16 else 8) {
            val a = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = 1.5f + rnd.nextFloat() * 2.5f
            particles += Particle(
                cx, cy, cos(a) * sp, sin(a) * sp, 0.5f + rnd.nextFloat() * 0.3f, 0.8f, 0.05f + rnd.nextFloat() * 0.04f,
                0f, 0f, Particle.SPARK, if (predator) Color(0xFFFF5A4E) else Color(0xFFFFB24D),
            )
        }
    }

    fun completed(units: List<Int>) {
        units.forEachIndexed { i, u -> blooms += Bloom(u, now + i * 0.18f) }
        for (u in units) {
            val cells = Grid.UNITS[u]
            for (c in cells) {
                if (rnd.nextFloat() < 0.5f) {
                    particles += Particle(
                        Grid.col(c) + 0.5f, Grid.row(c) + 0.5f, (rnd.nextFloat() - 0.5f) * 1.2f, -0.6f - rnd.nextFloat(),
                        1.4f, 1.4f, 0.12f, rnd.nextFloat() * 6f, (rnd.nextFloat() - 0.5f) * 6f, Particle.PETAL,
                        if (rnd.nextBoolean()) Color(0xFFF8BBD0) else Color(0xFFFFF9C4),
                    )
                }
            }
        }
    }

    fun hint() { hintStart = now }

    fun victory() {
        victoryStart = now
        fireflies.clear()
        repeat(46) {
            fireflies += Firefly(rnd.nextFloat() * 9f, rnd.nextFloat() * 9f, rnd.nextFloat() * 6f, 0.6f + rnd.nextFloat() * 1.4f, rnd.nextFloat() * 10f)
        }
        for (u in 18 until 27) blooms += Bloom(u, now + (u - 18) * 0.12f)
        repeat(60) {
            particles += Particle(
                rnd.nextFloat() * 9f, 9.2f, (rnd.nextFloat() - 0.5f) * 1.5f, -2f - rnd.nextFloat() * 3f,
                2.2f, 2.2f, 0.12f + rnd.nextFloat() * 0.06f, rnd.nextFloat() * 6f, (rnd.nextFloat() - 0.5f) * 6f,
                if (it % 2 == 0) Particle.PETAL else Particle.LEAF,
                listOf(Color(0xFFF8BBD0), Color(0xFFFFF59D), Color(0xFFB2EBF2), Color(0xFF9CCC65))[it % 4],
            )
        }
    }

    fun reset() {
        placedAt.fill(-10f); noteAt.fill(-10f)
        particles.clear(); alerts.clear(); blooms.clear(); fireflies.clear()
        victoryStart = -1f; rippleCell = -1; hintStart = -10f
    }
}
