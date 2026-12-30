package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LyricsState
import com.example.data.model.PlaybackState
import com.example.data.model.ShelfState
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.EqualizerBars
import com.example.ui.components.FrostedGlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShelfTrackCard
import com.example.ui.components.activeLyricSnippet
import com.example.ui.components.resolveArtworkModel
import com.example.ui.theme.LocalRetroPalette
import com.example.ui.theme.NeonMagenta
import java.util.Calendar

private data class MoodChipItem(val label: String, val query: String)

private val HOME_MOOD_CHIPS = listOf(
    MoodChipItem("Chill", "hindi chill lofi"),
    MoodChipItem("Focus", "hindi instrumental acoustic"),
    MoodChipItem("Workout", "bollywood gym workout"),
    MoodChipItem("Energy", "bollywood party dance"),
    MoodChipItem("Late Night", "hindi late night romantic")
)

private fun currentGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
fun HomeScreen(
    trendingShelf: ShelfState,
    ninetiesShelf: ShelfState,
    acousticShelf: ShelfState,
    recentTracks: List<Track>,
    playbackState: PlaybackState,
    lyricsState: LyricsState,
    likedIds: Set<String>,
    offlineIds: Set<String>,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleOffline: (Track) -> Unit,
    onQuickSearch: (String) -> Unit,
    onImportMp3: () -> Unit,
    onRetryShelves: () -> Unit,
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    val currentId = playbackState.currentTrack?.id
    var selectedMood by remember { mutableStateOf("Chill") }
    val greeting = remember { currentGreeting() }

    val trendingTracks = (trendingShelf as? ShelfState.Ready)?.tracks.orEmpty()
    val ninetiesTracks = (ninetiesShelf as? ShelfState.Ready)?.tracks.orEmpty()
    val acousticTracks = (acousticShelf as? ShelfState.Ready)?.tracks.orEmpty()

    val dailySpotlightTracks = remember(trendingTracks) { trendingTracks.take(5) }
    var spotlightIndex by remember(dailySpotlightTracks.size) { mutableIntStateOf(0) }
    val todayLabel = remember {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Calendar.getInstance().time).uppercase(Locale.getDefault())
    }

    // Automatically rotate the top Daily Trending spotlight song every 6 seconds when idle
    LaunchedEffect(dailySpotlightTracks.size, playbackState.currentTrack) {
        if (playbackState.currentTrack == null && dailySpotlightTracks.size > 1) {
            while (true) {
                delay(6000L)
                spotlightIndex = (spotlightIndex + 1) % dailySpotlightTracks.size
            }
        }
    }
    val featuredTrendingTrack = dailySpotlightTracks.getOrNull(spotlightIndex)

    val listState = rememberLazyListState()
    val headerScrollOffset by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 300f
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Top Bar: Dorian Bass Clef Logo (Settings) + Greeting + Search + Import MP3 with smooth scroll fade/parallax
        item(key = "home_header") {
            val headerAlpha = (1f - headerScrollOffset / 240f).coerceIn(0.25f, 1f)
            val headerShift = headerScrollOffset * 0.25f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .graphicsLayer {
                        alpha = headerAlpha
                        translationY = headerShift
                    }
                    .animateItem(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings)
                            .testTag("home_avatar_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_dorian_logo),
                            contentDescription = "Dorian logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                        )
                    }

                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryAccent,
                            maxLines = 1
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_icon_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.nav_search),
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = onImportMp3,
                        modifier = Modifier.testTag("home_import_mp3_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = stringResource(R.string.import_mp3),
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Horizontal Scrollable Frosted Glass Mood Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HOME_MOOD_CHIPS, key = { it.label }) { chip ->
                    val isSelected = selectedMood == chip.label
                    Surface(
                        onClick = {
                            selectedMood = chip.label
                            onQuickSearch(chip.query)
                        },
                        shape = RoundedCornerShape(99.dp),
                        color = if (isSelected) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color(0xFF12121A).copy(alpha = 0.56f)
                        },
                        border = BorderStroke(
                            width = 0.5.dp,
                            color = if (isSelected) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mood_chip_${chip.label.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.80f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Top Automatic Daily Trending Song Hero Card (shows Now Playing if a song is active)
        item(key = "home_daily_mix") {
            val heroScale = (1f - (headerScrollOffset / 1800f)).coerceIn(0.94f, 1f)
            DailyMixHeroCard(
                activeTrack = playbackState.currentTrack,
                featuredTrendingTrack = featuredTrendingTrack,
                featuredRank = spotlightIndex + 1,
                featuredCount = dailySpotlightTracks.size,
                todayLabel = todayLabel,
                isPlaying = playbackState.isPlaying,
                onCardClick = {
                    val active = playbackState.currentTrack
                    when {
                        active != null -> onOpenNowPlaying()
                        featuredTrendingTrack != null -> onPlayTrack(featuredTrendingTrack, trendingTracks)
                        trendingTracks.isNotEmpty() -> onPlayTrack(trendingTracks.first(), trendingTracks)
                        else -> onQuickSearch("trending hindi")
                    }
                },
                onPlayClick = {
                    val active = playbackState.currentTrack
                    when {
                        active != null -> onTogglePlayPause()
                        featuredTrendingTrack != null -> onPlayTrack(featuredTrendingTrack, trendingTracks)
                        trendingTracks.isNotEmpty() -> onPlayTrack(trendingTracks.first(), trendingTracks)
                        else -> onQuickSearch("trending hindi")
                    }
                },
                modifier = Modifier
                    .padding(horizontal = 18.dp)
                    .graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                    }
                    .animateItem()
            )
        }

        // 3D Depth Coverflow Carousel dedicated to Daily Trending Songs (#1..#N)
        if (trendingTracks.isNotEmpty()) {
            item(key = "home_3d_carousel_section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.animateItem()
                ) {
                    SectionHeader(
                        eyebrow = stringResource(R.string.daily_trending_eyebrow),
                        title = stringResource(R.string.section_daily_trending),
                        actionLabel = "See all",
                        onActionClick = { onQuickSearch("trending hindi songs") },
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    Depth3DSongCarousel(
                        tracks = trendingTracks.take(10),
                        currentTrackId = currentId,
                        isPlaying = playbackState.isPlaying,
                        showRankBadges = true,
                        onPlayTrack = { track -> onPlayTrack(track, trendingTracks) },
                        onOpenNowPlaying = onOpenNowPlaying
                    )
                }
            }
        } else if (trendingShelf is ShelfState.Loading) {
            item(key = "home_3d_carousel_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = palette.secondaryAccent, strokeWidth = 2.dp)
                }
            }
        }

        // Live Lyrics & Synced Listening Highlight Card with Mini Waveform
        item {
            LiveLyricsBannerCard(
                playbackState = playbackState,
                lyricsState = lyricsState,
                onClick = {
                    if (playbackState.currentTrack != null) {
                        onOpenNowPlaying()
                    } else if (trendingTracks.isNotEmpty()) {
                        onPlayTrack(trendingTracks.first(), trendingTracks)
                    } else {
                        onQuickSearch("hindi hits lyrics")
                    }
                },
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        // Made For You 3-Column Frosted Square Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.section_made_for_you),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.onSurface,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MadeForYouSquareCard(
                        title = "Discover Weekly",
                        subtitle = "Fresh Hindi",
                        coverUrl = trendingTracks.getOrNull(1)?.artworkUrl ?: trendingTracks.firstOrNull()?.artworkUrl.orEmpty(),
                        accentColor = palette.accent,
                        onClick = {
                            if (trendingTracks.isNotEmpty()) {
                                onPlayTrack(trendingTracks.first(), trendingTracks)
                            } else {
                                onQuickSearch("trending hindi")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("made_for_you_discover")
                    )
                    MadeForYouSquareCard(
                        title = "Release Radar",
                        subtitle = "90s Gold",
                        coverUrl = ninetiesTracks.firstOrNull()?.artworkUrl.orEmpty(),
                        accentColor = NeonMagenta,
                        onClick = {
                            if (ninetiesTracks.isNotEmpty()) {
                                onPlayTrack(ninetiesTracks.first(), ninetiesTracks)
                            } else {
                                onQuickSearch("90s bollywood")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("made_for_you_radar")
                    )
                    MadeForYouSquareCard(
                        title = "Heavy Rotation",
                        subtitle = "Acoustic",
                        coverUrl = acousticTracks.firstOrNull()?.artworkUrl.orEmpty(),
                        accentColor = palette.secondaryAccent,
                        onClick = {
                            if (acousticTracks.isNotEmpty()) {
                                onPlayTrack(acousticTracks.first(), acousticTracks)
                            } else {
                                onQuickSearch("hindi unplugged acoustic")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("made_for_you_rotation")
                    )
                }
            }
        }

        // Shelf: Recently Played (when user has history)
        if (recentTracks.isNotEmpty()) {
            item(key = "home_recent_shelf") {
                TrackShelfSection(
                    eyebrow = "Jump Back In",
                    title = stringResource(R.string.section_recent),
                    state = ShelfState.Ready(recentTracks.take(12)),
                    currentTrackId = currentId,
                    isPlaying = playbackState.isPlaying,
                    onPlayTrack = onPlayTrack,
                    onMoreClick = onOpenSearch,
                    onRetry = onRetryShelves
                )
            }
        }

        // Shelf: 90s Bollywood Gold
        item {
            TrackShelfSection(
                eyebrow = "Classics",
                title = stringResource(R.string.section_nineties),
                state = ninetiesShelf,
                currentTrackId = currentId,
                isPlaying = playbackState.isPlaying,
                onPlayTrack = onPlayTrack,
                onMoreClick = { onQuickSearch("90s bollywood") },
                onRetry = onRetryShelves
            )
        }

        // Shelf: Acoustic & Unplugged
        item {
            TrackShelfSection(
                eyebrow = "Unplugged",
                title = stringResource(R.string.section_acoustic),
                state = acousticShelf,
                currentTrackId = currentId,
                isPlaying = playbackState.isPlaying,
                onPlayTrack = onPlayTrack,
                onMoreClick = { onQuickSearch("hindi unplugged acoustic") },
                onRetry = onRetryShelves
            )
        }
    }
}

@Composable
private fun DailyMixHeroCard(
    activeTrack: Track?,
    featuredTrendingTrack: Track?,
    featuredRank: Int,
    featuredCount: Int,
    todayLabel: String,
    isPlaying: Boolean,
    onCardClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    val shape = RoundedCornerShape(24.dp)
    val heroFallback = painterResource(R.drawable.img_daily_mix_hero)
    val displayTrack = activeTrack ?: featuredTrendingTrack
    val showingAutoTrending = activeTrack == null && featuredTrendingTrack != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(0.75.dp, Color.White.copy(alpha = 0.20f), shape)
            .clickable(onClick = onCardClick)
            .testTag("home_now_spinning_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9.4f)
        ) {
            AnimatedContent(
                targetState = displayTrack?.artworkUrl.orEmpty(),
                transitionSpec = { fadeIn(tween(520)) togetherWith fadeOut(tween(420)) },
                label = "heroArtCrossfade"
            ) { artUrl ->
                val resolvedArtModel = remember(artUrl) { resolveArtworkModel(artUrl) }
                if (resolvedArtModel != null && !LocalInspectionMode.current) {
                    AsyncImage(
                        model = resolvedArtModel,
                        contentDescription = displayTrack?.title ?: "Daily Trending Song",
                        placeholder = heroFallback,
                        error = heroFallback,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = R.drawable.img_daily_mix_hero,
                        contentDescription = "Daily Trending banner",
                        placeholder = heroFallback,
                        error = heroFallback,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Atmospheric gradient scrim for crisp editorial text legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.14f),
                            0.52f to palette.primarySurface.copy(alpha = 0.44f),
                            1f to palette.primarySurface.copy(alpha = 0.92f)
                        )
                    )
            )

            // Top-right progress dots when auto-rotating daily trending picks
            if (showingAutoTrending && featuredCount > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until featuredCount) {
                        val active = (i + 1) == featuredRank
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (active) 18.dp else 5.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = displayTrack,
                    transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(240)) },
                    modifier = Modifier.weight(1f),
                    label = "heroMetaFade"
                ) { shown ->
                    Column {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (showingAutoTrending) Color(0xFF141422).copy(alpha = 0.80f) else Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = when {
                                    activeTrack != null -> if (isPlaying) "NOW PLAYING" else "PAUSED"
                                    showingAutoTrending -> "#$featuredRank DAILY TRENDING · $todayLabel"
                                    else -> "DAILY TRENDING"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = if (showingAutoTrending) palette.secondaryAccent else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = shown?.title ?: stringResource(R.string.daily_mix_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = shown?.displayArtist ?: "• ${stringResource(R.string.daily_mix_subtitle)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("home_card_play_pause_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = CircleShape,
                                ambientColor = palette.secondaryAccent.copy(alpha = 0.7f),
                                spotColor = palette.accent.copy(alpha = 0.7f)
                            )
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying && activeTrack != null) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (isPlaying && activeTrack != null) "Pause" else "Play",
                            tint = Color(0xFF0A0A10),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveLyricsBannerCard(
    playbackState: PlaybackState,
    lyricsState: LyricsState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    val snippet = remember(lyricsState, playbackState.positionMs) {
        activeLyricSnippet(lyricsState, playbackState.positionMs)
    }

    FrostedGlassPanel(
        cornerRadius = 24.dp,
        fillAlpha = 0.05f,
        borderAlpha = 0.12f,
        borderWidth = 0.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_live_lyrics_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Subtle quiet waveform badge (16.dp nested radius)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                LiveMiniWaveform(
                    isPlaying = playbackState.isPlaying,
                    color = Color.White,
                    modifier = Modifier.size(width = 24.dp, height = 18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.live_lyrics_banner_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (snippet != null) {
                    AnimatedContent(
                        targetState = snippet.first,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                        label = "liveBannerLyric"
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.secondaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = if (lyricsState is LyricsState.Loading) {
                            "Syncing lyrics…"
                        } else {
                            "Tap to open full-screen synced lyrics"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (playbackState.isPlaying) {
                EqualizerBars(isPlaying = true)
            }
        }
    }
}

@Composable
private fun LiveMiniWaveform(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "miniWave")
    val p1 by transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "w1"
    )
    val p2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
        label = "w2"
    )
    val p3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "w3"
    )
    val p4 by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(390, easing = LinearEasing), RepeatMode.Reverse),
        label = "w4"
    )
    val p5 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "w5"
    )

    Canvas(modifier = modifier) {
        val levels = if (isPlaying) {
            listOf(p1, p2, p3, p4, p5)
        } else {
            listOf(0.35f, 0.60f, 0.90f, 0.55f, 0.32f)
        }
        val barWidth = size.width / (levels.size * 1.8f)
        val gap = (size.width - barWidth * levels.size) / (levels.size - 1).coerceAtLeast(1)
        levels.forEachIndexed { i, frac ->
            val h = (size.height * frac).coerceAtLeast(barWidth)
            val x = i * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun MadeForYouSquareCard(
    title: String,
    subtitle: String,
    coverUrl: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FrostedGlassPanel(
        cornerRadius = 24.dp,
        fillAlpha = 0.05f,
        borderAlpha = 0.12f,
        borderWidth = 0.5.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                if (coverUrl.isNotBlank()) {
                    AlbumArtwork(
                        url = coverUrl,
                        contentDescription = title,
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(accentColor.copy(alpha = 0.55f), Color(0xFF151520))
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.30f))
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun TrackShelfSection(
    eyebrow: String,
    title: String,
    state: ShelfState,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreClick: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalRetroPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            eyebrow = eyebrow,
            title = title,
            actionLabel = "See all",
            onActionClick = onMoreClick,
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        when (state) {
            ShelfState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            is ShelfState.Error -> {
                FrostedGlassPanel(
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(99.dp),
                            border = BorderStroke(1.dp, palette.accent)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry", color = palette.accent)
                        }
                    }
                }
            }

            is ShelfState.Ready -> {
                if (state.tracks.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.tracks, key = { "${title}_${it.id}" }) { track ->
                            ShelfTrackCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying,
                                onClick = { onPlayTrack(track, state.tracks) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Depth3DSongCarousel(
    tracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    showRankBadges: Boolean = false,
    onPlayTrack: (Track) -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    val scope = rememberCoroutineScope()
    val startIndex = 0
    val pagerState = rememberPagerState(
        initialPage = startIndex,
        pageCount = { tracks.size }
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 66.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 2,
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .testTag("home_3d_carousel")
        ) { page ->
            val track = tracks[page]
            val isCurrent = track.id == currentTrackId

            val rawPageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val absOffset = abs(rawPageOffset).coerceIn(0f, 1.5f)
            val focus = (1f - absOffset).coerceIn(0f, 1f)

            val scale = 0.80f + 0.20f * focus
            val rotY = (rawPageOffset * -24f).coerceIn(-30f, 30f)
            val alpha = 0.50f + 0.50f * focus
            val transY = (1f - focus) * 18f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        cameraDistance = 14f * density
                        scaleX = scale
                        scaleY = scale
                        rotationY = rotY
                        translationY = transY
                        this.alpha = alpha
                        transformOrigin = TransformOrigin.Center
                    }
                    .shadow(
                        elevation = (6f + 18f * focus).dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = if (isCurrent && isPlaying) palette.accent.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.78f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = if (focus > 0.7f) 0.75.dp else 0.5.dp,
                        color = Color.White.copy(alpha = 0.08f + 0.14f * focus),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable {
                        if (page != pagerState.currentPage) {
                            scope.launch { pagerState.animateScrollToPage(page) }
                        } else if (isCurrent) {
                            onOpenNowPlaying()
                        } else {
                            onPlayTrack(track)
                        }
                    }
                    .testTag("carousel_card_$page")
            ) {
                AlbumArtwork(
                    url = track.artworkUrl,
                    contentDescription = track.title,
                    cornerRadius = 24.dp,
                    modifier = Modifier.fillMaxSize()
                )

                if (showRankBadges) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xFF0E0E18).copy(alpha = 0.84f),
                        border = BorderStroke(
                            width = 0.75.dp,
                            color = if (page == 0) palette.secondaryAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "#${page + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.4.sp
                            ),
                            color = if (page == 0) palette.secondaryAccent else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Soft dark bottom vignette so title and artist stay razor crisp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.45f to Color.Black.copy(alpha = 0.56f),
                                1.0f to Color.Black.copy(alpha = 0.90f)
                            )
                        )
                )

                // Bottom track metadata + crisp play/pause pill on centered card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.displayArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.70f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (focus > 0.55f) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.White.copy(alpha = 0.35f)
                                )
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCurrent && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isCurrent && isPlaying) "Pause" else "Play",
                                tint = Color(0xFF0A0A10),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Minimal pill dot page indicator
        if (tracks.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val indicatorCount = tracks.size.coerceAtMost(8)
                val activeDot = pagerState.currentPage % indicatorCount
                for (i in 0 until indicatorCount) {
                    val selected = i == activeDot
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (selected) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.28f)
                            )
                    )
                }
            }
        }
    }
}
