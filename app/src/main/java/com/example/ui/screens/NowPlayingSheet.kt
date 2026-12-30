package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DownloadStatus
import com.example.data.model.LyricsState
import com.example.data.model.PlaybackState
import com.example.data.model.RepeatMode as PlayerRepeatMode
import com.example.data.model.Track
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import coil.compose.AsyncImage
import com.example.ui.components.BlurGlassSurface
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.AnimatedMeshBackground
import com.example.ui.components.BurstHeartButton
import com.example.ui.components.EqualizerBars
import com.example.ui.components.FloatingSyncPill
import com.example.ui.components.FloatingTrackSwitcherStrip
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.PillProgressBar
import com.example.ui.components.ShareLyricCardOverlay
import androidx.compose.material.icons.rounded.ChevronRight
import com.example.ui.components.WaveformProgressBar
import com.example.ui.components.TactileControlIconButton
import com.example.ui.components.TactilePlayPauseButton
import com.example.ui.components.WordByWordLyricLineRow
import com.example.ui.components.activeLyricSnippet
import com.example.ui.components.buildWordByWordKaraokeText
import com.example.ui.components.capitalizeFirstLetter
import com.example.ui.components.formatTimeMs
import com.example.ui.components.resolveArtworkModel
import com.example.ui.theme.LocalRetroPalette
import com.example.ui.theme.MonoFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PlayerOverlayMode {
    MAIN, FULL_LYRICS, QUEUE
}

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    lyricsState: LyricsState,
    isLiked: Boolean,
    isOfflineSaved: Boolean,
    downloadStatus: DownloadStatus,
    onDismiss: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleOffline: (Track) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    artworkModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    playButtonModifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val palette = LocalRetroPalette.current
    val density = LocalDensity.current

    var overlayMode by remember { mutableStateOf(PlayerOverlayMode.MAIN) }
    var showOriginalLyrics by remember { mutableStateOf(false) }
    var shareLyricText by remember { mutableStateOf<String?>(null) }
    var dragPreviewFraction by remember { mutableStateOf<Float?>(null) }

    // Track slide direction: +1 (Next) / -1 (Prev)
    var slideDirection by remember { mutableIntStateOf(1) }

    // Horizontal swipe drag feedback on hero album art
    var rawCoverDragX by remember { mutableFloatStateOf(0f) }
    val animatedCoverDragX by animateFloatAsState(
        targetValue = rawCoverDragX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "coverSwipeX"
    )
    val swipeTrackThresholdPx = with(density) { 82.dp.toPx() }

    // Vertical drag-to-dismiss on header handle
    var rawPanelDragY by remember { mutableFloatStateOf(0f) }
    val animatedPanelDragY by animateFloatAsState(
        targetValue = rawPanelDragY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
        label = "panelDragY"
    )
    val dismissThresholdPx = with(density) { 96.dp.toPx() }

    val triggerNext: () -> Unit = {
        slideDirection = 1
        onSkipNext()
    }
    val triggerPrev: () -> Unit = {
        slideDirection = -1
        onSkipPrevious()
    }
    val triggerQueueIndex: (Int) -> Unit = { idx ->
        slideDirection = if (idx >= playbackState.queueIndex) 1 else -1
        onPlayQueueIndex(idx)
    }

    BackHandler {
        if (overlayMode != PlayerOverlayMode.MAIN) {
            overlayMode = PlayerOverlayMode.MAIN
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(track.id) {
        showOriginalLyrics = false
        rawCoverDragX = 0f
    }

    val hasOriginalHindi = when (lyricsState) {
        is LyricsState.Synced -> lyricsState.hasDevanagariOriginal
        is LyricsState.Plain -> lyricsState.hasDevanagariOriginal
        else -> false
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val fraction = dragPreviewFraction
        ?: (playbackState.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val displayedTimeMs = dragPreviewFraction?.let { (it * durationMs).toLong() } ?: playbackState.positionMs
    val snippet = remember(lyricsState, playbackState.positionMs, showOriginalLyrics) {
        activeLyricSnippet(lyricsState, playbackState.positionMs, showOriginal = showOriginalLyrics)
    }
    val coverLineProgress = remember(lyricsState, playbackState.positionMs) {
        if (lyricsState is LyricsState.Synced && lyricsState.lines.isNotEmpty()) {
            val idx = lyricsState.lines.indexOfLast { it.timeMs <= playbackState.positionMs }.coerceAtLeast(0)
            val current = lyricsState.lines.getOrNull(idx)
            val next = lyricsState.lines.getOrNull(idx + 1)
            val startMs = current?.timeMs ?: 0L
            val durMs = ((next?.timeMs ?: (startMs + 3800L)) - startMs).coerceAtLeast(900L)
            ((playbackState.positionMs - startMs).toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
    }
    val nextSnippetLine = remember(lyricsState, playbackState.positionMs, showOriginalLyrics) {
        if (lyricsState is LyricsState.Synced && lyricsState.lines.isNotEmpty()) {
            val idx = lyricsState.lines.indexOfLast { it.timeMs <= playbackState.positionMs }.coerceAtLeast(0)
            val next = lyricsState.lines.getOrNull(idx + 1)
            next?.let { if (showOriginalLyrics) it.originalText else it.text }
        } else {
            null
        }
    }

    val npBackdropLayer = rememberGraphicsLayer()
    var npOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    // 100% opaque full-screen Now Playing song card (slides cleanly back down to song bar)
    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedPanelDragY.roundToInt().coerceAtLeast(0)) }
            .graphicsLayer {
                val dragRatio = (animatedPanelDragY / with(density) { 420.dp.toPx() }).coerceIn(0f, 0.30f)
                val shrink = 1f - dragRatio * 0.045f
                scaleX = shrink
                scaleY = shrink
                alpha = 1f
                if (animatedPanelDragY > 2f) {
                    clip = true
                    shape = RoundedCornerShape((dragRatio * 84f).coerceAtMost(28f).dp)
                }
            }
            .background(Color(0xFF090910))
    ) {
        // Recorded backdrop layer: deep blurred album artwork + subtle animated ambient mesh
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> npOriginInRoot = coords.positionInRoot() }
                .drawWithContent {
                    npBackdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(npBackdropLayer)
                }
        ) {
            AnimatedMeshBackground(
                isPlaying = playbackState.isPlaying,
                modifier = Modifier.fillMaxSize()
            ) {
                val resolvedBackdropModel = remember(track.artworkUrl) { resolveArtworkModel(track.artworkUrl) }
                if (resolvedBackdropModel != null) {
                    AsyncImage(
                        model = resolvedBackdropModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(56.dp)
                                } else Modifier
                            )
                            .graphicsLayer {
                                alpha = 0.42f
                                scaleX = 1.18f
                                scaleY = 1.18f
                            }
                    )
                }
                // Deep obsidian atmospheric wash so foreground blur-glass pops luxuriously
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color(0xFF090911).copy(alpha = 0.56f),
                                0.45f to Color(0xFF0B0B15).copy(alpha = 0.66f),
                                1.00f to Color(0xFF06060C).copy(alpha = 0.88f)
                            )
                        )
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWideScreen = maxWidth >= 680.dp

            AnimatedContent(
                targetState = overlayMode,
                transitionSpec = {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(260, easing = FastOutSlowInEasing))) togetherWith
                        (fadeOut(tween(190)) + scaleOut(targetScale = 0.96f, animationSpec = tween(190)))
                },
                label = "playerOverlayMode"
            ) { mode ->
                when (mode) {
                    PlayerOverlayMode.FULL_LYRICS -> {
                        AppleMusicFullLyricsGlassView(
                            track = track,
                            lyricsState = lyricsState,
                            playbackState = playbackState,
                            fraction = fraction,
                            displayedTimeMs = displayedTimeMs,
                            durationMs = durationMs,
                            hasOriginalHindi = hasOriginalHindi,
                            showOriginalLyrics = showOriginalLyrics,
                            onToggleLanguage = { showOriginalLyrics = !showOriginalLyrics },
                            onSeekTo = onSeekTo,
                            onDragFractionChanged = { dragPreviewFraction = it },
                            onLongPressLyric = { shareLyricText = it },
                            onTogglePlayPause = onTogglePlayPause,
                            onPrev = triggerPrev,
                            onNext = triggerNext,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onOpenQueue = { overlayMode = PlayerOverlayMode.QUEUE },
                            onClose = { overlayMode = PlayerOverlayMode.MAIN },
                            onOpenArtist = onOpenArtist,
                            backdropLayer = npBackdropLayer,
                            backdropOriginInRoot = npOriginInRoot
                        )
                    }

                    PlayerOverlayMode.QUEUE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { overlayMode = PlayerOverlayMode.MAIN }) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Back to player",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Up Next (${playbackState.queue.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.size(48.dp))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            QueueGlassPanel(
                                queue = playbackState.queue,
                                currentIndex = playbackState.queueIndex,
                                isPlaying = playbackState.isPlaying,
                                onPlayIndex = { idx ->
                                    triggerQueueIndex(idx)
                                    overlayMode = PlayerOverlayMode.MAIN
                                },
                                onRemoveIndex = onRemoveQueueIndex
                            )
                        }
                    }

                    PlayerOverlayMode.MAIN -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            // Top Drag-to-Dismiss Header
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragEnd = {
                                                if (rawPanelDragY > dismissThresholdPx) {
                                                    rawPanelDragY = 0f
                                                    onDismiss()
                                                } else {
                                                    rawPanelDragY = 0f
                                                }
                                            },
                                            onDragCancel = { rawPanelDragY = 0f },
                                            onVerticalDrag = { _, dragAmount ->
                                                rawPanelDragY = (rawPanelDragY + dragAmount).coerceAtLeast(0f)
                                            }
                                        )
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp, bottom = 6.dp)
                                        .width(42.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(Color.White.copy(alpha = 0.30f))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier.testTag("np_dismiss_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Collapse player",
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "NOW PLAYING",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.6.sp,
                                                color = Color.White.copy(alpha = 0.62f)
                                            )
                                        )
                                        Text(
                                            text = track.displayAlbum,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    IconButton(
                                        onClick = { onAddToPlaylist(track) },
                                        modifier = Modifier.testTag("np_add_playlist_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Add to playlist",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            if (isWideScreen) {
                                // Wide/Tablet Side-by-Side Layout: Hero Card Left + Synced Lyrics Right
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(0.48f)
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CinematicHeroArtCard(
                                            track = track,
                                            isPlaying = playbackState.isPlaying,
                                            slideDirection = slideDirection,
                                            animatedDragX = animatedCoverDragX,
                                            snippetLine = snippet?.first,
                                            nextSnippetLine = nextSnippetLine,
                                            snippetProgress = coverLineProgress,
                                            artworkModifier = artworkModifier,
                                            onSwipeNext = triggerNext,
                                            onSwipePrev = triggerPrev,
                                            onRawDragChange = { rawCoverDragX = it },
                                            onOpenLyrics = { overlayMode = PlayerOverlayMode.FULL_LYRICS }
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        ControlsGlassCard(
                                            track = track,
                                            playbackState = playbackState,
                                            isLiked = isLiked,
                                            isOfflineSaved = isOfflineSaved,
                                            downloadStatus = downloadStatus,
                                            slideDirection = slideDirection,
                                            fraction = fraction,
                                            displayedTimeMs = displayedTimeMs,
                                            durationMs = durationMs,
                                            titleModifier = titleModifier,
                                            playButtonModifier = playButtonModifier,
                                            onSeekTo = onSeekTo,
                                            onDragFractionChanged = { dragPreviewFraction = it },
                                            onTogglePlayPause = onTogglePlayPause,
                                            onPrev = triggerPrev,
                                            onNext = triggerNext,
                                            onToggleShuffle = onToggleShuffle,
                                            onCycleRepeat = onCycleRepeat,
                                            onToggleLike = { onToggleLike(track) },
                                            onToggleOffline = { onToggleOffline(track) },
                                            onAddToPlaylist = { onAddToPlaylist(track) },
                                            onOpenQueue = { overlayMode = PlayerOverlayMode.QUEUE },
                                            onOpenArtist = onOpenArtist,
                                            backdropLayer = npBackdropLayer,
                                            backdropOriginInRoot = npOriginInRoot
                                        )
                                    }

                                    FrostedGlassPanel(
                                        cornerRadius = 24.dp,
                                        fillAlpha = 0.72f,
                                        borderAlpha = 0.22f,
                                        borderWidth = 0.75.dp,
                                        backdropLayer = npBackdropLayer,
                                        backdropOriginInRoot = npOriginInRoot,
                                        modifier = Modifier
                                            .weight(0.52f)
                                            .fillMaxHeight()
                                    ) {
                                        InlineSyncedLyricsColumn(
                                            lyricsState = lyricsState,
                                            positionMs = playbackState.positionMs,
                                            hasOriginalHindi = hasOriginalHindi,
                                            showOriginalLyrics = showOriginalLyrics,
                                            onToggleLanguage = { showOriginalLyrics = !showOriginalLyrics },
                                            onSeekTo = onSeekTo,
                                            onLongPressLyric = { shareLyricText = it },
                                            onExpand = { overlayMode = PlayerOverlayMode.FULL_LYRICS },
                                            showFullList = true
                                        )
                                    }
                                }
                            } else {
                                // Mobile Portrait Scrollable Glass Layout
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Spacer(modifier = Modifier.height(2.dp))

                                    CinematicHeroArtCard(
                                        track = track,
                                        isPlaying = playbackState.isPlaying,
                                        slideDirection = slideDirection,
                                        animatedDragX = animatedCoverDragX,
                                        snippetLine = snippet?.first,
                                        nextSnippetLine = nextSnippetLine,
                                        snippetProgress = coverLineProgress,
                                        artworkModifier = artworkModifier,
                                        onSwipeNext = triggerNext,
                                        onSwipePrev = triggerPrev,
                                        onRawDragChange = { rawCoverDragX = it },
                                        onOpenLyrics = { overlayMode = PlayerOverlayMode.FULL_LYRICS }
                                    )

                                    ControlsGlassCard(
                                        track = track,
                                        playbackState = playbackState,
                                        isLiked = isLiked,
                                        isOfflineSaved = isOfflineSaved,
                                        downloadStatus = downloadStatus,
                                        slideDirection = slideDirection,
                                        fraction = fraction,
                                        displayedTimeMs = displayedTimeMs,
                                        durationMs = durationMs,
                                        titleModifier = titleModifier,
                                        playButtonModifier = playButtonModifier,
                                        onSeekTo = onSeekTo,
                                        onDragFractionChanged = { dragPreviewFraction = it },
                                        onTogglePlayPause = onTogglePlayPause,
                                        onPrev = triggerPrev,
                                        onNext = triggerNext,
                                        onToggleShuffle = onToggleShuffle,
                                        onCycleRepeat = onCycleRepeat,
                                        onToggleLike = { onToggleLike(track) },
                                        onToggleOffline = { onToggleOffline(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) },
                                        onOpenQueue = { overlayMode = PlayerOverlayMode.QUEUE },
                                        onOpenArtist = onOpenArtist,
                                        backdropLayer = npBackdropLayer,
                                        backdropOriginInRoot = npOriginInRoot
                                    )

                                    // Frosted Blur-Glass Synced Lyrics Card (24.dp outer, 0.75.dp beveled border)
                                    FrostedGlassPanel(
                                        cornerRadius = 24.dp,
                                        fillAlpha = 0.74f,
                                        borderAlpha = 0.22f,
                                        borderWidth = 0.75.dp,
                                        backdropLayer = npBackdropLayer,
                                        backdropOriginInRoot = npOriginInRoot,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("np_toggle_lyrics_btn")
                                    ) {
                                        InlineSyncedLyricsColumn(
                                            lyricsState = lyricsState,
                                            positionMs = playbackState.positionMs,
                                            hasOriginalHindi = hasOriginalHindi,
                                            showOriginalLyrics = showOriginalLyrics,
                                            onToggleLanguage = { showOriginalLyrics = !showOriginalLyrics },
                                            onSeekTo = onSeekTo,
                                            onLongPressLyric = { shareLyricText = it },
                                            onExpand = { overlayMode = PlayerOverlayMode.FULL_LYRICS },
                                            showFullList = false
                                        )
                                    }

                                    // Floating Frosted-Glass Track Switcher Strip
                                    FloatingTrackSwitcherStrip(
                                        queue = playbackState.queue,
                                        currentIndex = playbackState.queueIndex,
                                        onSelectTrackIndex = triggerQueueIndex
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }

                            if (isWideScreen && playbackState.queue.size > 1) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FloatingTrackSwitcherStrip(
                                    queue = playbackState.queue,
                                    currentIndex = playbackState.queueIndex,
                                    onSelectTrackIndex = triggerQueueIndex
                                )
                            }
                        }
                    }
                }
            }

            // Long-press Share Lyric Card preview modal (in-window overlay)
            ShareLyricCardOverlay(
                track = track,
                lyricText = shareLyricText,
                onDismiss = { shareLyricText = null }
            )
        }
    }
}

