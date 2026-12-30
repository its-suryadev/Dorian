package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import android.os.Build
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.data.model.Track
import com.example.ui.theme.LocalRetroPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val DeepCinematicBase = Color(0xFF0A0A10)
private val GlassDarkBase = Color(0xFF101018)
private val GlassFill = GlassDarkBase.copy(alpha = 0.80f)
private val GlassBorder = Color.White.copy(alpha = 0.16f)

private val CachedFrostGrainTile: ImageBitmap by lazy { generateFilmGrainTile(128, 128) }

/**
 * Full-viewport deep dark (#0B0B14) animated mesh gradient backdrop with 3 softly diffused
 * radial gradient orbs (warm amber, deep violet, midnight indigo blended with active cover hues)
 * drifting on a continuous 12–16s loop with gentle scale pulsing synced to [isPlaying].
 * Pauses gracefully without snapping back when playback pauses.
 */
@Composable
fun AnimatedMeshBackground(
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalRetroPalette.current

    // Blend signature warm amber / deep violet / midnight indigo with extracted cover palette
    val targetAmber = if (palette.isExtracted) {
        lerpColor(Color(0xFFD97706), palette.accent, 0.58f)
    } else {
        Color(0xFFD97706)
    }
    val targetViolet = if (palette.isExtracted) {
        lerpColor(Color(0xFF6D28D9), palette.secondaryAccent, 0.45f)
    } else {
        Color(0xFF6D28D9)
    }
    val targetIndigo = if (palette.isExtracted) {
        lerpColor(Color(0xFF1E1B4B), palette.cardSurface, 0.50f)
    } else {
        Color(0xFF1E1B4B)
    }

    val orbWarmAmber by animateColorAsState(
        targetValue = targetAmber,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "orbAmber"
    )
    val orbDeepViolet by animateColorAsState(
        targetValue = targetViolet,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "orbViolet"
    )
    val orbMidnightIndigo by animateColorAsState(
        targetValue = targetIndigo,
        animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
        label = "orbIndigo"
    )

    // Continuous 12s / 14s / 16s phase clock that freezes gracefully when paused
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    val playPulseMix by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "orbPulseMix"
    )

    val grainTile = remember { CachedFrostGrainTile }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B14))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Smooth 12s, 14s, 16s sinusoidal drift angles
            val a1 = elapsedSec * (2f * PI.toFloat() / 12f)
            val a2 = elapsedSec * (2f * PI.toFloat() / 14f)
            val a3 = elapsedSec * (2f * PI.toFloat() / 16f)

            val scalePulse1 = 1f + playPulseMix * 0.08f * sin(a1 * 2f)
            val scalePulse2 = 1f + playPulseMix * 0.09f * cos(a2 * 2f)
            val scalePulse3 = 1f + playPulseMix * 0.07f * sin(a3 * 1.5f)

            // Orb 1: Warm Amber (upper-right / drift 12s)
            val c1 = Offset(
                x = w * (0.76f + 0.16f * sin(a1)),
                y = h * (0.24f + 0.14f * cos(a1))
            )
            val r1 = w * 0.92f * scalePulse1
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbWarmAmber.copy(alpha = 0.22f + 0.08f * playPulseMix), Color.Transparent),
                    center = c1,
                    radius = r1
                ),
                radius = r1,
                center = c1
            )

            // Orb 2: Deep Violet (mid-left / drift 14s)
            val c2 = Offset(
                x = w * (0.22f + 0.18f * cos(a2)),
                y = h * (0.48f + 0.14f * sin(a2))
            )
            val r2 = w * 0.96f * scalePulse2
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbDeepViolet.copy(alpha = 0.28f + 0.08f * playPulseMix), Color.Transparent),
                    center = c2,
                    radius = r2
                ),
                radius = r2,
                center = c2
            )

            // Orb 3: Midnight Indigo (lower-center / drift 16s)
            val c3 = Offset(
                x = w * (0.50f + 0.20f * sin(a3 + 1.1f)),
                y = h * (0.82f + 0.10f * cos(a3))
            )
            val r3 = w * 1.12f * scalePulse3
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orbMidnightIndigo.copy(alpha = 0.65f), Color.Transparent),
                    center = c3,
                    radius = r3
                ),
                radius = r3,
                center = c3
            )

            // Soft vignette keeping edges deep and text ultra-crisp
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.22f),
                    0.5f to Color.Transparent,
                    1f to Color(0xFF0A0A10).copy(alpha = 0.80f)
                )
            )

            // Subtle photographic film-grain overlay
            val tileW = grainTile.width
            val tileH = grainTile.height
            if (tileW > 0 && tileH > 0) {
                var x = 0
                while (x < w.toInt()) {
                    var y = 0
                    while (y < h.toInt()) {
                        drawImage(
                            image = grainTile,
                            dstOffset = IntOffset(x, y),
                            dstSize = IntSize(tileW, tileH),
                            alpha = 0.055f
                        )
                        y += tileH
                    }
                    x += tileW
                }
            }
        }

        content()
    }
}

