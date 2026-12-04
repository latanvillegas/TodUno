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

internal data class LunarTextureState(
    val image: ImageBitmap? = null,
    val finished: Boolean = false,
    val reliefApplied: Boolean = false
)

private data class LunarElevation(val pixels: ByteArray, val width: Int, val height: Int) {
    // Longitude wraps, latitude clamps. Heights are normalized preview samples, not meters.
    private fun value(x: Int, y: Int): Double =
        (pixels[y.coerceIn(0, height - 1) * width + Math.floorMod(x, width)].toInt() and 255).toDouble()

    fun sample(u: Double, v: Double): Double {
        val x = u * width - .5
        val y = v * height - .5
        val ix = kotlin.math.floor(x).toInt()
        val iy = kotlin.math.floor(y).toInt()
        val dx = x - ix
        val dy = y - iy
        val upper = value(ix, iy) * (1.0 - dx) + value(ix + 1, iy) * dx
        val lower = value(ix, iy + 1) * (1.0 - dx) + value(ix + 1, iy + 1) * dx
        return upper * (1.0 - dy) + lower * dy
    }
}

private data class LunarAlbedo(val pixels: IntArray, val width: Int, val height: Int)
private data class LunarMaps(val albedo: LunarAlbedo, val elevation: LunarElevation?)

private object LunarAlbedoCache {
    @Volatile private var cached: LunarMaps? = null

    fun load(context: Context): LunarMaps? = cached ?: synchronized(this) {
        cached ?: loadAlbedo(context)?.let { albedo ->
            LunarMaps(albedo, loadElevation(context)).also { cached = it }
        }
    }

    // Release the full-size decode bitmap before loading the elevation preview.
    private fun loadAlbedo(context: Context): LunarAlbedo? =
        BitmapFactory.decodeResource(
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
                    LunarAlbedo(pixels, bitmap.width, bitmap.height)
                }
            } finally {
                bitmap.recycle()
            }
        }

    private fun loadElevation(context: Context): LunarElevation? = try {
        BitmapFactory.decodeResource(context.resources, R.drawable.lunar_lola_elevation,
            BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            })?.let { bitmap ->
            try {
                if (bitmap.width != 1024 || bitmap.height != 512) null
                else {
                    val samples = ByteArray(bitmap.width * bitmap.height)
                    val row = IntArray(bitmap.width)
                    for (y in 0 until bitmap.height) {
                        bitmap.getPixels(row, 0, bitmap.width, 0, y, bitmap.width, 1)
                        for (x in row.indices) {
                            samples[y * bitmap.width + x] = ((row[x] ushr 16) and 255).toByte()
                        }
                    }
                    LunarElevation(samples, bitmap.width, bitmap.height)
                }
            } finally {
                bitmap.recycle()
            }
        }
    } catch (_: Exception) {
        null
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

/**
 * Bounded normal perturbation from preview-height gradients. The gain is artistic,
 * not a conversion to physical slope. Keep the geometric night side unilluminated.
 */
internal fun lunarReliefIncidence(mu: Double, eastSun: Double, northSun: Double,
    eastDifference: Double, northDifference: Double, polarFade: Double): Double {
    if (mu <= 0.0) return mu
    val fade = polarFade.coerceIn(0.0, 1.0)
    val east = (eastDifference * .006).coerceIn(-.28, .28) * fade
    val north = (northDifference * .006).coerceIn(-.28, .28) * fade
    return ((mu - east * eastSun - north * northSun) /
        sqrt(1.0 + east * east + north * north)).coerceIn(0.0, 1.0)
}

/** Artistic blue/gold color grading of the existing projected albedo, not a physical color model.
 * The illumination mask, relief, geometry and alpha remain independent of this palette. */
internal fun lunarDisplayRgb(rgb: Int, brightness: Double, incidence: Double): Int {
    val amount = ((incidence.coerceAtLeast(0.0)) / .18).coerceIn(0.0, 1.0)
    fun channel(shift: Int, nightOffset: Double, nightGain: Double, dayGain: Double): Int {
        val gray = ((rgb ushr shift) and 255) * brightness
        val night = nightOffset + gray * nightGain
        val day = gray * dayGain
        return (night + (day - night) * amount).roundToInt().coerceIn(0, 255)
    }
    return (channel(16, 12.0, .55, 1.18) shl 16) or
        (channel(8, 24.0, .80, .91) shl 8) or channel(0, 49.0, 1.2, .49)
}

/** The production renderer is also exercised by release-variant resource tests. */
internal suspend fun renderLunarTexture(
    context: Context,
    phaseFraction: Double,
    illuminationPercent: Double,
    northern: Boolean,
    compact: Boolean = false
): LunarTextureState {
    return try {
        withContext(Dispatchers.Default) {
            val maps = LunarAlbedoCache.load(context)
                ?: return@withContext LunarTextureState(finished = true)
            val map = maps.albedo
            val elevation = maps.elevation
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
                    val mapX = x * direction
                    val mapY = y * direction
                    val u = .5 + atan2(mapX, z) / (2.0 * PI)
                    val v = .5 - asin(mapY.coerceIn(-1.0, 1.0)) / PI
                    val sx = (u * map.width - .5).roundToInt().coerceIn(0, map.width - 1)
                    val sy = (v * map.height - .5).roundToInt().coerceIn(0, map.height - 1)
                    val rgb = map.pixels[sy * map.width + sx]
                    val mu = x * sunX + z * sunZ
                    val cosLatitude = sqrt((1.0 - mapY * mapY).coerceAtLeast(0.0))
                    val incidence = if (elevation != null && mu > 0.0 && cosLatitude > .04) {
                        val du = 1.0 / elevation.width
                        val dv = 1.0 / elevation.height
                        val eastDifference = elevation.sample(u + du, v) - elevation.sample(u - du, v)
                        val northDifference = elevation.sample(u, v - dv) - elevation.sample(u, v + dv)
                        // Project sunlight onto geographic east/north tangents.
                        val mapSunX = sunX * direction
                        val eastSun = (z * mapSunX - mapX * sunZ) / cosLatitude
                        val northSun = -mapY * (mapX * mapSunX + z * sunZ) / cosLatitude
                        lunarReliefIncidence(mu, eastSun, northSun, eastDifference,
                            northDifference, (cosLatitude / .25).coerceIn(0.0, 1.0))
                    } else mu
                    val brightness = lunarTextureBrightness(incidence, z)
                    val alpha = ((1.0 - sqrt(r2)) * size * .5).coerceIn(0.0, 1.0)
                    result[row * size + col] = ((alpha * 255).roundToInt() shl 24) or
                        lunarDisplayRgb(rgb, brightness, incidence)
                }
            }
            LunarTextureState(
                image = Bitmap.createBitmap(result, size, size, Bitmap.Config.ARGB_8888).asImageBitmap(),
                finished = true,
                reliefApplied = elevation != null
            )
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        LunarTextureState(finished = true)
    }
}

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
            value = renderLunarTexture(context, phaseFraction, illuminationPercent, northern, compact)
        }
    }
}
