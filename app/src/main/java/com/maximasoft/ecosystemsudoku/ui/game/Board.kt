package com.maximasoft.ecosystemsudoku.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.maximasoft.ecosystemsudoku.data.Settings
import com.maximasoft.ecosystemsudoku.game.Grid
import com.maximasoft.ecosystemsudoku.game.Species
import com.maximasoft.ecosystemsudoku.ui.art.SpeciesArt
import com.maximasoft.ecosystemsudoku.ui.theme.EcoPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The living 9x9 board: a single Canvas redrawn every frame from the game state and [FxEngine]. */
@Composable
fun EcoBoard(
    ui: GameUi,
    fx: FxEngine,
    pal: EcoPalette,
    settings: Settings,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tm = rememberTextMeasurer()
    val st = ui.state
    Canvas(
        modifier
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val m = size.width * MARGIN
                    val cs = (size.width - 2 * m) / 9f
                    val c = ((p.x - m) / cs).toInt()
                    val r = ((p.y - m) / cs).toInt()
                    if (c in 0..8 && r in 0..8 && p.x >= m && p.y >= m) onTap(r * 9 + c)
                }
            }
    ) {
        val t = fx.time.floatValue
        val m = size.width * MARGIN
        val cs = (size.width - 2 * m) / 9f
        // screen shake on predator alert
        val sk = t - fx.shakeStart
        val shake = if (sk in 0f..0.45f) sin(sk * 70f) * cs * 0.08f * (1f - sk / 0.45f) else 0f
        translate(shake, 0f) {
            drawFrame(pal, m)
            if (st != null) {
                translate(m, m) {
                    drawTiles(ui, fx, pal, settings, cs, t)
                    drawLines(pal, cs)
                    drawSpeciesLayer(ui, fx, cs, t)
                    drawBlooms(fx, pal, cs, t)
                    drawAlerts(fx, pal, cs, t, tm)
                    drawParticles(fx, cs)
                    drawVictory(fx, cs, t)
                }
            }
        }
    }
}

private const val MARGIN = 0.028f

private fun DrawScope.drawFrame(pal: EcoPalette, m: Float) {
    val r = CornerRadius(m * 1.6f)
    drawRoundRect(Color(0x40000000), Offset(0f, m * 0.35f), size, r)
    drawRoundRect(Brush.verticalGradient(listOf(pal.frame, pal.frameDark)), Offset.Zero, Size(size.width, size.height - m * 0.2f), r)
    drawRoundRect(Color.White.copy(alpha = if (pal.night) 0.06f else 0.18f), Offset(m * 0.3f, m * 0.3f), Size(size.width - m * 0.6f, size.height - m * 0.8f), r, style = Stroke(m * 0.25f))
}