private fun generateFilmGrainTile(width: Int, height: Int): ImageBitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val rng = Random(42)
    val pixels = IntArray(width * height)
    for (i in pixels.indices) {
        val lum = rng.nextInt(256)
        pixels[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
    }
    bmp.setPixels(pixels, 0, width, 0, 0, width, height)
    return bmp.asImageBitmap()
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}

/**
 * Flagship frosted blur-glass surface that samples a live [backdropLayer] (when provided)
 * through a hardware-accelerated Gaussian [BlurEffect] on Android 12+, layered beneath
 * dense smoked obsidian frost, subtle tactile film grain, a top specular sheen, and a
 * crisp beveled vertical-gradient hairline border. Never looks plain/clear transparent.
 */
@Composable
fun BlurGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    blurRadius: Dp = 32.dp,
    tintColor: Color = Color(0xFF0E0E16),
    tintAlpha: Float = 0.72f,
    borderTopAlpha: Float = 0.30f,
    borderBottomAlpha: Float = 0.12f,
    borderWidth: Dp = 0.75.dp,
    shadowElevation: Dp = 18.dp,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    var surfaceOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val frostGrain = remember { CachedFrostGrainTile }
    val hasLiveBackdrop = backdropLayer != null

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                surfaceOriginInRoot = coords.positionInRoot()
            }
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.62f),
                        spotColor = Color.Black.copy(alpha = 0.82f)
                    )
                } else Modifier
            )
            .clip(shape)
    ) {
        // Layer 1: Live hardware-blurred backdrop content when available
        if (hasLiveBackdrop && backdropLayer != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.graphicsLayer {
                                val blurPx = blurRadius.toPx()
                                renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                                clip = true
                                this.shape = shape
                            }
                        } else Modifier
                    )
                    .drawBehind {
                        if (backdropLayer.size.width > 0 && backdropLayer.size.height > 0) {
                            val ox = backdropOriginInRoot.x - surfaceOriginInRoot.x
                            val oy = backdropOriginInRoot.y - surfaceOriginInRoot.y
                            translate(left = ox, top = oy) {
                                drawLayer(backdropLayer)
                            }
                        }
                    }
            )
        }

        // Layer 2: Dense frosted smoked-glass tint (higher opacity on API < 31 or without layer)
        val effectiveAlpha = when {
            hasLiveBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> tintAlpha
            hasLiveBackdrop -> (tintAlpha + 0.14f).coerceAtMost(0.92f)
            else -> (tintAlpha + 0.08f).coerceAtMost(0.92f)
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to tintColor.copy(alpha = (effectiveAlpha - 0.06f).coerceAtLeast(0.50f)),
                        0.45f to tintColor.copy(alpha = effectiveAlpha),
                        1.0f to Color(0xFF07070D).copy(alpha = (effectiveAlpha + 0.08f).coerceAtMost(0.94f))
                    ),
                    shape
                )
        )

        // Layer 3: Subtle frosted micro-grain & vertical specular glass sheen
        Canvas(modifier = Modifier.matchParentSize()) {
            val tileW = frostGrain.width
            val tileH = frostGrain.height
            if (tileW > 0 && tileH > 0) {
                var x = 0
                while (x < size.width.toInt()) {
                    var y = 0
                    while (y < size.height.toInt()) {
                        drawImage(
                            image = frostGrain,
                            dstOffset = IntOffset(x, y),
                            dstSize = IntSize(tileW, tileH),
                            alpha = 0.042f
                        )
                        y += tileH
                    }
                    x += tileW
                }
            }
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.13f),
                    0.28f to Color.White.copy(alpha = 0.03f),
                    0.75f to Color.Transparent,
                    1.0f to Color.White.copy(alpha = 0.04f)
                )
            )
        }

        // Layer 4: Crisp beveled glass rim border
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = borderWidth,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = borderTopAlpha),
                        0.42f to Color.White.copy(alpha = 0.12f),
                        1.0f to Color.White.copy(alpha = borderBottomAlpha)
                    ),
                    shape = shape
                )
        )

        content()
    }
}

