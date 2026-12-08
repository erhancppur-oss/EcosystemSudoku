package com.maximasoft.ecosystemsudoku.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.maximasoft.ecosystemsudoku.game.Species
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Hand-built vector art for the nine species. Everything is drawn in a 100x100 local box and
 * transformed into place; paths and brushes are built once, so drawing a full board each frame
 * allocates (almost) nothing. [t] is time in seconds and drives small idle animations.
 */
object SpeciesArt {

    /** Signature color of each species (UI chips, particles, badges). */
    val tint = arrayOf(
        Color(0xFFF5B031), Color(0xFF4CAF50), Color(0xFFC2185B), Color(0xFF8BC34A), Color(0xFFA68A6D),
        Color(0xFF43A047), Color(0xFF7A9A2E), Color(0xFFE8742A), Color(0xFF6D4524),
    )

    fun DrawScope.drawSpecies(s: Species, center: Offset, size: Float, t: Float = 0f, alpha: Float = 1f, seed: Int = 0) {
        if (size <= 1f) return
        val k = size / 100f
        withTransform({
            translate(center.x - size / 2f, center.y - size / 2f)
            scale(k, k, Offset.Zero)
        }) {
            val tt = t + seed * 0.37f
            when (s) {
                Species.SUN -> sun(tt, alpha)
                Species.CLOVER -> clover(tt, alpha)
                Species.BERRY -> berry(tt, alpha)
                Species.CATERPILLAR -> caterpillar(tt, alpha)
                Species.RABBIT -> rabbit(tt, alpha)
                Species.FROG -> frog(tt, alpha)
                Species.SNAKE -> snake(tt, alpha)
                Species.FOX -> fox(tt, alpha)
                Species.EAGLE -> eagle(tt, alpha)
            }
        }
    }

    // ------------------------------------------------------------------ sun & water

    private val sunDisc = Brush.radialGradient(listOf(Color(0xFFFFF2A8), Color(0xFFFFC93C), Color(0xFFF08A1C)), Offset(46f, 36f), 22f)
    private val water = Brush.verticalGradient(listOf(Color(0xFF7FD3F7), Color(0xFF2C8FD6), Color(0xFF1C5FA8)), 62f, 94f)
    private val waterPath = Path().apply {
        moveTo(10f, 70f)
        cubicTo(20f, 62f, 30f, 76f, 40f, 68f)
        cubicTo(50f, 60f, 60f, 76f, 70f, 68f)
        cubicTo(80f, 60f, 86f, 70f, 90f, 68f)
        lineTo(90f, 82f)
        quadraticTo(90f, 94f, 78f, 94f)
        lineTo(22f, 94f)
        quadraticTo(10f, 94f, 10f, 82f)
        close()
    }

