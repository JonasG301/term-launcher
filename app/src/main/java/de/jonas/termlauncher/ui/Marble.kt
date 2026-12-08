package de.jonas.termlauncher.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import de.jonas.termlauncher.Palette
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Geditherter Marmor: Rauschen + Adern, per 4×4-Bayer-Matrix auf zwei Farben reduziert. */
@Composable
fun DitherMarble(p: Palette, modifier: Modifier = Modifier) {
    val seed = remember { Random.nextFloat() * 1000f }
    val bitmap = remember(p.id) { marble(114, 52, p.bg.toArgb(), p.dither.toArgb(), seed) }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.FillWidth,
        filterQuality = FilterQuality.None,
        modifier = modifier.fillMaxWidth(),
    )
}

private val BAYER = arrayOf(
    intArrayOf(0, 8, 2, 10),
    intArrayOf(12, 4, 14, 6),
    intArrayOf(3, 11, 1, 9),
    intArrayOf(15, 7, 13, 5),
)

private fun hash(x: Float, y: Float): Float {
    val n = sin(x * 127.1f + y * 311.7f) * 43758.547f
    return n - floor(n)
}

private fun noise(x: Float, y: Float): Float {
    val xi = floor(x); val yi = floor(y)
    val xf = x - xi; val yf = y - yi
    val u = xf * xf * (3 - 2 * xf)
    val v = yf * yf * (3 - 2 * yf)
    val a = hash(xi, yi) * (1 - u) + hash(xi + 1, yi) * u
    val b = hash(xi, yi + 1) * (1 - u) + hash(xi + 1, yi + 1) * u
    return a * (1 - v) + b * v
}

private fun turbulence(x: Float, y: Float): Float {
    var t = 0f; var f = 1f; var a = 0.5f
    repeat(5) { t += noise(x * f, y * f) * a; f *= 2; a /= 2 }
    return t
}

private fun marble(w: Int, h: Int, bg: Int, dot: Int, seed: Float): ImageBitmap {
    val pixels = IntArray(w * h)
    for (y in 0 until h) for (x in 0 until w) {
        val fx = x + seed; val fy = y + seed * 0.37f
        val m = abs(sin(fx * 0.045f + fy * 0.11f + turbulence(fx / 18f, fy / 18f) * 6.5f))
        val v = (1 - m).pow(2.2f) * 0.95f + turbulence(fx / 9f + 3f, fy / 9f) * 0.18f
        val threshold = (BAYER[y % 4][x % 4] + 0.5f) / 16f
        pixels[y * w + x] = if (v > threshold) dot else bg
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}
