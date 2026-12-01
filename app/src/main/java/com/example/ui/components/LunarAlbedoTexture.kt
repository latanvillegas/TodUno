package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class LunarTextureState(val image: ImageBitmap? = null, val finished: Boolean = false)

private data class LunarAlbedo(val pixels: IntArray, val width: Int, val height: Int)

private object LunarAlbedoCache {
    @Volatile private var cached: LunarAlbedo? = null

    fun load(context: Context): LunarAlbedo? = cached ?: synchronized(this) {
        cached ?: BitmapFactory.decodeResource(
            context.resources, R.drawable.lunar_lroc_albedo,
            BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )?.let { bitmap ->
            try {
                if (bitmap.width != 2048 || bitmap.height != 1024) null
                else {
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    LunarAlbedo(pixels, bitmap.width, bitmap.height).also { cached = it }
                }
            } finally {
                bitmap.recycle()
            }
        }
    }
}

/** Fixed near-side orthographic projection, north up before hemisphere rotation. */
internal fun lunarMapCoordinates(x: Double, y: Double, z: Double): Pair<Double, Double> =
    (0.5 + atan2(x, z) / (2.0 * PI)) to
        (0.5 - asin(y.coerceIn(-1.0, 1.0)) / PI)

/** Approximate lunar photometry, with faint illustrative earthshine on the night side. */
internal fun lunarTextureBrightness(mu: Double, emission: Double): Double =
    if (mu <= 0.0) .035
    else .035 + .965 * (2.0 * mu / (mu + emission.coerceAtLeast(.001))).coerceIn(0.0, 1.0)

/** CPU-only projection, performed once per selected phase, never during drawing. */
@Composable
internal fun rememberLunarTexture(
    phaseFraction: Double,
    illuminationPercent: Double,
    northern: Boolean,
    compact: Boolean = false
): State<LunarTextureState> {
    val context = LocalContext.current.applicationContext
    return key(context, phaseFraction, illuminationPercent, northern, compact) {
        produceState(initialValue = LunarTextureState()) {
            val image = try {
                withContext(Dispatchers.Default) {
                    val map = LunarAlbedoCache.load(context) ?: return@withContext null
                    val size = if (compact) 128 else 512
                    val result = IntArray(size * size)
                    val direction = if (northern) 1.0 else -1.0
                    val sunZ = 2.0 * lunarIlluminatedFraction(phaseFraction, illuminationPercent) - 1.0
                    val sunX = lunarLimbSign(phaseFraction, northern) *
                        sqrt((1.0 - sunZ * sunZ).coerceAtLeast(0.0))
                    for (row in 0 until size) {
                        ensureActive()
                        val y = 1.0 - (row + .5) * 2.0 / size
                        for (col in 0 until size) {
                            val x = (col + .5) * 2.0 / size - 1.0
                            val r2 = x * x + y * y
                            if (r2 >= 1.0) continue
                            val z = sqrt(1.0 - r2)
                            // The global map is centered at lunar longitude zero.
                            val (u, v) = lunarMapCoordinates(x * direction, y * direction, z)
                            val sx = (u * (map.width - 1)).roundToInt().coerceIn(0, map.width - 1)
                            val sy = (v * (map.height - 1)).roundToInt().coerceIn(0, map.height - 1)
                            val rgb = map.pixels[sy * map.width + sx]
                            val brightness = lunarTextureBrightness(x * sunX + z * sunZ, z)
                            val alpha = ((1.0 - sqrt(r2)) * size * .5).coerceIn(0.0, 1.0)
                            fun channel(shift: Int): Int =
                                (((rgb ushr shift) and 255) * brightness).roundToInt().coerceIn(0, 255)
                            result[row * size + col] = ((alpha * 255).roundToInt() shl 24) or
                                (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
                        }
                    }
                    Bitmap.createBitmap(result, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            value = LunarTextureState(image = image, finished = true)
        }
    }
}