private fun DrawScope.drawTiles(ui: GameUi, fx: FxEngine, pal: EcoPalette, settings: Settings, cs: Float, t: Float) {
    val st = ui.state!!
    val sel = ui.selected
    val selVal = if (sel >= 0) st.values[sel] else 0
    val hintCell = ui.hint?.cell ?: -1
    val sources = ui.hint?.sources ?: emptyList()
    val rippleAge = t - fx.rippleStart
    for (i in 0 until Grid.CELLS) {
        val r = Grid.row(i); val c = Grid.col(i)
        val x = c * cs; val y = r * cs
        val boxParity = (Grid.box(i) % 2 == 0)
        var base = if (st.givens[i] != 0) pal.tileGiven else if (boxParity) pal.tileA else pal.tileB
        if (!boxParity && st.givens[i] != 0) base = lerp(pal.tileGiven, pal.tileB, 0.4f)
        drawRect(base, Offset(x, y), Size(cs, cs))
        if (sel >= 0 && i != sel && !st.won) {
            if (Grid.row(sel) == r || Grid.col(sel) == c || Grid.box(sel) == Grid.box(i)) drawRect(pal.peerHighlight, Offset(x, y), Size(cs, cs))
            if (settings.highlightSame && selVal != 0 && st.values[i] == selVal) drawRect(pal.sameSpecies, Offset(x, y), Size(cs, cs))
        }
        // ripple wave across the row and column of the last placement
        val rc = fx.rippleCell
        if (rc >= 0 && rippleAge < 1.2f && (Grid.row(rc) == r || Grid.col(rc) == c) && i != rc) {
            val d = abs(Grid.row(rc) - r) + abs(Grid.col(rc) - c)
            val k = rippleAge - d * 0.055f
            if (k in 0f..0.35f) {
                val a = sin(k / 0.35f * PI.toFloat()) * 0.45f
                drawRect(pal.gold.copy(alpha = a), Offset(x, y), Size(cs, cs))
            }
        }
        if (i in sources) {
            val a = 0.35f + 0.25f * sin(t * 6f)
            drawRect(pal.amber.copy(alpha = a), Offset(x, y), Size(cs, cs))
        }
    }
    if (sel >= 0 && !st.won) {
        val x = Grid.col(sel) * cs; val y = Grid.row(sel) * cs
        drawRect(pal.selected.copy(alpha = 0.85f), Offset(x, y), Size(cs, cs))
        val stroke = if (ui.notesMode) pal.moss else pal.gold
        drawRoundRect(stroke, Offset(x + cs * 0.06f, y + cs * 0.06f), Size(cs * 0.88f, cs * 0.88f), CornerRadius(cs * 0.14f), style = Stroke(cs * 0.06f))
    }
    if (hintCell >= 0) {
        val x = Grid.col(hintCell) * cs; val y = Grid.row(hintCell) * cs
        val p = 0.5f + 0.5f * sin((t - fx.hintStart) * 5f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xCCFFF3A0), Color(0x00FFF3A0)), Offset(x + cs / 2, y + cs / 2), cs * (0.7f + 0.15f * p)),
            cs * (0.7f + 0.15f * p), Offset(x + cs / 2, y + cs / 2),
        )
        drawRoundRect(pal.gold, Offset(x + cs * 0.04f, y + cs * 0.04f), Size(cs * 0.92f, cs * 0.92f), CornerRadius(cs * 0.16f), style = Stroke(cs * (0.05f + 0.03f * p)))
    }
}

private fun lerp(a: Color, b: Color, f: Float) = Color(
    a.red + (b.red - a.red) * f, a.green + (b.green - a.green) * f, a.blue + (b.blue - a.blue) * f, a.alpha + (b.alpha - a.alpha) * f,
)

private fun DrawScope.drawLines(pal: EcoPalette, cs: Float) {
    val w = cs * 9
    for (k in 1 until 9) {
        if (k % 3 == 0) continue
        drawLine(pal.lineThin, Offset(k * cs, 0f), Offset(k * cs, w), cs * 0.025f)
        drawLine(pal.lineThin, Offset(0f, k * cs), Offset(w, k * cs), cs * 0.025f)
    }
    for (k in 0..9 step 3) {
        drawLine(pal.lineThick, Offset(k * cs, 0f), Offset(k * cs, w), cs * 0.075f, StrokeCap.Round)
        drawLine(pal.lineThick, Offset(0f, k * cs), Offset(w, k * cs), cs * 0.075f, StrokeCap.Round)
    }
}

/** Damped spring from 0.35 to 1 with overshoot. */
private fun spring(age: Float): Float {
    if (age < 0f) return 1f
    if (age > 1.2f) return 1f
    return 1f - 0.65f * exp(-age * 7f) * cos(age * 22f)
}

private fun DrawScope.drawSpeciesLayer(ui: GameUi, fx: FxEngine, cs: Float, t: Float) {
    val st = ui.state!!
    for (i in 0 until Grid.CELLS) {
        val x = Grid.col(i) * cs; val y = Grid.row(i) * cs
        val v = st.values[i]
        if (v != 0) {
            val sp = Species.ofValue(v)!!
            val s = spring(t - fx.placedAt[i])
            val given = st.givens[i] != 0
            val size = cs * 0.8f * s
            with(SpeciesArt) { drawSpecies(sp, Offset(x + cs / 2, y + cs / 2), size, t, 1f, i) }
            if (!given && !st.won) {
                // a small seedling mark tells planted tiles from the original clues
                drawCircle(Color(0xFF66BB6A), cs * 0.045f, Offset(x + cs * 0.86f, y + cs * 0.14f))
            }
        } else if (st.notes[i] != 0) {
            val pop = spring(t - fx.noteAt[i])
            val n = st.notes[i]
            for (k in 0 until 9) {
                if (n and (1 shl k) == 0) continue
                val nx = x + (k % 3 + 0.5f) * cs / 3f
                val ny = y + (k / 3 + 0.5f) * cs / 3f
                with(SpeciesArt) { drawSpecies(Species.entries[k], Offset(nx, ny), cs / 3f * 0.86f * pop, 0f, 0.92f) }
            }
        }
    }
}