    private fun DrawScope.sun(t: Float, a: Float) {
        val c = Offset(50f, 38f)
        rotate(t * 18f, c) {
            for (i in 0 until 12) {
                val ang = i * PI.toFloat() / 6f
                val r1 = 24f
                val r2 = if (i % 2 == 0) 35f else 31f
                drawLine(
                    Color(0xFFF7B733).copy(alpha = a), Offset(c.x + cos(ang) * r1, c.y + sin(ang) * r1),
                    Offset(c.x + cos(ang) * r2, c.y + sin(ang) * r2), strokeWidth = 4.5f, cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(Color(0x55FFE082), 26f * a, c, alpha = a)
        drawCircle(sunDisc, 20f, c, alpha = a)
        drawPath(waterPath, water, alpha = a)
        val w = sin(t * 2f) * 3f
        drawLine(Color.White.copy(alpha = 0.65f * a), Offset(24f + w, 80f), Offset(40f + w, 80f), 2.6f, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.5f * a), Offset(56f - w, 86f), Offset(74f - w, 86f), 2.6f, StrokeCap.Round)
    }

    // ------------------------------------------------------------------ clover

    private val heart = Path().apply {
        moveTo(0f, 0f)
        cubicTo(-4f, -6f, -20f, -12f, -16f, -24f)
        cubicTo(-13f, -33f, -2f, -31f, 0f, -24f)
        cubicTo(2f, -31f, 13f, -33f, 16f, -24f)
        cubicTo(20f, -12f, 4f, -6f, 0f, 0f)
        close()
    }
    private val leafBrush = Brush.linearGradient(listOf(Color(0xFF8BDB6A), Color(0xFF2E8B3A)), Offset(0f, -30f), Offset(0f, 0f))
    private val chevron = Path().apply {
        moveTo(-8f, -18f); quadraticTo(0f, -12f, 8f, -18f)
    }
    private val stem = Path().apply { moveTo(50f, 52f); cubicTo(50f, 70f, 56f, 80f, 62f, 92f) }

    private fun DrawScope.clover(t: Float, a: Float) {
        drawPath(stem, Color(0xFF3E8E41), alpha = a, style = Stroke(5f, cap = StrokeCap.Round))
        val sway = sin(t * 1.6f) * 4f
        rotate(sway, Offset(50f, 52f)) {
            for (ang in floatArrayOf(-0f, 120f, 240f)) {
                withTransform({ translate(50f, 50f); rotate(ang, Offset.Zero) }) {
                    drawPath(heart, leafBrush, alpha = a)
                    drawPath(chevron, Color(0xFFDDF5C8).copy(alpha = 0.85f * a), style = Stroke(2.2f, cap = StrokeCap.Round))
                    drawLine(Color(0xFF2E7D32).copy(alpha = 0.6f * a), Offset(0f, -2f), Offset(0f, -22f), 1.4f)
                }
            }
            drawCircle(Color(0xFF2E7D32), 3.2f, Offset(50f, 50f), alpha = a)
        }
    }

    // ------------------------------------------------------------------ berry bush

    private val bushBrush = Brush.radialGradient(listOf(Color(0xFF5DB65A), Color(0xFF2E7A36), Color(0xFF1B5226)), Offset(46f, 40f), 48f)
    private val berryBrush = Brush.radialGradient(listOf(Color(0xFFFF6F86), Color(0xFFD02A4D), Color(0xFF7E1235)), Offset(-1.8f, -1.8f), 7f)
    private val bushBlobs = arrayOf(
        floatArrayOf(28f, 58f, 18f), floatArrayOf(50f, 44f, 23f), floatArrayOf(72f, 58f, 18f),
        floatArrayOf(40f, 70f, 17f), floatArrayOf(61f, 71f, 17f),
    )
    private val berries = arrayOf(
        floatArrayOf(32f, 54f), floatArrayOf(39f, 61f), floatArrayOf(45f, 52f), floatArrayOf(60f, 46f),
        floatArrayOf(67f, 55f), floatArrayOf(57f, 60f), floatArrayOf(47f, 72f), floatArrayOf(55f, 76f),
        floatArrayOf(28f, 68f), floatArrayOf(72f, 68f),
    )

    private fun DrawScope.berry(t: Float, a: Float) {
        drawOval(Color(0x33000000), Offset(16f, 82f), Size(68f, 10f), alpha = a)
        for (b in bushBlobs) drawCircle(bushBrush, b[2], Offset(b[0], b[1]), alpha = a)
        drawOval(Color(0x55B9F09A), Offset(38f, 28f), Size(16f, 7f), alpha = a)
        drawOval(Color(0x44B9F09A), Offset(20f, 46f), Size(12f, 5f), alpha = a)
        for ((i, b) in berries.withIndex()) {
            val bob = sin(t * 2f + i) * 0.6f
            translate(b[0], b[1] + bob) {
                drawCircle(berryBrush, 5.4f, Offset.Zero, alpha = a)
                drawCircle(Color.White.copy(alpha = 0.8f * a), 1.4f, Offset(-1.8f, -1.9f))
            }
        }
    }

    // ------------------------------------------------------------------ caterpillar

    private val segBrush = Brush.radialGradient(listOf(Color(0xFFC5E86C), Color(0xFF7CB342), Color(0xFF4E7F23)), Offset(-3f, -4f), 13f)
    private val headBrush = Brush.radialGradient(listOf(Color(0xFFFFD36B), Color(0xFFF29A2E), Color(0xFFB85F12)), Offset(-4f, -5f), 16f)

    private fun DrawScope.caterpillar(t: Float, a: Float) {
        val xs = floatArrayOf(18f, 31f, 44f, 57f)
        for (i in xs.indices) {
            val y = 66f + sin(t * 5f - i * 0.9f) * 2.6f
            val r = if (i == 0) 9f else 11f
            drawLine(Color(0xFF3D5A1A).copy(alpha = a), Offset(xs[i] - 3f, y + r - 1f), Offset(xs[i] - 4f, y + r + 4f), 2.2f, StrokeCap.Round)
            drawLine(Color(0xFF3D5A1A).copy(alpha = a), Offset(xs[i] + 3f, y + r - 1f), Offset(xs[i] + 4f, y + r + 4f), 2.2f, StrokeCap.Round)
            translate(xs[i], y) {
                drawCircle(segBrush, r, Offset.Zero, alpha = a)
                drawCircle(Color(0xFFFFE066).copy(alpha = a), 2.2f, Offset(0f, -r * 0.45f))
            }
        }
        val hy = 54f + sin(t * 5f - 4 * 0.9f) * 2.6f
        translate(74f, hy) {
            drawLine(Color(0xFF4A2A0A).copy(alpha = a), Offset(-6f, -11f), Offset(-12f, -24f), 2f, StrokeCap.Round)
            drawLine(Color(0xFF4A2A0A).copy(alpha = a), Offset(6f, -11f), Offset(12f, -24f), 2f, StrokeCap.Round)
            drawCircle(Color(0xFFE53935).copy(alpha = a), 2.8f, Offset(-12f, -24f))
            drawCircle(Color(0xFFE53935).copy(alpha = a), 2.8f, Offset(12f, -24f))
            drawCircle(headBrush, 14f, Offset.Zero, alpha = a)
            val blink = blink(t, 3.3f)
            for (sx in floatArrayOf(-5f, 5f)) {
                drawOval(Color.White.copy(alpha = a), Offset(sx - 3.6f, -6f), Size(7.2f, 8f * blink))
                drawCircle(Color(0xFF1B1B1B).copy(alpha = a), 2.1f * blink.coerceAtLeast(0.3f), Offset(sx + 0.8f, -1.8f))
            }
            drawArc(Color(0xFF6B3410).copy(alpha = a), 20f, 140f, false, Offset(-5f, 1f), Size(10f, 6f), style = Stroke(1.8f, cap = StrokeCap.Round))
        }
    }

    private fun blink(t: Float, period: Float): Float {
        val p = (t % period) / period
        return if (p > 0.96f) 0.15f else 1f
    }

    // ------------------------------------------------------------------ rabbit

    private val furBrush = Brush.radialGradient(listOf(Color(0xFFE3D3BE), Color(0xFFB59A7C), Color(0xFF7E6249)), Offset(54f, 46f), 52f)

    private fun DrawScope.rabbit(t: Float, a: Float) {
        drawOval(Color(0x33000000), Offset(20f, 84f), Size(62f, 8f), alpha = a)
        // ears (one twitches)
        val twitch = max(0f, sin(t * 2.3f)).pow(12) * 14f
        for ((i, ex) in floatArrayOf(56f, 70f).withIndex()) {
            val ang = if (i == 0) -14f else 8f + twitch
            rotate(ang, Offset(ex, 36f)) {
                drawOval(furBrush, Offset(ex - 6f, 4f), Size(12f, 34f), alpha = a)
                drawOval(Color(0xFFF4B6C2).copy(alpha = a), Offset(ex - 3f, 9f), Size(6f, 24f))
            }
        }
        drawOval(furBrush, Offset(18f, 50f), Size(56f, 38f), alpha = a)
        drawCircle(Color(0xFFF8F4EE).copy(alpha = a), 8.5f, Offset(19f, 64f))
        drawCircle(furBrush, 17f, Offset(64f, 48f), alpha = a)
        drawOval(Color(0xFFF6EDE0).copy(alpha = a), Offset(62f, 50f), Size(18f, 12f))
        val b = blink(t, 4.1f)
        drawOval(Color(0xFF2B1D14).copy(alpha = a), Offset(66f, 42f - 3.4f * b), Size(6.4f, 6.8f * b))
        drawCircle(Color.White.copy(alpha = a), 1.1f, Offset(68.2f, 41.8f))
        drawCircle(Color(0xFFE58A9E).copy(alpha = a), 2.6f, Offset(79.5f, 52f))
        val wc = Color(0x99594636).copy(alpha = 0.6f * a)
        drawLine(wc, Offset(80f, 55f), Offset(94f, 52f), 0.9f)
        drawLine(wc, Offset(80f, 56f), Offset(93f, 59f), 0.9f)
        drawOval(Color(0xFFD8C6AE).copy(alpha = a), Offset(56f, 80f), Size(16f, 7f))
    }

    // ------------------------------------------------------------------ frog

    private val frogBrush = Brush.radialGradient(listOf(Color(0xFF9EE07F), Color(0xFF55A84A), Color(0xFF2E6E2F)), Offset(46f, 50f), 44f)

    private fun DrawScope.frog(t: Float, a: Float) {
        drawOval(Color(0x33000000), Offset(16f, 86f), Size(68f, 8f), alpha = a)
        for (x in floatArrayOf(24f, 76f)) {
            drawOval(frogBrush, Offset(x - 9f, 78f), Size(18f, 9f), alpha = a)
            for (d in -1..1) drawCircle(Color(0xFF8BD06E).copy(alpha = a), 2.3f, Offset(x + d * 5.5f, 87f))
        }
        drawOval(frogBrush, Offset(17f, 44f), Size(66f, 42f), alpha = a)
        val throat = 1f + 0.06f * sin(t * 5f)
        scale(throat, throat, Offset(50f, 72f)) {
            drawOval(Color(0xFFE2F5B6).copy(alpha = a), Offset(32f, 63f), Size(36f, 19f))
        }
        val b = blink(t, 3.7f)
        for (x in floatArrayOf(34f, 66f)) {
            drawCircle(frogBrush, 12.5f, Offset(x, 42f), alpha = a)
            drawCircle(Color.White.copy(alpha = a), 8.6f, Offset(x, 41f))
            drawOval(Color(0xFF1C1C1C).copy(alpha = a), Offset(x - 4f, 41f - 3.4f * b), Size(8f, 6.8f * b))
            drawCircle(Color.White.copy(alpha = a), 1.4f, Offset(x - 1.4f, 39.4f))
        }
        drawArc(Color(0xFF235A24).copy(alpha = a), 15f, 150f, false, Offset(34f, 48f), Size(32f, 14f), style = Stroke(2.2f, cap = StrokeCap.Round))
        drawOval(Color(0x66FF8FA3).copy(alpha = a), Offset(23f, 56f), Size(10f, 6f))
        drawOval(Color(0x66FF8FA3).copy(alpha = a), Offset(67f, 56f), Size(10f, 6f))
        drawCircle(Color(0xFF235A24).copy(alpha = a), 1.1f, Offset(46f, 52f))
        drawCircle(Color(0xFF235A24).copy(alpha = a), 1.1f, Offset(54f, 52f))
    }

    // ------------------------------------------------------------------ snake

    private val snakeBody = Path().apply {
        moveTo(16f, 84f)
        cubicTo(44f, 94f, 84f, 86f, 74f, 68f)
        cubicTo(66f, 54f, 26f, 64f, 28f, 46f)
        cubicTo(30f, 32f, 50f, 34f, 58f, 28f)
    }
    private val snakeBrush = Brush.linearGradient(listOf(Color(0xFF9CC24A), Color(0xFF5E8A2C), Color(0xFF3F6420)), Offset(20f, 90f), Offset(60f, 26f))
    private val bands = PathEffect.dashPathEffect(floatArrayOf(3.5f, 9f), 0f)

    private fun DrawScope.snake(t: Float, a: Float) {
        drawOval(Color(0x33000000), Offset(14f, 86f), Size(66f, 8f), alpha = a)
        drawPath(snakeBody, Color(0xFF2E4A16), alpha = a, style = Stroke(15f, cap = StrokeCap.Round))
        drawPath(snakeBody, snakeBrush, alpha = a, style = Stroke(12f, cap = StrokeCap.Round))
        drawPath(snakeBody, Color(0xFFE8C547), alpha = a, style = Stroke(12f, pathEffect = bands))
        drawPath(snakeBody, Color(0x55FFFFFF), alpha = a, style = Stroke(2.5f, cap = StrokeCap.Round))
        val bob = sin(t * 2.4f) * 1.5f
        withTransform({ translate(64f, 24f + bob); rotate(-24f, Offset.Zero) }) {
            if (sin(t * 3.1f) > 0.45f) {
                drawLine(Color(0xFFD32F2F).copy(alpha = a), Offset(9f, 1f), Offset(17f, 1f), 1.6f, StrokeCap.Round)
                drawLine(Color(0xFFD32F2F).copy(alpha = a), Offset(17f, 1f), Offset(20f, -2f), 1.3f, StrokeCap.Round)
                drawLine(Color(0xFFD32F2F).copy(alpha = a), Offset(17f, 1f), Offset(20f, 4f), 1.3f, StrokeCap.Round)
            }
            drawOval(Color(0xFF2E4A16).copy(alpha = a), Offset(-12f, -8.5f), Size(24f, 17f))
            drawOval(snakeBrush, Offset(-11f, -7.5f), Size(22f, 15f), alpha = a)
            drawCircle(Color(0xFFFFE34D).copy(alpha = a), 3f, Offset(2f, -3f))
            drawOval(Color.Black.copy(alpha = a), Offset(1.3f, -5.6f), Size(1.4f, 5.2f))
            drawCircle(Color(0xFF2E4A16).copy(alpha = a), 0.9f, Offset(9f, -1f))
        }
    }

    // ------------------------------------------------------------------ fox

    private val foxHead = Path().apply {
        moveTo(50f, 86f)
        quadraticTo(30f, 82f, 19f, 62f)
        quadraticTo(13f, 50f, 17f, 40f)
        lineTo(20f, 10f)
        lineTo(40f, 30f)
        quadraticTo(50f, 27f, 60f, 30f)
        lineTo(80f, 10f)
        lineTo(83f, 40f)
        quadraticTo(87f, 50f, 81f, 62f)
        quadraticTo(70f, 82f, 50f, 86f)
        close()
    }
    private val foxBrush = Brush.radialGradient(listOf(Color(0xFFFFB25B), Color(0xFFEE7A28), Color(0xFFB9481A)), Offset(50f, 42f), 50f)
    private val earL = Path().apply { moveTo(23f, 18f); lineTo(36f, 31f); lineTo(25f, 38f); close() }
    private val earR = Path().apply { moveTo(77f, 18f); lineTo(64f, 31f); lineTo(75f, 38f); close() }
    private val muzzle = Path().apply {
        moveTo(50f, 86f)
        quadraticTo(34f, 81f, 24f, 60f)
        quadraticTo(38f, 60f, 50f, 70f)
        quadraticTo(62f, 60f, 76f, 60f)
        quadraticTo(66f, 81f, 50f, 86f)
        close()
    }

    private fun DrawScope.fox(t: Float, a: Float) {
        val tilt = sin(t * 1.3f) * 3f
        rotate(tilt, Offset(50f, 60f)) {
            drawPath(foxHead, foxBrush, alpha = a)
            drawPath(earL, Color(0xFF4A2412).copy(alpha = a))
            drawPath(earR, Color(0xFF4A2412).copy(alpha = a))
            drawPath(muzzle, Color(0xFFFFF6EA).copy(alpha = a))
            val b = blink(t, 3.9f)
            for ((i, x) in floatArrayOf(37f, 63f).withIndex()) {
                rotate(if (i == 0) 14f else -14f, Offset(x, 50f)) {
                    drawOval(Color(0xFF2B1A10).copy(alpha = a), Offset(x - 5f, 50f - 3.2f * b), Size(10f, 6.4f * b))
                }
                drawCircle(Color.White.copy(alpha = 0.9f * a), 1.1f, Offset(x - 1.2f, 49f))
            }
            drawOval(Color(0xFF2B1A10).copy(alpha = a), Offset(45.5f, 72f), Size(9f, 6.5f))
            drawCircle(Color.White.copy(alpha = 0.6f * a), 1f, Offset(48f, 73.5f))
        }
    }

    // ------------------------------------------------------------------ eagle

    private val wingL = Path().apply {
        moveTo(44f, 46f)
        quadraticTo(26f, 28f, 3f, 32f)
        lineTo(10f, 40f)
        lineTo(4f, 45f)
        lineTo(13f, 49f)
        lineTo(7f, 55f)
        lineTo(17f, 57f)
        lineTo(14f, 64f)
        quadraticTo(32f, 64f, 44f, 62f)
        close()
    }
    private val wingR = Path().apply {
        moveTo(56f, 46f)
        quadraticTo(74f, 28f, 97f, 32f)
        lineTo(90f, 40f)
        lineTo(96f, 45f)
        lineTo(87f, 49f)
        lineTo(93f, 55f)
        lineTo(83f, 57f)
        lineTo(86f, 64f)
        quadraticTo(68f, 64f, 56f, 62f)
        close()
    }
    private val wingBrush = Brush.verticalGradient(listOf(Color(0xFF8E5C33), Color(0xFF5A3519), Color(0xFF3B2210)), 30f, 66f)
    private val tail = Path().apply { moveTo(43f, 74f); lineTo(39f, 92f); lineTo(50f, 96f); lineTo(61f, 92f); lineTo(57f, 74f); close() }
    private val beak = Path().apply {
        moveTo(45.5f, 35.5f)
        quadraticTo(51f, 32f, 57f, 36f)
        quadraticTo(59f, 43f, 52f, 47f)
        quadraticTo(53.5f, 41f, 47f, 40f)
        close()
    }
    private val headBrush2 = Brush.radialGradient(listOf(Color.White, Color(0xFFEDE8DC)), Offset(48f, 30f), 14f)

    private fun DrawScope.eagle(t: Float, a: Float) {
        val flap = sin(t * 2.6f) * 5f
        rotate(-flap, Offset(44f, 50f)) { drawPath(wingL, wingBrush, alpha = a) }
        rotate(flap, Offset(56f, 50f)) { drawPath(wingR, wingBrush, alpha = a) }
        drawPath(tail, Color(0xFFF4F1EA).copy(alpha = a))
        drawLine(Color(0x33000000), Offset(50f, 78f), Offset(50f, 93f), 1f)
        drawOval(Color(0xFF5B3A20).copy(alpha = a), Offset(38f, 44f), Size(24f, 36f))
        drawCircle(headBrush2, 13f, Offset(50f, 33f), alpha = a)
        drawPath(beak, Color(0xFFF5B700).copy(alpha = a))
        drawPath(beak, Color(0xFFB07A00).copy(alpha = a), style = Stroke(0.9f))
        for (x in floatArrayOf(44.5f, 55.5f)) {
            drawCircle(Color(0xFFFFD54F).copy(alpha = a), 2.4f, Offset(x, 30f))
            drawCircle(Color(0xFF1B1B1B).copy(alpha = a), 1.3f, Offset(x, 30f))
        }
        drawLine(Color(0xFF6D6D6D).copy(alpha = a), Offset(41f, 27f), Offset(47f, 28.5f), 1.4f, StrokeCap.Round)
        drawLine(Color(0xFF6D6D6D).copy(alpha = a), Offset(59f, 27f), Offset(53f, 28.5f), 1.4f, StrokeCap.Round)
        drawLine(Color(0xFFF5B700).copy(alpha = a), Offset(45f, 80f), Offset(43f, 85f), 2f, StrokeCap.Round)
        drawLine(Color(0xFFF5B700).copy(alpha = a), Offset(55f, 80f), Offset(57f, 85f), 2f, StrokeCap.Round)
    }
}

/** A species drawn as a standalone composable (palette, food chain, tutorial). */
@Composable
fun SpeciesIcon(s: Species, modifier: Modifier, t: Float = 0f, alpha: Float = 1f) {
    Canvas(modifier) {
        with(SpeciesArt) { drawSpecies(s, center, size.minDimension, t, alpha) }
    }
}
