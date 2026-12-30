package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.request.ImageRequest
import java.io.File
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PlaybackState
import com.example.data.model.Track
import com.example.ui.theme.LocalRetroPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}

@Composable
fun formatDurationSec(sec: Int): String = formatTimeMs(sec * 1000L)

fun formatFileSize(bytes: Long): String {
    return when {
        bytes <= 0L -> "0 KB"
        bytes < 1024L * 1024L -> "${(bytes / 1024L)} KB"
        else -> "%.1f MB".format(bytes.toFloat() / (1024f * 1024f))
    }
}

fun capitalizeFirstLetter(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    val firstLetterIdx = trimmed.indexOfFirst { it.isLetter() }
    if (firstLetterIdx == -1) return trimmed
    val ch = trimmed[firstLetterIdx]
    return if (ch.isLowerCase()) {
        trimmed.substring(0, firstLetterIdx) + ch.uppercaseChar() + trimmed.substring(firstLetterIdx + 1)
    } else {
        trimmed
    }
}

fun activeLyricSnippet(
    lyricsState: com.example.data.model.LyricsState,
    positionMs: Long,
    showOriginal: Boolean = false
): Pair<String, String>? {
    return when (lyricsState) {
        is com.example.data.model.LyricsState.Synced -> {
            if (lyricsState.lines.isEmpty()) return null
            val idx = lyricsState.lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
            val currentLine = lyricsState.lines[idx]
            val nextLine = lyricsState.lines.getOrNull(idx + 1)
            val current = capitalizeFirstLetter(if (showOriginal) currentLine.originalText else currentLine.text)
            val next = capitalizeFirstLetter(if (showOriginal) nextLine?.originalText.orEmpty() else nextLine?.text.orEmpty())
            current to next
        }
        is com.example.data.model.LyricsState.Plain -> {
            val source = if (showOriginal) lyricsState.originalText else lyricsState.text
            val lines = source.lineSequence().map { capitalizeFirstLetter(it) }.filter { it.isNotEmpty() }.toList()
            if (lines.isEmpty()) null else lines[0] to lines.getOrNull(1).orEmpty()
        }
        else -> null
    }
}

fun resolveArtworkModel(url: String): Any? {
    val clean = url.trim()
    if (clean.isBlank()) return null
    if (clean.startsWith("/")) {
        val f = File(clean)
        return if (f.exists()) f else null
    }
    if (clean.startsWith("file://")) {
        val f = File(clean.removePrefix("file://"))
        return if (f.exists()) f else null
    }
    return when {
        clean.startsWith("//") -> "https:$clean"
        clean.startsWith("http://", ignoreCase = true) -> "https://" + clean.removePrefix("http://").removePrefix("HTTP://")
        else -> clean
    }
        .replace("-50x50.", "-500x500.")
        .replace("-150x150.", "-500x500.")
        .replace("_50x50.", "_500x500.")
        .replace("_150x150.", "_500x500.")
}

@Composable
fun AlbumArtwork(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val palette = LocalRetroPalette.current
    val context = LocalContext.current
    val fallbackPainter = painterResource(R.drawable.img_vinyl_placeholder)
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedModel = remember(url) { resolveArtworkModel(url) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.cardSurface)
            .border(1.dp, palette.outline.copy(alpha = 0.65f), shape)
    ) {
        if (resolvedModel != null && !LocalInspectionMode.current) {
            AsyncImage(
                model = remember(resolvedModel) {
                    ImageRequest.Builder(context)
                        .data(resolvedModel)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = R.drawable.img_vinyl_placeholder,
                contentDescription = contentDescription,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.35f, 0.5f, 0.3f)
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.accent)
            )
        }
    }
}

