package com.maximasoft.ecosystemsudoku.ui.art

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.roundToInt

/** Rendered pictures from assets/pix, decoded once; mip maps keep them crisp when drawn small. */
object Pics {
    private lateinit var app: Context
    private val cache = HashMap<String, ImageBitmap?>()

    fun init(c: Context) { app = c.applicationContext }

    fun get(name: String): ImageBitmap? = cache.getOrPut(name) {
        try {
            app.assets.open("pix/$name.webp").use { BitmapFactory.decodeStream(it) }?.also { it.setHasMipMap(true) }?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    fun DrawScope.pic(name: String, topLeft: Offset, size: Size, alpha: Float = 1f, filter: ColorFilter? = null) {
        val b = get(name) ?: return
        if (size.width < 1f || size.height < 1f) return
        drawImage(
            b, IntOffset.Zero, IntSize(b.width, b.height), IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
            IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha.coerceIn(0f, 1f), colorFilter = filter, filterQuality = FilterQuality.Medium,
        )
    }

    /** Fills the canvas, cropping the longer side. */
    fun DrawScope.cover(name: String) {
        val b = get(name) ?: return
        val k = max(size.width / b.width, size.height / b.height)
        val s = Size(b.width * k, b.height * k)
        pic(name, Offset((size.width - s.width) / 2f, (size.height - s.height) / 2f), s)
    }
}
