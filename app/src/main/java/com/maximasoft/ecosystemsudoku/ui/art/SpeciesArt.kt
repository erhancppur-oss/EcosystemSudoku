package com.maximasoft.ecosystemsudoku.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.art.Pics.pic
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** The nine species as rendered 3D pictures. [t] is time in seconds and drives the small idle motions. */
object SpeciesArt {

    /** Signature color of each species (UI chips, particles, badges). */
    val tint = arrayOf(
        Color(0xFFF5B031), Color(0xFF4CAF50), Color(0xFFC2185B), Color(0xFF8BC34A), Color(0xFFA68A6D),
        Color(0xFF43A047), Color(0xFF7A9A2E), Color(0xFFE8742A), Color(0xFF6D4524),
    )
    private val names = Array(Species.entries.size) { "s_" + Species.entries[it].name.lowercase() }

    fun DrawScope.drawSpecies(s: Species, center: Offset, size: Float, t: Float = 0f, alpha: Float = 1f, seed: Int = 0) {
        if (size <= 1f) return
        var w = size * 1.06f
        var h = w
        var a = 0f
        if (t > 0f) {
            val k = t + seed * 0.71f
            // everyone breathes; now and then one of them hops, plants sway instead
            val b = sin(k * 1.9f) * 0.014f
            w *= 1f - b; h *= 1f + b
            when (s) {
                Species.CLOVER, Species.BERRY -> a = sin(k * 1.1f) * 3.2f
                Species.SUN -> a = sin(k * 0.8f) * 4f
                else -> {
                    val p = (k % 6.4f) / 0.55f
                    if (p < 1f) { val q = sin(p * PI.toFloat()); h *= 1f + 0.07f * q; a = q * (if (seed % 2 == 0) 5f else -5f) }
                }
            }
        }
        val base = center.y + size * 0.53f
        val top = Offset(center.x - w / 2f, base - max(1f, h))
        if (a == 0f) pic(names[s.ordinal], top, Size(w, h), alpha)
        else rotate(a, Offset(center.x, base)) { pic(names[s.ordinal], top, Size(w, h), alpha) }
    }
}

@Composable
fun SpeciesIcon(s: Species, modifier: Modifier, t: Float = 0f, alpha: Float = 1f) {
    Canvas(modifier) {
        with(SpeciesArt) { drawSpecies(s, center, size.minDimension, t, alpha) }
    }
}