/**
 * Dense frosted dark blur-glass container with 24.dp outer radius, micro grain,
 * specular sheen, and beveled hairline inner border (never raw see-through transparent).
 */
@Composable
fun FrostedGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    fillAlpha: Float = 0.78f,
    borderAlpha: Float = 0.22f,
    borderWidth: Dp = 0.75.dp,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    content: @Composable BoxScope.() -> Unit
) {
    // Normalize legacy tiny fillAlpha values (e.g. 0.05f) into rich frosted density
    val denseAlpha = if (fillAlpha < 0.45f) 0.76f else fillAlpha
    BlurGlassSurface(
        modifier = modifier,
        cornerRadius = cornerRadius,
        blurRadius = 30.dp,
        tintColor = Color(0xFF12121D),
        tintAlpha = denseAlpha,
        borderTopAlpha = (borderAlpha + 0.08f).coerceAtMost(0.36f),
        borderBottomAlpha = (borderAlpha * 0.65f).coerceAtLeast(0.10f),
        borderWidth = borderWidth,
        shadowElevation = 10.dp,
        backdropLayer = backdropLayer,
        backdropOriginInRoot = backdropOriginInRoot,
        content = content
    )
}

/**
 * Pill-shaped progress bar that smoothly thickens while dragging with a glowing thumb indicator.
 */
@Composable
fun PillProgressBar(
    fraction: Float,
    onSeekFractionFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onDragFractionChanged: ((Float?) -> Unit)? = null
) {
    val palette = LocalRetroPalette.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }

    val activeFraction = if (isDragging) dragFraction else fraction.coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 5.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pillTrackHeight"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pillThumb"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeekFractionFinished(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragFraction = frac
                        onDragFractionChanged?.invoke(frac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragFraction = frac
                        onDragFractionChanged?.invoke(frac)
                    },
                    onDragEnd = {
                        onSeekFractionFinished(dragFraction)
                        isDragging = false
                        onDragFractionChanged?.invoke(null)
                    },
                    onDragCancel = {
                        isDragging = false
                        onDragFractionChanged?.invoke(null)
                    }
                )
            }
            .testTag("np_scrub_slider"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val hPx = trackHeight.toPx()
            val yTop = (size.height - hPx) / 2f
            val corner = CornerRadius(hPx / 2f, hPx / 2f)

            // Base frosted track
            drawRoundRect(
                color = Color.White.copy(alpha = 0.20f),
                topLeft = Offset(0f, yTop),
                size = Size(size.width, hPx),
                cornerRadius = corner
            )

            // Active glowing progress fill
            val fillW = (size.width * activeFraction).coerceAtLeast(hPx)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.88f), Color.White, palette.accent)
                ),
                topLeft = Offset(0f, yTop),
                size = Size(fillW.coerceAtMost(size.width), hPx),
                cornerRadius = corner
            )

            // Glowing thumb indicator on drag
            val tRadiusPx = thumbRadius.toPx()
            if (tRadiusPx > 0.5f) {
                val thumbX = (size.width * activeFraction).coerceIn(tRadiusPx, size.width - tRadiusPx)
                val center = Offset(thumbX, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(palette.accent.copy(alpha = 0.65f), Color.Transparent),
                        center = center,
                        radius = tRadiusPx * 2.1f
                    ),
                    radius = tRadiusPx * 2.1f,
                    center = center
                )
                drawCircle(
                    color = Color.White,
                    radius = tRadiusPx,
                    center = center
                )
            }
        }
    }
}

/**
 * Pure waves-only audio-reactive seekbar: centered symmetric vertical waveform bars that
 * dance organically while playing and settle into a calm flat wave when paused, with
 * crisp drag/tap scrubbing and elapsed + total time labels directly beneath.
 */