/** Point on the perimeter of [r] at fraction [s] (clockwise from top-left), plus the outward normal. */
private fun perimeter(r: Rect, s: Float): Pair<Offset, Offset> {
    val w = r.width; val h = r.height
    val total = 2 * (w + h)
    var d = (s.coerceIn(0f, 1f)) * total
    if (d <= w) return Offset(r.left + d, r.top) to Offset(0f, -1f)
    d -= w
    if (d <= h) return Offset(r.right, r.top + d) to Offset(1f, 0f)
    d -= h
    if (d <= w) return Offset(r.right - d, r.bottom) to Offset(0f, 1f)
    d -= w
    return Offset(r.left, r.bottom - d) to Offset(-1f, 0f)
}

private fun unitRect(u: Int, cs: Float): Rect = when {
    u < 9 -> Rect(0f, u * cs, 9 * cs, (u + 1) * cs)
    u < 18 -> Rect((u - 9) * cs, 0f, (u - 8) * cs, 9 * cs)
    else -> {
        val b = u - 18
        Rect((b % 3) * 3 * cs, (b / 3) * 3 * cs, (b % 3 + 1) * 3 * cs, (b / 3 + 1) * 3 * cs)
    }
}

private fun DrawScope.drawBlooms(fx: FxEngine, pal: EcoPalette, cs: Float, t: Float) {
    for (b in fx.blooms) {
        val age = t - b.start
        if (age < 0f) continue
        val rect = unitRect(b.unit, cs).deflate(cs * 0.06f)
        val grow = min(1f, age / 0.9f)
        val fade = if (age > 2.4f) max(0f, 1f - (age - 2.4f) / 0.8f) else 1f
        // shimmer sweep
        if (age < 1.2f) {
            val k = age / 1.2f
            val sx = rect.left + (rect.width + rect.height) * k - rect.height
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color(0x88FFF8D0), Color.Transparent),
                    Offset(sx, rect.top), Offset(sx + cs * 1.6f, rect.bottom),
                ),
                rect.topLeft, rect.size,
            )
        }
        // the vine
        val steps = 90
        var prev: Offset? = null
        val vine = pal.vine.copy(alpha = 0.9f * fade)
        for (k in 0..(steps * grow).toInt()) {
            val s = k / steps.toFloat()
            val (p, n) = perimeter(rect, s)
            val wob = sin(s * 60f) * cs * 0.06f
            val q = Offset(p.x + n.x * wob, p.y + n.y * wob)
            prev?.let { drawLine(vine, it, q, cs * 0.06f, StrokeCap.Round) }
            prev = q
        }
        // leaves and flowers along the vine
        val count = ((rect.width + rect.height) / cs * 1.4f).toInt().coerceAtLeast(6)
        for (k in 0 until count) {
            val s = (k + 0.5f) / count
            if (s > grow) break
            val pop = spring(age - s * 0.9f)
            val (p, n) = perimeter(rect, s)
            if (k % 2 == 0) {
                rotate(s * 720f, p) {
                    drawOval(pal.vine.copy(alpha = fade), Offset(p.x - cs * 0.12f * pop, p.y - cs * 0.05f * pop), Size(cs * 0.24f * pop, cs * 0.1f * pop))
                }
            } else {
                drawFlower(Offset(p.x + n.x * cs * 0.05f, p.y + n.y * cs * 0.05f), cs * 0.13f * pop, if (k % 3 == 0) Color(0xFFFFF59D) else pal.bloom, fade, t)
            }
        }
    }
}

