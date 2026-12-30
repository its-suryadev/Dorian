package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.model.RetroPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object PaletteExtractor {

    suspend fun extractFromUrl(context: Context, imageUrl: String): RetroPalette =
        withContext(Dispatchers.IO) {
            if (imageUrl.isBlank()) return@withContext RetroPalette.Default
            runCatching {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(96, 96)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable
                    ?.let { (it as? BitmapDrawable)?.bitmap }
                    ?: return@withContext RetroPalette.Default
                extractFromBitmap(bitmap)
            }.getOrDefault(RetroPalette.Default)
        }

    fun extractFromBitmap(source: Bitmap): RetroPalette {
        val scaled = Bitmap.createScaledBitmap(source, 48, 48, true)
        val width = scaled.width
        val height = scaled.height
        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)

        // Bucket colors into 24 hue bins (15 degrees each) weighted by saturation & mid-value
        val binWeight = FloatArray(24)
        val binSumR = FloatArray(24)
        val binSumG = FloatArray(24)
        val binSumB = FloatArray(24)

        var totalR = 0f
        var totalG = 0f
        var totalB = 0f
        var totalCount = 0

        val hsv = FloatArray(3)
        for (pixel in pixels) {
            val a = (pixel ushr 24) and 0xFF
            if (a < 180) continue
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            totalR += r
            totalG += g
            totalB += b
            totalCount++

            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            if (sat < 0.14f || value < 0.10f || value > 0.96f) continue
            val bin = ((hue / 15f).toInt()).coerceIn(0, 23)
            val weight = (sat * sat) * (1f - abs(value - 0.58f) * 0.65f)
            binWeight[bin] += weight
            binSumR[bin] += r * weight
            binSumG[bin] += g * weight
            binSumB[bin] += b * weight
        }

        if (totalCount == 0) return RetroPalette.Default

        // Find dominant hue bucket
        var primaryBin = -1
        var maxWeight = 0f
        for (i in 0 until 24) {
            if (binWeight[i] > maxWeight) {
                maxWeight = binWeight[i]
                primaryBin = i
            }
        }

        // Fallback for mostly monochrome/sepia covers
        if (primaryBin == -1 || maxWeight < 1f) {
            val avgR = (totalR / totalCount).toInt().coerceIn(0, 255)
            val avgG = (totalG / totalCount).toInt().coerceIn(0, 255)
            val avgB = (totalB / totalCount).toInt().coerceIn(0, 255)
            val baseColor = android.graphics.Color.rgb(avgR, avgG, avgB)
            return buildRetroPalette(baseColor, shiftHue(baseColor, 38f))
        }

        val dominantColor = android.graphics.Color.rgb(
            (binSumR[primaryBin] / binWeight[primaryBin]).toInt().coerceIn(0, 255),
            (binSumG[primaryBin] / binWeight[primaryBin]).toInt().coerceIn(0, 255),
            (binSumB[primaryBin] / binWeight[primaryBin]).toInt().coerceIn(0, 255)
        )

        // Find best contrasting second hue bucket (>= 45 degrees apart)
        var secondaryBin = -1
        var secondWeight = 0f
        for (i in 0 until 24) {
            val diff = min(abs(i - primaryBin), 24 - abs(i - primaryBin))
            if (diff >= 3 && binWeight[i] > secondWeight) {
                secondWeight = binWeight[i]
                secondaryBin = i
            }
        }

        val secondaryColor = if (secondaryBin != -1 && secondWeight > maxWeight * 0.16f) {
            android.graphics.Color.rgb(
                (binSumR[secondaryBin] / binWeight[secondaryBin]).toInt().coerceIn(0, 255),
                (binSumG[secondaryBin] / binWeight[secondaryBin]).toInt().coerceIn(0, 255),
                (binSumB[secondaryBin] / binWeight[secondaryBin]).toInt().coerceIn(0, 255)
            )
        } else {
            // Analogous retro split when artwork is monochromatic
            shiftHue(dominantColor, 42f)
        }

        return buildRetroPalette(dominantColor, secondaryColor)
    }

    private fun buildRetroPalette(dominantRgb: Int, secondaryRgb: Int): RetroPalette {
        val bgHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(dominantRgb, bgHsv)

        // Primary surface: rich deep tone tinted unmistakably by the cover's dominant hue
        val surfaceColor = hsvColor(
            h = bgHsv[0],
            s = bgHsv[1].coerceIn(0.30f, 0.62f),
            v = 0.14f
        )
        val cardColor = hsvColor(
            h = bgHsv[0],
            s = bgHsv[1].coerceIn(0.28f, 0.56f),
            v = 0.23f
        )
        val outlineColor = hsvColor(
            h = bgHsv[0],
            s = bgHsv[1].coerceIn(0.26f, 0.48f),
            v = 0.36f
        )

        // Accent color: vibrant retro-tuned dominant hue
        val accentHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(dominantRgb, accentHsv)
        val accent = hsvColor(
            h = accentHsv[0],
            s = accentHsv[1].coerceIn(0.48f, 0.82f),
            v = max(accentHsv[2], 0.88f).coerceAtMost(0.98f)
        )

        val secHsv = FloatArray(3)
        android.graphics.Color.colorToHSV(secondaryRgb, secHsv)
        val secondaryAccent = hsvColor(
            h = secHsv[0],
            s = secHsv[1].coerceIn(0.42f, 0.80f),
            v = max(secHsv[2], 0.80f).coerceAtMost(0.96f)
        )

        val onAccent = if (accent.luminance() > 0.42f) Color(0xFF15100D) else Color(0xFFFAF3E8)
        val onSurface = Color(0xFFF8F2EA)
        val mutedInk = hsvColor(
            h = bgHsv[0],
            s = 0.20f,
            v = 0.78f
        )

        return RetroPalette(
            primarySurface = surfaceColor,
            cardSurface = cardColor,
            accent = accent,
            secondaryAccent = secondaryAccent,
            onSurface = onSurface,
            onAccent = onAccent,
            mutedInk = mutedInk,
            outline = outlineColor,
            isExtracted = true
        )
    }

    private fun shiftHue(colorInt: Int, degrees: Float): Int {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colorInt, hsv)
        hsv[0] = (hsv[0] + degrees) % 360f
        if (hsv[0] < 0f) hsv[0] += 360f
        return android.graphics.Color.HSVToColor(hsv)
    }

    private fun hsvColor(h: Float, s: Float, v: Float): Color {
        return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
    }
}