@Composable
fun WaveformProgressBar(
    fraction: Float,
    isPlaying: Boolean,
    seedKey: String,
    onSeekFractionFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    displayedTimeMs: Long = 0L,
    durationMs: Long = 0L,
    onDragFractionChanged: ((Float?) -> Unit)? = null
) {
    val palette = LocalRetroPalette.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val activeFraction = if (isDragging) dragFraction else fraction.coerceIn(0f, 1f)
    val accentWave = Color.White
    val glowWave = palette.secondaryAccent

    val bars = remember(seedKey) {
        val rng = Random(seedKey.hashCode())
        List(44) { idx ->
            val env = sin((idx.toDouble() / 43.0) * PI).toFloat()
            val ridge = (0.28f + 0.72f * rng.nextFloat()) * (0.42f + 0.58f * env)
            ridge.coerceIn(0.18f, 1.0f)
        }
    }

    val waveActivity by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.18f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 130f),
        label = "waveActivity"
    )
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.20f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "waveDragScale"
    )

    var wavePhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    wavePhase += dt * 4.4f
                }
                lastNanos = frameNanos
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(seedKey) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekFractionFinished(frac)
                    }
                }
                .pointerInput(seedKey) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragFraction = frac
                            onDragFractionChanged?.invoke(frac)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            dragFraction = frac
                            onDragFractionChanged?.invoke(frac)
                        },
                        onDragEnd = {
                            onSeekFractionFinished(dragFraction)
                            isDragging = false
                            onDragFractionChanged?.invoke(null)
                        },
                        onDragCancel = {
                            isDragging = false
                            onDragFractionChanged?.invoke(null)
                        }
                    )
                }
                .testTag("np_scrub_slider"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                val count = bars.size
                val slot = size.width / count.toFloat()
                val barW = (slot * 0.44f).coerceIn(2.2.dp.toPx(), 4.2.dp.toPx())
                val midY = size.height / 2f
                val maxHalfH = size.height * 0.46f * dragScale.coerceAtMost(1.08f)
                val playheadX = (size.width * activeFraction).coerceIn(0f, size.width)

                bars.forEachIndexed { idx, baseAmp ->
                    val x = idx * slot + (slot - barW) / 2f
                    val centerBarX = x + barW / 2f
                    val isPlayed = centerBarX <= playheadX
                    val distToHead = kotlin.math.abs(centerBarX - playheadX) / (slot * 3.5f)
                    val headBoost = if (isDragging && distToHead < 1f) 1f + (1f - distToHead) * 0.28f else 1f

                    val ripple = 0.68f + 0.32f * sin(wavePhase + idx * 0.52f) *
                        (0.76f + 0.24f * cos(wavePhase * 0.61f - idx * 0.33f))

                    val amp = if (isPlayed) {
                        baseAmp * (waveActivity * ripple + (1f - waveActivity) * 0.26f) * headBoost
                    } else {
                        baseAmp * (0.28f + 0.24f * waveActivity)
                    }
                    val fullH = (amp * maxHalfH * 2f).coerceIn(4.dp.toPx(), size.height * 0.96f)
                    val topY = midY - fullH / 2f

                    val barColor = if (isPlayed) {
                        val t = ((x / size.width) * 0.25f).coerceIn(0f, 0.25f)
                        lerpColor(glowWave, accentWave, 0.68f - t)
                    } else {
                        Color.White.copy(alpha = 0.24f)
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, topY),
                        size = Size(barW, fullH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }

                // Subtle vertical luminous playhead glow right at the active wave crest
                if (isDragging || isPlaying) {
                    val glowR = if (isDragging) 14.dp.toPx() else 9.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDragging) 0.52f else 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(playheadX, midY),
                            radius = glowR
                        ),
                        radius = glowR,
                        center = Offset(playheadX, midY)
                    )
                }
            }
        }

        if (durationMs > 0L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTimeMs(displayedTimeMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.84f)
                    )
                )
                val remainingMs = (durationMs - displayedTimeMs).coerceAtLeast(0L)
                Text(
                    text = "-${formatTimeMs(remainingMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.58f)
                    )
                )
            }
        }
    }
}

/**
 * Tactile Play/Pause button with smooth icon morphing and spring press-scale bounce.
 * Ambient glow pulse settles smoothly when paused.
 */
@Composable
fun TactilePlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp
) {
    val palette = LocalRetroPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "playBounce"
    )

    val pulseTransition = rememberInfiniteTransition(label = "playGlowPulse")
    val activePulseElev by pulseTransition.animateFloat(
        initialValue = 16f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseElev"
    )
    val shadowElev by animateDpAsState(
        targetValue = if (isPlaying) activePulseElev.dp else 8.dp,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "playShadow"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .shadow(
                elevation = shadowElev,
                shape = CircleShape,
                ambientColor = Color(0xFF22D3EE).copy(alpha = if (isPlaying) 0.65f else 0.18f),
                spotColor = palette.accent.copy(alpha = if (isPlaying) 0.72f else 0.22f)
            )
            .clip(CircleShape)
            .background(Color.White)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("np_play_pause_btn"),
        contentAlignment = Alignment.Center
    ) {
        if (isBuffering) {
            CircularProgressIndicator(
                color = Color.Black,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(26.dp)
            )
        } else {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (scaleIn(initialScale = 0.65f, animationSpec = spring(dampingRatio = 0.6f)) + fadeIn(tween(150))) togetherWith
                        (scaleOut(targetScale = 0.65f, animationSpec = tween(120)) + fadeOut(tween(110)))
                },
                label = "playIconMorph"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
    }
}