private fun DrawScope.drawFlower(c: Offset, r: Float, petal: Color, alpha: Float, t: Float) {
    if (r <= 0.5f) return
    rotate(t * 30f, c) {
        for (k in 0 until 5) {
            val a = k * 2f * PI.toFloat() / 5f
            drawCircle(petal.copy(alpha = alpha), r * 0.55f, Offset(c.x + cos(a) * r * 0.6f, c.y + sin(a) * r * 0.6f))
        }
    }
    drawCircle(Color(0xFFFFB300).copy(alpha = alpha), r * 0.38f, c)
}

private fun DrawScope.drawAlerts(fx: FxEngine, pal: EcoPalette, cs: Float, t: Float, tm: TextMeasurer) {
    for (a in fx.alerts) {
        val age = t - a.start
        val col = if (a.predator) pal.danger else pal.amber
        val fade = if (age > 1.3f) max(0f, 1f - (age - 1.3f) / 0.5f) else 1f
        val cells = listOf(a.cell) + a.others
        for (c in cells) {
            val x = Grid.col(c) * cs; val y = Grid.row(c) * cs
            val pulse = 0.5f + 0.5f * sin(age * 18f)
            drawRect(col.copy(alpha = (0.18f + 0.22f * pulse) * fade), Offset(x, y), Size(cs, cs))
            drawRoundRect(col.copy(alpha = fade), Offset(x + cs * 0.05f, y + cs * 0.05f), Size(cs * 0.9f, cs * 0.9f), CornerRadius(cs * 0.15f), style = Stroke(cs * 0.07f))
        }
        // the species that was rejected, fading out of its tile
        val ghostX = Grid.col(a.cell) * cs + cs / 2; val ghostY = Grid.row(a.cell) * cs + cs / 2
        val shakeX = sin(age * 50f) * cs * 0.06f * max(0f, 1f - age * 2f)
        with(SpeciesArt) {
            drawSpecies(Species.ofValue(a.value)!!, Offset(ghostX + shakeX, ghostY), cs * 0.78f, t, max(0f, 1f - age * 1.4f))
        }
        if (a.predator) {
            // claw scratches across the shared edge of the two tiles
            for (o in a.others) {
                val p1 = Offset(Grid.col(a.cell) * cs + cs / 2, Grid.row(a.cell) * cs + cs / 2)
                val p2 = Offset(Grid.col(o) * cs + cs / 2, Grid.row(o) * cs + cs / 2)
                val mid = Offset((p1.x + p2.x) / 2, (p1.y + p2.y) / 2)
                val dir = Offset(p2.x - p1.x, p2.y - p1.y) / cs
                val perp = Offset(-dir.y, dir.x)
                for (k in -1..1) {
                    val dk = (age - (k + 1) * 0.06f) / 0.18f
                    if (dk <= 0f) continue
                    val g = min(1f, dk)
                    val base = mid + perp * (k * cs * 0.18f)
                    val from = base - (dir * cs * 0.42f) - (perp * cs * 0.16f)
                    val to = base + (dir * cs * 0.42f) + (perp * cs * 0.16f)
                    val end = from + (to - from) * g
                    drawLine(Color(0xFF7A0E0E).copy(alpha = fade), from, end, cs * 0.11f, StrokeCap.Round)
                    drawLine(col.copy(alpha = fade), from, end, cs * 0.06f, StrokeCap.Round)
                }
            }
        }
        // floating badge
        val title = if (a.predator) "Predator Alert!" else a.text
        val sub = if (a.predator) a.text else null
        val rise = cs * 0.6f * min(1f, age * 1.2f)
        val badgeScale = spring(age)
        val style = TextStyle(color = Color.White, fontSize = (cs * 0.30f / density).sp, fontWeight = FontWeight.Bold)
        val styleSub = TextStyle(color = Color.White.copy(alpha = 0.92f), fontSize = (cs * 0.22f / density).sp, fontWeight = FontWeight.Medium)
        val l1 = tm.measure(title, style)
        val l2 = sub?.let { tm.measure(it, styleSub) }
        val bw = max(l1.size.width, l2?.size?.width ?: 0) + cs * 0.5f
        val bh = l1.size.height + (l2?.size?.height ?: 0) + cs * 0.24f
        val cx = (Grid.col(a.cell) * cs + cs / 2).coerceIn(bw / 2, 9 * cs - bw / 2)
        var top = Grid.row(a.cell) * cs - bh - rise * 0.3f
        if (top < 0f) top = Grid.row(a.cell) * cs + cs + rise * 0.3f
        val tl = Offset(cx - bw / 2, top)
        if (badgeScale > 0.05f) {
            scale(badgeScale, Offset(cx, top + bh / 2)) {
                drawRoundRect(Color(0x55000000), tl + Offset(0f, cs * 0.06f), Size(bw, bh), CornerRadius(bh / 2))
                drawRoundRect(col.copy(alpha = fade), tl, Size(bw, bh), CornerRadius(bh / 2))
                drawText(l1, topLeft = Offset(cx - l1.size.width / 2f, top + cs * 0.12f), alpha = fade)
                l2?.let { drawText(it, topLeft = Offset(cx - it.size.width / 2f, top + cs * 0.12f + l1.size.height), alpha = fade) }
            }
        }
    }
}

