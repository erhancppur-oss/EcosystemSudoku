package com.maximasoft.ecosystemsudoku.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class Sfx { TAP, PLACE, NOTE, ERASE, ALERT, DUPLICATE, LINE, HINT, VICTORY, UNDO }

/**
 * Procedural sound effects: every sound is synthesized at first launch (wood modes, filtered
 * noise, Karplus-Strong harp strings, FM screech), written as small WAV files into the cache
 * and played through a low-latency [SoundPool]. No audio assets ship with the app.
 */
class SoundFx(private val context: Context, private val scope: CoroutineScope) {
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val ids = IntArray(Sfx.entries.size) { -1 }
    @Volatile var enabled = true

    fun warmUp() {
        scope.launch(Dispatchers.Default) {
            val dir = File(context.cacheDir, "sfx_v1").apply { mkdirs() }
            for (s in Sfx.entries) {
                val f = File(dir, "${s.name.lowercase()}.wav")
                if (!f.exists() || f.length() < 100) writeWav(f, synth(s))
                ids[s.ordinal] = pool.load(f.absolutePath, 1)
            }
        }
    }

    fun play(s: Sfx, volume: Float = 1f, rate: Float = 1f) {
        if (!enabled) return
        val id = ids[s.ordinal]
        if (id > 0) pool.play(id, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    // ---------------------------------------------------------------- synthesis

    private val sr = 44_100

    private fun buf(seconds: Double) = FloatArray((seconds * sr).toInt())

    private fun synth(s: Sfx): FloatArray = when (s) {
        Sfx.TAP -> wood(0.07, 1.0, 0.5)
        Sfx.PLACE -> mix(wood(0.09, 0.85, 0.85), rustle(0.32, 0.35, 11))
        Sfx.NOTE -> wood(0.05, 1.6, 0.35)
        Sfx.ERASE -> rustle(0.22, 0.55, 5)
        Sfx.UNDO -> mix(wood(0.06, 0.7, 0.4), rustle(0.14, 0.25, 3))
        Sfx.ALERT -> mix(growl(0.55, 0.55), screech(0.62, 0.32))
        Sfx.DUPLICATE -> thud(0.22, 0.75)
        Sfx.LINE -> marimbaArp(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.075, 1.1, 0.55)
        Sfx.HINT -> bells(doubleArrayOf(1567.98, 2093.0, 2637.0), 0.09, 1.0, 0.32)
        Sfx.VICTORY -> mix(
            harp(doubleArrayOf(261.63, 329.63, 392.0, 493.88, 587.33, 659.25, 783.99, 987.77, 1046.5), 0.11, 3.2, 0.5),
            marimbaArp(doubleArrayOf(130.81, 196.0), 0.0, 3.2, 0.3),
        )
    }

    private fun mix(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(maxOf(a.size, b.size))
        for (i in out.indices) out[i] = (if (i < a.size) a[i] else 0f) + (if (i < b.size) b[i] else 0f)
        return out
    }

    /** Wooden tile click: a few inharmonic decaying modes plus a tiny noise transient. */
    private fun wood(dur: Double, pitch: Double, amp: Double): FloatArray {
        val out = buf(dur)
        val modes = doubleArrayOf(620.0, 1480.0, 2650.0, 3900.0).map { it * pitch }
        val gains = doubleArrayOf(1.0, 0.55, 0.3, 0.15)
        val decays = doubleArrayOf(0.022, 0.014, 0.009, 0.006)
        val rnd = Random(7)
        for (i in out.indices) {
            val t = i.toDouble() / sr
            var v = 0.0
            for (m in modes.indices) v += gains[m] * exp(-t / decays[m]) * sin(2 * PI * modes[m] * t)
            if (t < 0.003) v += (rnd.nextDouble() * 2 - 1) * (1 - t / 0.003) * 0.6
            out[i] = (v * amp * 0.5).toFloat()
        }
        return out
    }

    /** Rustling leaves: band-passed noise with random gusts. */
    private fun rustle(dur: Double, amp: Double, seed: Int): FloatArray {
        val out = buf(dur)
        val rnd = Random(seed)
        val bp = Biquad.bandPass(sr, 4200.0, 0.9)
        val gusts = DoubleArray(8) { rnd.nextDouble() }
        for (i in out.indices) {
            val t = i.toDouble() / dur / sr
            val gi = (t * gusts.size).toInt().coerceAtMost(gusts.size - 1)
            val gust = 0.4 + 0.6 * gusts[gi]
            val env = sin(PI * t).let { it * it }
            val crackle = if (rnd.nextDouble() < 0.02) rnd.nextDouble() * 3 else 1.0
            out[i] = (bp.process(rnd.nextDouble() * 2 - 1) * env * gust * crackle * amp).toFloat()
        }
        return out
    }

    /** Low growl: buzzy saw with vibrato and tremolo through a low-pass. */
    private fun growl(dur: Double, amp: Double): FloatArray {
        val out = buf(dur)
        val lp = Biquad.lowPass(sr, 700.0, 1.2)
        val rnd = Random(3)
        var phase = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / sr
            val f = 92 + 14 * sin(2 * PI * 5.5 * t) - 30 * t
            phase += f / sr
            val saw = 2 * (phase - kotlin.math.floor(phase)) - 1
            val trem = 0.65 + 0.35 * sin(2 * PI * 23 * t)
            val env = minOf(1.0, t / 0.04) * exp(-t * 3.2)
            out[i] = (lp.process(saw + 0.25 * (rnd.nextDouble() * 2 - 1)) * trem * env * amp).toFloat()
        }
        return out
    }

    /** Hawk screech: FM chirp falling in pitch, with a rough edge. */
    private fun screech(dur: Double, amp: Double): FloatArray {
        val out = buf(dur)
        var ph = 0.0
        val start = 0.12
        for (i in out.indices) {
            val t = i.toDouble() / sr - start
            if (t < 0) continue
            val k = t / (dur - start)
            val f = 2900 - 1300 * k
            ph += f / sr
            val mod = sin(2 * PI * 270 * t) * 2.2
            val v = sin(2 * PI * ph + mod) + 0.3 * sin(4 * PI * ph)
            val env = minOf(1.0, t / 0.03) * (1 - k).coerceAtLeast(0.0).let { it * it }
            out[i] = (v * env * amp).toFloat()
        }
        return out
    }

    private fun thud(dur: Double, amp: Double): FloatArray {
        val out = buf(dur)
        val rnd = Random(11)
        val lp = Biquad.lowPass(sr, 400.0, 0.8)
        for (i in out.indices) {
            val t = i.toDouble() / sr
            val f = 150 - 60 * t / dur
            val v = sin(2 * PI * f * t) * exp(-t * 18) + lp.process(rnd.nextDouble() * 2 - 1) * exp(-t * 40) * 0.8
            out[i] = (v * amp).toFloat()
        }
        return out
    }

    /** Marimba: fundamental + 4th partial, soft mallet attack. */
    private fun marimbaArp(freqs: DoubleArray, step: Double, dur: Double, amp: Double): FloatArray {
        val out = buf(dur)
        for ((n, f) in freqs.withIndex()) {
            val off = (n * step * sr).toInt()
            for (i in off until out.size) {
                val t = (i - off).toDouble() / sr
                val env = minOf(1.0, t / 0.004) * exp(-t * 4.5)
                val v = sin(2 * PI * f * t) + 0.25 * sin(2 * PI * f * 3.93 * t) * exp(-t * 18)
                out[i] += (v * env * amp / freqs.size * 1.6).toFloat()
            }
        }
        return out
    }

    private fun bells(freqs: DoubleArray, step: Double, dur: Double, amp: Double): FloatArray {
        val out = buf(dur)
        for ((n, f) in freqs.withIndex()) {
            val off = (n * step * sr).toInt()
            for (i in off until out.size) {
                val t = (i - off).toDouble() / sr
                val env = minOf(1.0, t / 0.002) * exp(-t * 5.0)
                val v = sin(2 * PI * f * t) + 0.4 * sin(2 * PI * f * 2.76 * t) * exp(-t * 9)
                out[i] += (v * env * amp).toFloat()
            }
        }
        return out
    }

    /** Harp: Karplus-Strong plucked strings rolled as an arpeggio. */
    private fun harp(freqs: DoubleArray, step: Double, dur: Double, amp: Double): FloatArray {
        val out = buf(dur)
        val rnd = Random(21)
        for ((n, f) in freqs.withIndex()) {
            val off = (n * step * sr).toInt()
            val len = (sr / f).toInt().coerceAtLeast(2)
            val ring = DoubleArray(len) { rnd.nextDouble() * 2 - 1 }
            var idx = 0
            var prev = 0.0
            for (i in off until out.size) {
                val cur = ring[idx]
                val next = ring[(idx + 1) % len]
                ring[idx] = 0.4985 * (cur + next) + 0.001 * prev
                prev = cur
                idx = (idx + 1) % len
                val t = (i - off).toDouble() / sr
                out[i] += (cur * amp * 0.45 * exp(-t * 0.9)).toFloat()
            }
        }
        // gentle fade-out
        val fade = (0.4 * sr).toInt()
        for (k in 0 until fade) out[out.size - 1 - k] *= k.toFloat() / fade
        return out
    }

    private fun writeWav(f: File, data: FloatArray) {
        var peak = 0f
        for (v in data) peak = maxOf(peak, kotlin.math.abs(v))
        val norm = if (peak > 0.95f) 0.95f / peak else 1f
        DataOutputStream(FileOutputStream(f).buffered()).use { o ->
            val bytes = data.size * 2
            fun le32(v: Int) { o.write(v and 0xFF); o.write(v shr 8 and 0xFF); o.write(v shr 16 and 0xFF); o.write(v shr 24 and 0xFF) }
            fun le16(v: Int) { o.write(v and 0xFF); o.write(v shr 8 and 0xFF) }
            o.writeBytes("RIFF"); le32(36 + bytes); o.writeBytes("WAVE")
            o.writeBytes("fmt "); le32(16); le16(1); le16(1); le32(sr); le32(sr * 2); le16(2); le16(16)
            o.writeBytes("data"); le32(bytes)
            for (v in data) le16((v * norm * 32767).toInt().coerceIn(-32768, 32767))
        }
    }
}

/** RBJ biquad filter. */
private class Biquad(val b0: Double, val b1: Double, val b2: Double, val a1: Double, val a2: Double) {
    private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0
    fun process(x: Double): Double {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x; y2 = y1; y1 = y
        return y
    }

    companion object {
        fun lowPass(sr: Int, f: Double, q: Double): Biquad {
            val w = 2 * PI * f / sr; val al = sin(w) / (2 * q); val c = kotlin.math.cos(w); val a0 = 1 + al
            return Biquad((1 - c) / 2 / a0, (1 - c) / a0, (1 - c) / 2 / a0, -2 * c / a0, (1 - al) / a0)
        }

        fun bandPass(sr: Int, f: Double, q: Double): Biquad {
            val w = 2 * PI * f / sr; val al = sin(w) / (2 * q); val c = kotlin.math.cos(w); val a0 = 1 + al
            return Biquad(al / a0, 0.0, -al / a0, -2 * c / a0, (1 - al) / a0)
        }
    }
}