@Composable
fun RetroBadge(
    label: String,
    modifier: Modifier = Modifier,
    useSecondary: Boolean = false
) {
    val palette = LocalRetroPalette.current
    val tint = if (useSecondary) palette.secondaryAccent else palette.accent
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(0.75.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    eyebrow: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryAccent,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun ShelfTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    Surface(
        onClick = onClick,
        color = if (isCurrent) androidx.compose.ui.graphics.Color(0xFF1E2030).copy(alpha = 0.90f) else androidx.compose.ui.graphics.Color(0xFF12121D).copy(alpha = 0.84f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isCurrent) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.34f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f)
        ),
        shadowElevation = 6.dp,
        modifier = modifier
            .width(152.dp)
            .testTag("shelf_card_${track.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                AlbumArtwork(
                    url = track.artworkUrl,
                    contentDescription = "${track.title} album art",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.primarySurface.copy(alpha = 0.88f))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        EqualizerBars(isPlaying = isPlaying)
                    }
                } else if (track.year.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        RetroBadge(label = track.year, useSecondary = true)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) palette.accent else palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.displayArtist,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TrackListRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    isOfflineSaved: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleOffline: () -> Unit,
    onRemove: (() -> Unit)? = null,
    removeLabel: String = "Remove",
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onPlay,
        color = if (isCurrent) androidx.compose.ui.graphics.Color(0xFF1E2030).copy(alpha = 0.90f) else androidx.compose.ui.graphics.Color(0xFF12121D).copy(alpha = 0.84f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isCurrent) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.32f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f)
        ),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(54.dp)) {
                AlbumArtwork(
                    url = track.artworkUrl,
                    contentDescription = "${track.title} cover",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.primarySurface.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerBars(isPlaying = isPlaying)
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrent) palette.accent else palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isOfflineSaved) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "Saved offline",
                            tint = palette.secondaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = track.displayArtist,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track.durationSec > 0) {
                        Text(
                            text = formatDurationSec(track.durationSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedInk.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_btn_${track.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike song" else "Like song",
                    tint = if (isLiked) palette.secondaryAccent else palette.mutedInk,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_btn_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = palette.mutedInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.cardSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("Add to Queue", color = palette.onSurface) },
                        leadingIcon = { Icon(Icons.Rounded.QueueMusic, null, tint = palette.accent) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist", color = palette.onSurface) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = palette.accent) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (isOfflineSaved) "Remove Offline Copy" else "Save Offline",
                                color = palette.onSurface
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isOfflineSaved) Icons.Rounded.DeleteOutline else Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = palette.secondaryAccent
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleOffline()
                        }
                    )
                    if (onRemove != null) {
                        DropdownMenuItem(
                            text = { Text(removeLabel, color = palette.secondaryAccent) },
                            leadingIcon = { Icon(Icons.Rounded.Close, null, tint = palette.secondaryAccent) },
                            onClick = {
                                menuExpanded = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackState,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit = {},
    modifier: Modifier = Modifier,
    artworkModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    playButtonModifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    lyricsState: com.example.data.model.LyricsState = com.example.data.model.LyricsState.Idle
) {
    val track = playbackState.currentTrack ?: return
    val palette = LocalRetroPalette.current
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val liveLine = remember(lyricsState, playbackState.positionMs) {
        activeLyricSnippet(lyricsState, playbackState.positionMs)?.first
    }

    val density = LocalDensity.current
    val slideUpThresholdPx = with(density) { 44.dp.toPx() }
    val swipeTrackThresholdPx = with(density) { 64.dp.toPx() }
    var rawDragY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var rawDragX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    // +1 when sliding left to Next, -1 when sliding right to Previous
    var skipDirection by remember { androidx.compose.runtime.mutableIntStateOf(1) }

    val animatedDragY by animateFloatAsState(
        targetValue = rawDragY,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "miniSlideUpY"
    )
    val animatedDragX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        label = "miniSlideX"
    )

    BlurGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = animatedDragY.coerceAtMost(0f)
                translationX = animatedDragX * 0.42f
                val pullRatio = (-animatedDragY / with(density) { 120.dp.toPx() }).coerceIn(0f, 1f)
                val liftScale = 1f + pullRatio * 0.03f
                scaleX = liftScale
                scaleY = liftScale
                rotationZ = (animatedDragX / 110f).coerceIn(-2.2f, 2.2f)
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var totalX = 0f
                    var totalY = 0f
                    var axisLocked = 0 // 0 = undecided, 1 = horizontal, 2 = vertical
                    val change = awaitTouchSlopOrCancellation(down.id) { ch, over ->
                        totalX = over.x
                        totalY = over.y
                        if (kotlin.math.abs(totalX) > kotlin.math.abs(totalY)) {
                            axisLocked = 1
                            ch.consume()
                        } else if (totalY < 0f) {
                            axisLocked = 2
                            ch.consume()
                        }
                    }
                    if (change != null && axisLocked != 0) {
                        drag(change.id) { ptr ->
                            val delta = ptr.positionChange()
                            if (axisLocked == 1) {
                                ptr.consume()
                                totalX += delta.x
                                rawDragX = totalX.coerceIn(-260f, 260f)
                            } else if (axisLocked == 2) {
                                ptr.consume()
                                totalY += delta.y
                                rawDragY = totalY.coerceIn(-160f, 0f)
                            }
                        }
                        if (axisLocked == 1) {
                            when {
                                rawDragX <= -swipeTrackThresholdPx -> {
                                    skipDirection = 1
                                    rawDragX = 0f
                                    onSkipNext()
                                }
                                rawDragX >= swipeTrackThresholdPx -> {
                                    skipDirection = -1
                                    rawDragX = 0f
                                    onSkipPrevious()
                                }
                                else -> rawDragX = 0f
                            }
                        } else if (axisLocked == 2) {
                            if (rawDragY <= -slideUpThresholdPx) {
                                rawDragY = 0f
                                onOpenNowPlaying()
                            } else {
                                rawDragY = 0f
                            }
                        }
                    } else {
                        rawDragX = 0f
                        rawDragY = 0f
                    }
                }
            }
            .clickable(onClick = onOpenNowPlaying)
            .testTag("mini_player_bar"),
        cornerRadius = 24.dp,
        blurRadius = 34.dp,
        tintColor = androidx.compose.ui.graphics.Color(0xFF0C0C14),
        tintAlpha = 0.74f,
        borderTopAlpha = 0.34f,
        borderBottomAlpha = 0.14f,
        borderWidth = 0.75.dp,
        shadowElevation = 24.dp,
        backdropLayer = backdropLayer,
        backdropOriginInRoot = backdropOriginInRoot
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = track,
                        transitionSpec = {
                            val dir = skipDirection
                            (slideInHorizontally(
                                initialOffsetX = { w -> dir * (w / 2) },
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(
                                    targetOffsetX = { w -> -dir * (w / 2) },
                                    animationSpec = tween(170)
                                ) + fadeOut(tween(150)))
                        },
                        modifier = Modifier.weight(1f),
                        label = "miniTrackSlide"
                    ) { shownTrack ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AlbumArtwork(
                                url = shownTrack.artworkUrl,
                                contentDescription = "${shownTrack.title} artwork",
                                cornerRadius = 16.dp,
                                modifier = artworkModifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = shownTrack.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = titleModifier
                                )
                                Text(
                                    text = if (shownTrack.id == track.id && !liveLine.isNullOrBlank() && playbackState.isPlaying) {
                                        liveLine
                                    } else {
                                        shownTrack.displayArtist
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (shownTrack.id == track.id && !liveLine.isNullOrBlank() && playbackState.isPlaying) {
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                                    } else {
                                        palette.mutedInk
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("mini_play_pause_btn")
                    ) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Box(
                                modifier = playButtonModifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(androidx.compose.ui.graphics.Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                    tint = androidx.compose.ui.graphics.Color(0xFF0A0A10),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.testTag("mini_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = palette.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Thin dual-tone progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(palette.outline.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(listOf(palette.accent, palette.secondaryAccent))
                        )
                )
            }
        }
    }
}

@Composable
fun RetroEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val palette = LocalRetroPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AlbumArtwork(
            url = "",
            contentDescription = title,
            cornerRadius = 20.dp,
            modifier = Modifier.size(110.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedInk
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(16.dp))
            action()
        }
    }
}