private fun DrawScope.drawParticles(fx: FxEngine, cs: Float) {
    for (p in fx.particles) {
        val a = (p.life / p.maxLife).coerceIn(0f, 1f)
        val c = Offset(p.x * cs, p.y * cs)
        when (p.kind) {
            Particle.LEAF -> rotate(p.rot * 57.3f, c) {
                val w = p.size * cs
                drawOval(p.color.copy(alpha = a), Offset(c.x - w, c.y - w * 0.42f), Size(w * 2, w * 0.84f))
                drawLine(Color(0x55000000).copy(alpha = 0.3f * a), Offset(c.x - w, c.y), Offset(c.x + w, c.y), w * 0.12f)
            }
            Particle.PETAL -> rotate(p.rot * 57.3f, c) {
                val w = p.size * cs
                drawOval(p.color.copy(alpha = a), Offset(c.x - w * 0.6f, c.y - w * 0.4f), Size(w * 1.2f, w * 0.8f))
            }
            Particle.POLLEN -> {
                drawCircle(p.color.copy(alpha = 0.35f * a), p.size * cs * 2.4f, c)
                drawCircle(p.color.copy(alpha = a), p.size * cs, c)
            }
            else -> drawCircle(p.color.copy(alpha = a), p.size * cs, c)
        }
    }
}

private fun DrawScope.drawVictory(fx: FxEngine, cs: Float, t: Float) {
    if (fx.victoryStart < 0f) return
    val age = t - fx.victoryStart
    // a warm glow wave rolling out from the centre
    for (i in 0 until Grid.CELLS) {
        val dx = Grid.col(i) - 4f; val dy = Grid.row(i) - 4f
        val d = kotlin.math.sqrt(dx * dx + dy * dy)
        val k = age * 3f - d
        val a = if (k > 0f) (0.22f + 0.12f * sin(t * 2f + d)) * min(1f, k) else 0f
        if (a > 0f) {
            val c = Offset(Grid.col(i) * cs + cs / 2, Grid.row(i) * cs + cs / 2)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B0).copy(alpha = a), Color.Transparent), c, cs * 0.75f), cs * 0.75f, c)
        }
    }
    // flowers blooming at the grid crossings
    for (r in 0..9) for (c in 0..9) {
        if ((r + c) % 2 == 1) continue
        val d = abs(r - 4.5f) + abs(c - 4.5f)
        val pop = spring(age - 0.3f - d * 0.08f)
        if (age - 0.3f - d * 0.08f < 0f) continue
        val col = if ((r * 3 + c) % 3 == 0) Color(0xFFFFF59D) else if ((r + c * 2) % 3 == 0) Color(0xFFB3E5FC) else Color(0xFFF8BBD0)
        drawFlower(Offset(c * cs, r * cs), cs * 0.16f * pop, col, 0.95f, t)
    }
    // fireflies
    for (f in fx.fireflies) {
        val glow = 0.5f + 0.5f * sin(t * 3f + f.phase * 2f)
        val c = Offset(f.x * cs, f.y * cs)
        val a = min(1f, age) * glow
        drawCircle(Brush.radialGradient(listOf(Color(0xFFE6FF7A).copy(alpha = 0.7f * a), Color.Transparent), c, cs * 0.35f), cs * 0.35f, c)
        drawCircle(Color(0xFFF9FFD0).copy(alpha = a), cs * 0.05f, c)
    }
}