/**
 * Tactile micro-bounce icon button for Skip, Shuffle, Repeat, and Queue controls.
 * Adds a subtle color-glow halo highlight when toggled active.
 */
@Composable
fun TactileControlIconButton(
    onClick: () -> Unit,
    isActive: Boolean = false,
    activeColor: Color = Color(0xFF22D3EE),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.50f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ctrlBounce"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isActive) 0.22f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "ctrlGlow"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(activeColor.copy(alpha = glowAlpha))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Animated Like/Heart button with pop spring bounce and subtle radiating particle burst when toggled on.
 */
@Composable
fun BurstHeartButton(
    isLiked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    var burstProgress by remember { mutableFloatStateOf(1f) }
    val animatedBurst by animateFloatAsState(
        targetValue = burstProgress,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "heartBurst"
    )
    var prevLiked by remember { mutableStateOf(isLiked) }

    LaunchedEffect(isLiked) {
        if (isLiked && !prevLiked) {
            burstProgress = 0f
            kotlinx.coroutines.delay(16)
            burstProgress = 1f
        }
        prevLiked = isLiked
    }

    val iconScale by animateFloatAsState(
        targetValue = if (isLiked) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "heartScale"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle)
            .testTag("np_like_btn"),
        contentAlignment = Alignment.Center
    ) {
        // Particle Burst Canvas
        if (animatedBurst < 0.98f) {
            Canvas(modifier = Modifier.size(48.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension * 0.48f
                val alpha = (1f - animatedBurst).coerceIn(0f, 1f)
                val count = 8
                for (i in 0 until count) {
                    val angle = (i * (2.0 * PI / count)).toFloat()
                    val dist = maxR * (0.35f + 0.65f * animatedBurst)
                    val dot = Offset(
                        x = center.x + cos(angle) * dist,
                        y = center.y + sin(angle) * dist
                    )
                    drawCircle(
                        color = if (i % 2 == 0) palette.accent.copy(alpha = alpha) else palette.secondaryAccent.copy(alpha = alpha),
                        radius = (3.5.dp.toPx() * (1f - animatedBurst * 0.55f)).coerceAtLeast(1f),
                        center = dot
                    )
                }
            }
        }

        Icon(
            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isLiked) "Unlike song" else "Like song",
            tint = if (isLiked) palette.accent else Color.White.copy(alpha = 0.78f),
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    val pop = if (isLiked && animatedBurst < 0.5f) {
                        1f + (1f - animatedBurst * 2f) * 0.34f
                    } else 1f
                    scaleX = iconScale * pop
                    scaleY = iconScale * pop
                }
        )
    }
}

/**
 * Floating frosted-glass track switcher cards at the bottom of Now Playing that highlight
 * the currently playing track with a smooth spring glow and allow instant track jumping.
 */
@Composable
fun FloatingTrackSwitcherStrip(
    queue: List<Track>,
    currentIndex: Int,
    onSelectTrackIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (queue.size <= 1) return
    val palette = LocalRetroPalette.current

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(queue, key = { idx, t -> "switcher_${idx}_${t.id}" }) { idx, track ->
            val isActive = idx == currentIndex
            val cardScale by animateFloatAsState(
                targetValue = if (isActive) 1.0f else 0.94f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "switcherScale_$idx"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isActive) Color.White.copy(alpha = 0.34f) else GlassBorder,
                animationSpec = tween(320),
                label = "switcherBorder_$idx"
            )
            val bgColor by animateColorAsState(
                targetValue = if (isActive) Color(0xFF1F2030).copy(alpha = 0.90f) else Color(0xFF12121C).copy(alpha = 0.84f),
                animationSpec = tween(320),
                label = "switcherBg_$idx"
            )

            Surface(
                onClick = { onSelectTrackIndex(idx) },
                shape = RoundedCornerShape(24.dp),
                color = bgColor,
                border = BorderStroke(0.75.dp, borderColor),
                shadowElevation = if (isActive) 10.dp else 4.dp,
                modifier = Modifier
                    .width(174.dp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtwork(
                        url = track.artworkUrl,
                        contentDescription = track.title,
                        cornerRadius = 16.dp,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium),
                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.displayArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isActive) palette.accent else Color.White.copy(alpha = 0.45f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
