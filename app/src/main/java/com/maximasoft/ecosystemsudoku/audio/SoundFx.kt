package com.maximasoft.ecosystemsudoku.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.SystemClock
import com.maximasoft.ecosystemsudoku.kit.Pcm
import kotlinx.coroutines.CoroutineScope
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap

/** Every effect; the files are assets/snd/<name>[_n].adp. SP1..SP9 are the voices of the nine species. */
enum class Sfx { TAP, PLACE, NOTE, ERASE, ALERT, DUPLICATE, LINE, HINT, VICTORY, UNDO, CLICK, SP1, SP2, SP3, SP4, SP5, SP6, SP7, SP8, SP9 }

/** Low-latency SoundPool player for the synthesized effects. */
class SoundFx(private val context: Context, @Suppress("unused") private val scope: CoroutineScope) {
    @Volatile var enabled = true
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(12)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val ids = ConcurrentHashMap<Sfx, IntArray>()
    private val ready = ConcurrentHashMap<Int, Boolean>()
    private val lastPlay = LongArray(Sfx.entries.size)
    private val rnd = java.util.Random()

    fun warmUp() {
        pool.setOnLoadCompleteListener { _, id, status -> if (status == 0) ready[id] = true }
        val dir = File(context.cacheDir, "sfx_v2").apply { mkdirs() }
        val app = context.applicationContext
        Thread({
            dir.listFiles()?.forEach { if (!it.name.startsWith("v7_")) it.delete() }
            for (s in Sfx.entries) {
                val n = s.name.lowercase()
                val list = ArrayList<Int>()
                for (k in -1..5) {
                    val name = if (k < 0) n else n + "_" + k
                    try {
                        val f = File(dir, "v7_$name.wav")
                        if (!f.exists() || f.length() < 64) f.writeBytes(wav(Pcm.load(app, name, RATE) ?: continue))
                        list += pool.load(f.absolutePath, 1)
                    } catch (_: Exception) {
                        // A missing effect must never break the game.
                    }
                }
                ids[s] = list.toIntArray()
            }
        }, "sfx-load").start()
    }

    private fun wav(x: ShortArray): ByteArray {
        val b = ByteBuffer.allocate(44 + x.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + x.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        b.putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(x.size * 2)
        for (v in x) b.putShort(v)
        return b.array()
    }

    fun play(s: Sfx, volume: Float = 1f, rate: Float = 1f) {
        if (!enabled) return
        val l = ids[s] ?: return
        if (l.isEmpty()) return
        val id = l[rnd.nextInt(l.size)]
        if (ready[id] != true) return
        val now = SystemClock.uptimeMillis()
        if (now - lastPlay[s.ordinal] < 35) return
        lastPlay[s.ordinal] = now
        val v = volume.coerceIn(0f, 1f)
        pool.play(id, v, v, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    /** The wooden click plus the voice of the species that moved in. */
    fun placed(value: Int) {
        play(Sfx.PLACE)
        play(Sfx.entries[Sfx.SP1.ordinal + value - 1], 0.5f)
    }

    private companion object { const val RATE = 28000 }
}

/** Endless background tune; fades when the screen, the setting or the piece changes. */
class Music(context: Context) {
    private val app = context.applicationContext
    @Volatile var enabled = true
        set(v) { field = v; wake() }
    @Volatile var visible = false
        set(v) { field = v; wake() }
    @Volatile private var want = "m_forest"
    private var thread: Thread? = null
    private val lock = Object()

    fun play(name: String) { want = name; wake() }

    private fun wake() {
        if (enabled && visible && thread == null) thread = Thread(::run, "music").apply { isDaemon = true; start() }
        synchronized(lock) { lock.notifyAll() }
    }

    private fun run() {
        try {
            val rate = 28000
            val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(maxOf(min * 2, 16384)).build()
            var name = ""
            var data = ShortArray(0)
            var pos = 0
            var gain = 0f
            val block = ShortArray(1024)
            while (true) {
                val on = enabled && visible
                if ((!on || name != want) && gain <= 0.001f) {
                    if (!on) {
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
                        synchronized(lock) { if (!(enabled && visible)) lock.wait(4000) }
                        continue
                    }
                    name = want
                    data = Pcm.load(app, name, rate) ?: return
                    pos = 0
                }
                if (track.playState != AudioTrack.PLAYSTATE_PLAYING) track.play()
                val target = if (on && name == want) 0.62f else 0f
                for (i in block.indices) {
                    gain += (target - gain).coerceIn(-0.00012f, 0.00005f)
                    block[i] = (data[pos] * gain).toInt().toShort()
                    if (++pos >= data.size) pos = 0
                }
                if (track.write(block, 0, block.size) < 0) return
            }
        } catch (_: Exception) {
            // no music is better than a crash
        }
    }
}