@Composable
private fun CinematicHeroArtCard(
    track: Track,
    isPlaying: Boolean,
    slideDirection: Int,
    animatedDragX: Float,
    snippetLine: String?,
    nextSnippetLine: String?,
    snippetProgress: Float,
    artworkModifier: Modifier = Modifier,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    onRawDragChange: (Float) -> Unit,
    onOpenLyrics: () -> Unit
) {
    val palette = LocalRetroPalette.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 82.dp.toPx() }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    // Smooth spring scale down to 0.92 when paused, expand smoothly to 1.0 when playing
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.92f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = 200f
        ),
        label = "heroPlayScale"
    )

    // Smoothly dimmed ambient glow when paused, gentle breathing pulse when playing
    val glowActivity by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.25f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 120f),
        label = "heroGlowActivity"
    )
    var glowPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    glowPhase += dt
                }
                lastNanos = frameNanos
            }
        }
    }
    val pulse = 0.5f + 0.5f * kotlin.math.sin(glowPhase * 1.45f)
    val floatY = kotlin.math.sin(glowPhase * 1.05f) * 3f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        when {
                            dragAccum < -swipeThresholdPx -> onSwipeNext()
                            dragAccum > swipeThresholdPx -> onSwipePrev()
                        }
                        dragAccum = 0f
                        onRawDragChange(0f)
                    },
                    onDragCancel = {
                        dragAccum = 0f
                        onRawDragChange(0f)
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        onRawDragChange(dragAccum)
                    }
                )
            }
            .graphicsLayer {
                scaleX = playScale
                scaleY = playScale
                translationX = animatedDragX * 0.42f
                translationY = if (isPlaying) floatY * density.density else 0f
                // Subtle 3D tilt following drag
                cameraDistance = 14f * density.density
                rotationY = (animatedDragX / 36f).coerceIn(-9f, 9f)
                rotationX = if (isPlaying) -1.2f else 0f
            },
        contentAlignment = Alignment.Center
    ) {
        // Soft pulsing ambient back-glow synced to active track color and play/pause state
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val gScale = 1.06f + 0.05f * pulse * glowActivity
                    scaleX = gScale
                    scaleY = gScale
                    alpha = (0.28f + 0.24f * pulse) * glowActivity
                }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = 0.58f),
                            palette.secondaryAccent.copy(alpha = 0.24f),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(36.dp)
                )
        )

        AnimatedContent(
            targetState = track,
            transitionSpec = {
                val dir = slideDirection
                (slideInHorizontally(
                    initialOffsetX = { w -> dir * (w * 0.55f).toInt() },
                    animationSpec = tween(380, easing = FastOutSlowInEasing)
                ) + scaleIn(
                    initialScale = 0.91f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(
                        targetOffsetX = { w -> -dir * (w * 0.55f).toInt() },
                        animationSpec = tween(310, easing = FastOutSlowInEasing)
                    ) + scaleOut(
                        targetScale = 0.91f,
                        animationSpec = tween(300)
                    ) + fadeOut(tween(200)))
            },
            label = "heroArtSlide"
        ) { currentTrack ->
            Box(
                modifier = artworkModifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (isPlaying) 18.dp else 8.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color.Black.copy(alpha = 0.6f),
                        spotColor = Color.Black.copy(alpha = 0.7f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            ) {
                AlbumArtwork(
                    url = currentTrack.artworkUrl,
                    contentDescription = "${currentTrack.title} album cover",
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle top specular hairline gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.06f),
                                0.22f to Color.Transparent,
                                1f to Color.Transparent
                            )
                        )
                )

                // Apple Music–style big bold pure-white word-by-word lyrics on blended black lower cover region
                if (!snippetLine.isNullOrBlank() && currentTrack.id == track.id) {
                    val smoothCoverProgress by animateFloatAsState(
                        targetValue = snippetProgress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "coverWordProgress"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.62f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.26f to Color.Black.copy(alpha = 0.28f),
                                    0.54f to Color.Black.copy(alpha = 0.74f),
                                    0.78f to Color.Black.copy(alpha = 0.92f),
                                    1.00f to Color.Black.copy(alpha = 0.99f)
                                )
                            )
                            .clickable(onClick = onOpenLyrics)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AnimatedContent(
                                targetState = snippetLine,
                                transitionSpec = {
                                    (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                                        androidx.compose.animation.slideInVertically(tween(280, easing = FastOutSlowInEasing)) { 24 }) togetherWith
                                        (fadeOut(tween(180)) +
                                            androidx.compose.animation.slideOutVertically(tween(180)) { -18 })
                                },
                                label = "heroCaptionLyric"
                            ) { line ->
                                val cleanLine = remember(line) { capitalizeFirstLetter(line) }
                                val isCurrentLine = cleanLine == remember(snippetLine) { capitalizeFirstLetter(snippetLine) }
                                val coverAnnotated = remember(cleanLine, smoothCoverProgress, isCurrentLine) {
                                    if (isCurrentLine) {
                                        buildWordByWordKaraokeText(
                                            text = cleanLine,
                                            smoothProgress = smoothCoverProgress,
                                            glowColor = Color.White,
                                            unfilledAlpha = 0.34f,
                                            filledColor = Color.White,
                                            leadColor = Color.White
                                        )
                                    } else {
                                        buildWordByWordKaraokeText(
                                            text = cleanLine,
                                            smoothProgress = 1f,
                                            glowColor = Color.Transparent,
                                            unfilledAlpha = 0.45f,
                                            filledColor = Color.White.copy(alpha = 0.52f),
                                            leadColor = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = coverAnnotated,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 26.sp,
                                        lineHeight = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.6).sp,
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.85f),
                                            offset = Offset(0f, 2f),
                                            blurRadius = 10f
                                        )
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (!nextSnippetLine.isNullOrBlank()) {
                                val cleanNext = remember(nextSnippetLine) { capitalizeFirstLetter(nextSnippetLine) }
                                Text(
                                    text = cleanNext,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.4).sp
                                    ),
                                    color = Color.White.copy(alpha = 0.32f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                Modifier.blur(1.2.dp)
                                            } else Modifier
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlsGlassCard(
    track: Track,
    playbackState: PlaybackState,
    isLiked: Boolean,
    isOfflineSaved: Boolean,
    downloadStatus: DownloadStatus,
    slideDirection: Int,
    fraction: Float,
    displayedTimeMs: Long,
    durationMs: Long,
    titleModifier: Modifier = Modifier,
    playButtonModifier: Modifier = Modifier,
    onSeekTo: (Long) -> Unit,
    onDragFractionChanged: (Float?) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleOffline: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero
) {
    val palette = LocalRetroPalette.current

    // Open layout directly on the blurred album-art backdrop — NO big box/bar around the song name
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
            // Animated Track Title + Artist + Burst Heart Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        val dir = slideDirection
                        (slideInHorizontally(
                            initialOffsetX = { w -> dir * (w / 3) },
                            animationSpec = tween(320, easing = FastOutSlowInEasing)
                        ) + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(
                                targetOffsetX = { w -> -dir * (w / 3) },
                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(180)))
                    },
                    modifier = Modifier.weight(1f),
                    label = "titleSlide"
                ) { t ->
                    Column {
                        Text(
                            text = t.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = titleModifier
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenArtist(t.displayArtist) }
                                .padding(vertical = 4.dp)
                                .testTag("np_artist_btn")
                        ) {
                            Text(
                                text = t.displayArtist,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "View artist albums",
                                tint = Color.White.copy(alpha = 0.56f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                BurstHeartButton(
                    isLiked = isLiked,
                    onToggle = onToggleLike
                )
            }

            if (!playbackState.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = playbackState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryAccent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Waves-only audio-reactive seekbar
            WaveformProgressBar(
                fraction = fraction,
                displayedTimeMs = displayedTimeMs,
                durationMs = durationMs,
                isPlaying = playbackState.isPlaying,
                seedKey = track.id,
                onDragFractionChanged = onDragFractionChanged,
                onSeekFractionFinished = { frac ->
                    onSeekTo((frac * durationMs).toLong())
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Real frosted blur-glass pill playback dock (never raw transparent)
            BlurGlassSurface(
                cornerRadius = 99.dp,
                blurRadius = 32.dp,
                tintColor = Color(0xFF0E0E18),
                tintAlpha = 0.76f,
                borderTopAlpha = 0.34f,
                borderBottomAlpha = 0.14f,
                borderWidth = 0.75.dp,
                shadowElevation = 20.dp,
                backdropLayer = backdropLayer,
                backdropOriginInRoot = backdropOriginInRoot,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TactileControlIconButton(
                        onClick = onToggleShuffle,
                        isActive = playbackState.shuffleEnabled,
                        activeColor = Color(0xFF22D3EE),
                        modifier = Modifier.testTag("np_shuffle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    TactileControlIconButton(
                        onClick = onPrev,
                        modifier = Modifier.testTag("np_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    TactilePlayPauseButton(
                        isPlaying = playbackState.isPlaying,
                        isBuffering = playbackState.isBuffering,
                        onClick = onTogglePlayPause,
                        size = 62.dp,
                        modifier = playButtonModifier
                    )

                    TactileControlIconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("np_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    TactileControlIconButton(
                        onClick = onCycleRepeat,
                        isActive = playbackState.repeatMode != PlayerRepeatMode.OFF,
                        activeColor = Color(0xFF22D3EE),
                        modifier = Modifier.testTag("np_repeat_btn")
                    ) {
                        val icon = if (playbackState.repeatMode == PlayerRepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Repeat mode",
                            tint = if (playbackState.repeatMode != PlayerRepeatMode.OFF) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Utility Micro-Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onToggleOffline,
                    modifier = Modifier.testTag("np_save_offline_btn")
                ) {
                    when (downloadStatus) {
                        is DownloadStatus.Downloading -> {
                            CircularProgressIndicator(
                                progress = { downloadStatus.progress.coerceAtLeast(0.08f) },
                                color = palette.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = if (isOfflineSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                contentDescription = if (isOfflineSaved) "Remove offline copy" else "Save offline",
                                tint = if (isOfflineSaved) palette.accent else Color.White.copy(alpha = 0.70f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Row {
                    IconButton(onClick = onAddToPlaylist) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add to playlist",
                            tint = Color.White.copy(alpha = 0.70f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenQueue,
                        modifier = Modifier.testTag("np_toggle_queue_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = "Open queue",
                            tint = Color.White.copy(alpha = 0.70f),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

@Composable
private fun InlineSyncedLyricsColumn(
    lyricsState: LyricsState,
    positionMs: Long,
    hasOriginalHindi: Boolean,
    showOriginalLyrics: Boolean,
    onToggleLanguage: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onLongPressLyric: (String) -> Unit,
    onExpand: () -> Unit,
    showFullList: Boolean
) {
    val palette = LocalRetroPalette.current
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (showFullList) Modifier.fillMaxHeight() else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (showFullList) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (hasOriginalHindi && !showOriginalLyrics) "Lyrics · Hinglish" else "Synced Lyrics",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasOriginalHindi) {
                        Surface(
                            onClick = onToggleLanguage,
                            shape = RoundedCornerShape(99.dp),
                            color = Color(0xFF1A1B2A).copy(alpha = 0.88f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("lyrics_language_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Translate, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (showOriginalLyrics) "Hinglish" else "Original",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    IconButton(onClick = onExpand) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand full lyrics",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            when (lyricsState) {
                LyricsState.Idle -> {
                    Text("Play a track to illuminate lyrics.", color = Color.White.copy(alpha = 0.55f))
                }
                LyricsState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text("Syncing lyrics…", color = Color.White.copy(alpha = 0.72f))
                    }
                }
                is LyricsState.NotFound -> {
                    Text(
                        text = lyricsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                is LyricsState.Plain -> {
                    val content = if (showOriginalLyrics) lyricsState.originalText else lyricsState.text
                    Column(
                        modifier = if (showFullList) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier
                    ) {
                        val lines = if (showFullList) {
                            content.lineSequence().filter { it.isNotBlank() }.toList()
                        } else {
                            content.lineSequence().filter { it.isNotBlank() }.take(5).toList()
                        }
                        lines.forEach { line ->
                            WordByWordLyricLineRow(
                                text = line,
                                isActive = false,
                                lineProgress = 0f,
                                distance = 1,
                                glowColor = palette.accent,
                                onClick = onExpand,
                                onLongClick = { onLongPressLyric(line) }
                            )
                        }
                    }
                }
                is LyricsState.Synced -> {
                    val activeIndex = remember(lyricsState.lines, positionMs) {
                        lyricsState.lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
                    }
                    val currentLine = lyricsState.lines.getOrNull(activeIndex)
                    val nextLine = lyricsState.lines.getOrNull(activeIndex + 1)
                    val lineDuration = ((nextLine?.timeMs ?: ((currentLine?.timeMs ?: 0L) + 3800L)) - (currentLine?.timeMs ?: 0L)).coerceAtLeast(900L)
                    val activeProgress = ((positionMs - (currentLine?.timeMs ?: 0L)).toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)

                    if (showFullList) {
                        val listState = rememberLazyListState()
                        var userScrolledManually by remember { mutableStateOf(false) }

                        LaunchedEffect(listState.interactionSource) {
                            listState.interactionSource.interactions.collect { interaction ->
                                if (interaction is DragInteraction.Start) {
                                    userScrolledManually = true
                                }
                            }
                        }

                        LaunchedEffect(activeIndex, userScrolledManually) {
                            if (!userScrolledManually && activeIndex >= 0 && activeIndex < lyricsState.lines.size) {
                                val vpHeight = listState.layoutInfo.viewportSize.height
                                val centerOffset = if (vpHeight > 0) -(vpHeight / 2 - 64) else 0
                                listState.animateScrollToItem(index = activeIndex, scrollOffset = centerOffset)
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(top = 12.dp, bottom = 72.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(lyricsState.lines) { idx, line ->
                                    val displayText = if (showOriginalLyrics) line.originalText else line.text
                                    WordByWordLyricLineRow(
                                        text = displayText,
                                        isActive = idx == activeIndex,
                                        lineProgress = if (idx == activeIndex) activeProgress else 0f,
                                        distance = abs(idx - activeIndex),
                                        glowColor = palette.accent,
                                        onClick = {
                                            userScrolledManually = false
                                            onSeekTo(line.timeMs)
                                            scope.launch {
                                                val vpHeight = listState.layoutInfo.viewportSize.height
                                                val centerOffset = if (vpHeight > 0) -(vpHeight / 2 - 64) else 0
                                                listState.animateScrollToItem(index = idx, scrollOffset = centerOffset)
                                            }
                                        },
                                        onLongClick = { onLongPressLyric(displayText) }
                                    )
                                }
                            }

                            FloatingSyncPill(
                                visible = userScrolledManually,
                                onClick = {
                                    userScrolledManually = false
                                    scope.launch {
                                        val vpHeight = listState.layoutInfo.viewportSize.height
                                        val centerOffset = if (vpHeight > 0) -(vpHeight / 2 - 64) else 0
                                        listState.animateScrollToItem(index = activeIndex, scrollOffset = centerOffset)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(bottom = 12.dp)
                            )
                        }
                    } else {
                        val start = (activeIndex - 1).coerceAtLeast(0)
                        val end = (start + 4).coerceAtMost(lyricsState.lines.size)
                        AnimatedContent(
                            targetState = activeIndex,
                            transitionSpec = {
                                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                    androidx.compose.animation.slideInVertically(tween(280, easing = FastOutSlowInEasing)) { 28 }) togetherWith
                                    (fadeOut(tween(180)) +
                                        androidx.compose.animation.slideOutVertically(tween(200)) { -22 })
                            },
                            label = "inlineLyricsGlide"
                        ) { centerIdx ->
                            val winStart = (centerIdx - 1).coerceAtLeast(0)
                            val winEnd = (winStart + 4).coerceAtMost(lyricsState.lines.size)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (i in winStart until winEnd) {
                                    val line = lyricsState.lines[i]
                                    val displayText = if (showOriginalLyrics) line.originalText else line.text
                                    WordByWordLyricLineRow(
                                        text = displayText,
                                        isActive = i == centerIdx,
                                        lineProgress = if (i == centerIdx) activeProgress else 0f,
                                        distance = abs(i - centerIdx),
                                        glowColor = palette.accent,
                                        onClick = { onSeekTo(line.timeMs) },
                                        onLongClick = { onLongPressLyric(displayText) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleMusicFullLyricsGlassView(
    track: Track,
    lyricsState: LyricsState,
    playbackState: PlaybackState,
    fraction: Float,
    displayedTimeMs: Long,
    durationMs: Long,
    hasOriginalHindi: Boolean,
    showOriginalLyrics: Boolean,
    onToggleLanguage: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onDragFractionChanged: (Float?) -> Unit,
    onLongPressLyric: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenQueue: () -> Unit,
    onClose: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero
) {
    val palette = LocalRetroPalette.current
    val scope = rememberCoroutineScope()
    val positionMs = playbackState.positionMs
    val isPlaying = playbackState.isPlaying
    val isBuffering = playbackState.isBuffering

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        // Minimal Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                AlbumArtwork(
                    url = track.artworkUrl,
                    contentDescription = track.title,
                    cornerRadius = 16.dp,
                    modifier = Modifier.size(48.dp)
                )
                Column {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenArtist(track.displayArtist) }
                            .padding(vertical = 2.dp)
                            .testTag("full_lyrics_artist_btn")
                    ) {
                        Text(
                            text = track.displayArtist,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "View artist albums",
                            tint = Color.White.copy(alpha = 0.56f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (hasOriginalHindi) {
                Surface(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(99.dp),
                    color = Color(0xFF1A1B2A).copy(alpha = 0.88f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("full_lyrics_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Translate, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (showOriginalLyrics) "Hinglish" else "Original",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.CloseFullscreen,
                    contentDescription = "Close full lyrics",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Long-press any line to share a lyric card",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.44f)
        )
        Spacer(modifier = Modifier.height(4.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (lyricsState) {
                LyricsState.Idle -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Play a song to load lyrics", color = Color.White.copy(alpha = 0.65f))
                    }
                }
                LyricsState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
                is LyricsState.NotFound -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(lyricsState.message, color = Color.White.copy(alpha = 0.78f), textAlign = TextAlign.Center)
                    }
                }
                is LyricsState.Plain -> {
                    val content = if (showOriginalLyrics) lyricsState.originalText else lyricsState.text
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        content.lineSequence().filter { it.isNotBlank() }.forEach { line ->
                            WordByWordLyricLineRow(
                                text = line,
                                isActive = false,
                                lineProgress = 0f,
                                distance = 1,
                                glowColor = palette.accent,
                                onClick = {},
                                onLongClick = { onLongPressLyric(line) }
                            )
                        }
                    }
                }
                is LyricsState.Synced -> {
                    val activeIndex = remember(lyricsState.lines, positionMs) {
                        lyricsState.lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
                    }
                    val currentLine = lyricsState.lines.getOrNull(activeIndex)
                    val nextLine = lyricsState.lines.getOrNull(activeIndex + 1)
                    val lineDuration = ((nextLine?.timeMs ?: ((currentLine?.timeMs ?: 0L) + 3800L)) - (currentLine?.timeMs ?: 0L)).coerceAtLeast(900L)
                    val activeProgress = ((positionMs - (currentLine?.timeMs ?: 0L)).toFloat() / lineDuration.toFloat()).coerceIn(0f, 1f)

                    val listState = rememberLazyListState()
                    var userScrolledManually by remember { mutableStateOf(false) }

                    LaunchedEffect(listState.interactionSource) {
                        listState.interactionSource.interactions.collect { interaction ->
                            if (interaction is DragInteraction.Start) {
                                userScrolledManually = true
                            }
                        }
                    }

                    LaunchedEffect(activeIndex, userScrolledManually) {
                        if (!userScrolledManually && activeIndex >= 0 && activeIndex < lyricsState.lines.size) {
                            val vpHeight = listState.layoutInfo.viewportSize.height
                            // Classic Apple Music reading eye-line (~34% from top)
                            val centerOffset = if (vpHeight > 0) -(vpHeight * 0.34f).toInt() else 0
                            listState.animateScrollToItem(index = activeIndex, scrollOffset = centerOffset)
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 56.dp, bottom = 140.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(lyricsState.lines) { index, line ->
                                val displayText = if (showOriginalLyrics) line.originalText else line.text
                                WordByWordLyricLineRow(
                                    text = displayText,
                                    isActive = index == activeIndex,
                                    lineProgress = if (index == activeIndex) activeProgress else 0f,
                                    distance = abs(index - activeIndex),
                                    glowColor = palette.accent,
                                    onClick = {
                                        userScrolledManually = false
                                        onSeekTo(line.timeMs)
                                        scope.launch {
                                            val vpHeight = listState.layoutInfo.viewportSize.height
                                            val centerOffset = if (vpHeight > 0) -(vpHeight * 0.34f).toInt() else 0
                                            listState.animateScrollToItem(index = index, scrollOffset = centerOffset)
                                        }
                                    },
                                    onLongClick = { onLongPressLyric(displayText) }
                                )
                            }
                        }

                        // Soft top & bottom fade masks so Apple Music lyrics dissolve smoothly into glass
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0A0A12).copy(alpha = 0.85f), Color.Transparent)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xFF090910).copy(alpha = 0.90f))
                                    )
                                )
                        )

                        FloatingSyncPill(
                            visible = userScrolledManually,
                            onClick = {
                                userScrolledManually = false
                                scope.launch {
                                    val vpHeight = listState.layoutInfo.viewportSize.height
                                    val centerOffset = if (vpHeight > 0) -(vpHeight * 0.34f).toInt() else 0
                                    listState.animateScrollToItem(index = activeIndex, scrollOffset = centerOffset)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = 16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        WaveformProgressBar(
            fraction = fraction,
            displayedTimeMs = displayedTimeMs,
            durationMs = durationMs,
            isPlaying = isPlaying,
            seedKey = track.id,
            onDragFractionChanged = onDragFractionChanged,
            onSeekFractionFinished = { frac ->
                onSeekTo((frac * durationMs).toLong())
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Real frosted blur-glass playback dock (never raw transparent)
        BlurGlassSurface(
            cornerRadius = 99.dp,
            blurRadius = 32.dp,
            tintColor = Color(0xFF0E0E18),
            tintAlpha = 0.78f,
            borderTopAlpha = 0.34f,
            borderBottomAlpha = 0.14f,
            borderWidth = 0.75.dp,
            shadowElevation = 20.dp,
            backdropLayer = backdropLayer,
            backdropOriginInRoot = backdropOriginInRoot,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TactileControlIconButton(
                    onClick = onToggleShuffle,
                    isActive = playbackState.shuffleEnabled,
                    activeColor = Color(0xFF22D3EE)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                TactileControlIconButton(onClick = onPrev) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                TactilePlayPauseButton(
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    onClick = onTogglePlayPause,
                    size = 58.dp
                )
                TactileControlIconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                TactileControlIconButton(
                    onClick = onCycleRepeat,
                    isActive = playbackState.repeatMode != PlayerRepeatMode.OFF,
                    activeColor = Color(0xFF22D3EE)
                ) {
                    val icon = if (playbackState.repeatMode == PlayerRepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Repeat mode",
                        tint = if (playbackState.repeatMode != PlayerRepeatMode.OFF) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                TactileControlIconButton(onClick = onOpenQueue) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "Open queue",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueGlassPanel(
    queue: List<Track>,
    currentIndex: Int,
    isPlaying: Boolean,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit
) {
    val palette = LocalRetroPalette.current
    FrostedGlassPanel(
        cornerRadius = 24.dp,
        fillAlpha = 0.80f,
        borderAlpha = 0.22f,
        borderWidth = 0.75.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        if (queue.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Queue is empty", color = Color.White.copy(alpha = 0.65f))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, track ->
                    val isCurrent = idx == currentIndex
                    Surface(
                        onClick = { onPlayIndex(idx) },
                        shape = RoundedCornerShape(24.dp),
                        color = if (isCurrent) Color(0xFF1F2132).copy(alpha = 0.92f) else Color(0xFF13131E).copy(alpha = 0.86f),
                        border = BorderStroke(
                            0.75.dp,
                            if (isCurrent) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumArtwork(
                                url = track.artworkUrl,
                                contentDescription = track.title,
                                cornerRadius = 16.dp,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.displayArtist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.60f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                EqualizerBars(isPlaying = isPlaying, modifier = Modifier.padding(horizontal = 8.dp))
                            } else {
                                IconButton(onClick = { onRemoveIndex(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = Color.White.copy(alpha = 0.60f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
