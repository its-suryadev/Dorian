package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.PlaybackState
import com.example.data.model.ShelfState
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.RetroEmptyState
import com.example.ui.components.TrackListRow
import com.example.ui.components.formatDurationSec
import com.example.ui.theme.LocalRetroPalette

private val QUICK_SEARCH_CHIPS = listOf(
    "Arijit Singh",
    "90s Bollywood",
    "Shreya Ghoshal",
    "A.R. Rahman",
    "Kishore Kumar",
    "Lofi Hindi",
    "Pritam",
    "Old Retro"
)

private data class BrowseCategory(
    val title: String,
    val query: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

private val BROWSE_CATEGORIES = listOf(
    BrowseCategory("Bollywood", "trending bollywood hits", Color(0xFF8B5CF6), Color(0xFFEC4899), Icons.Rounded.MusicNote),
    BrowseCategory("Lo-Fi", "hindi lofi chill", Color(0xFFD946EF), Color(0xFF6366F1), Icons.Rounded.Headphones),
    BrowseCategory("Chill", "hindi romantic chill", Color(0xFF06B6D4), Color(0xFF3B82F6), Icons.Rounded.GraphicEq),
    BrowseCategory("Workout", "bollywood gym workout", Color(0xFFF97316), Color(0xFFEF4444), Icons.Rounded.Whatshot),
    BrowseCategory("Acoustic", "hindi unplugged acoustic", Color(0xFFF59E0B), Color(0xFFEC4899), Icons.Rounded.QueueMusic),
    BrowseCategory("Late Night", "hindi late night songs", Color(0xFF4F46E5), Color(0xFF9333EA), Icons.Rounded.NightlightRound),
    BrowseCategory("Retro 90s", "90s bollywood classics", Color(0xFF6366F1), Color(0xFFEC4899), Icons.Rounded.MusicNote),
    BrowseCategory("Electronic", "bollywood remix dance", Color(0xFF7C3AED), Color(0xFF22D3EE), Icons.Rounded.GraphicEq)
)

private fun rankByExactMatch(query: String, tracks: List<Track>): Pair<Track?, List<Track>> {
    if (tracks.isEmpty()) return null to emptyList()
    val q = query.trim().lowercase()
    if (q.isEmpty()) return null to tracks
    val qTokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }

    val scored = tracks.mapIndexed { index, track ->
        val title = track.title.trim().lowercase()
        val artist = track.artist.trim().lowercase()
        val album = track.album.trim().lowercase()

        val score = when {
            title == q -> 1000
            title.startsWith(q) -> 850
            title.contains(q) -> 700
            qTokens.isNotEmpty() && qTokens.all { title.contains(it) } -> 600
            artist == q -> 500
            artist.startsWith(q) -> 420
            artist.contains(q) -> 320
            album.contains(q) -> 240
            qTokens.any { title.contains(it) || artist.contains(it) } -> 140
            else -> 0
        }
        Triple(track, score, index)
    }.sortedWith(compareByDescending<Triple<Track, Int, Int>> { it.second }.thenBy { it.third })

    val top = scored.first().first
    val rest = scored.drop(1).map { it.first }
    return top to rest
}

@Composable
fun SearchScreen(
    query: String,
    searchState: ShelfState,
    isSearching: Boolean,
    playbackState: PlaybackState,
    likedIds: Set<String>,
    offlineIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onQuickChipClick: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleOffline: (Track) -> Unit,
    onImportMp3: () -> Unit,
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    val currentId = playbackState.currentTrack?.id

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.nav_search),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = palette.onSurface
                )
                OutlinedButton(
                    onClick = onImportMp3,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("search_import_mp3_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = palette.secondaryAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Frosted Pill Search Input
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_hint),
                        color = palette.mutedInk
                    )
                },
                leadingIcon = {
                    if (isSearching) {
                        CircularProgressIndicator(
                            color = palette.secondaryAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.mutedInk
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(99.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF1A1B2B).copy(alpha = 0.90f),
                    unfocusedContainerColor = Color(0xFF13131F).copy(alpha = 0.86f),
                    focusedBorderColor = palette.secondaryAccent.copy(alpha = 0.75f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = palette.secondaryAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QUICK_SEARCH_CHIPS) { chip ->
                val selected = query.equals(chip, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onQuickChipClick(chip) },
                    label = {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(99.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color(0xFF141422).copy(alpha = 0.86f),
                        labelColor = Color.White.copy(alpha = 0.86f),
                        selectedContainerColor = palette.accent.copy(alpha = 0.48f),
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = Color.White.copy(alpha = 0.16f),
                        selectedBorderColor = Color.White.copy(alpha = 0.36f),
                        borderWidth = 0.75.dp,
                        selectedBorderWidth = 0.75.dp
                    ),
                    modifier = Modifier.testTag("quick_chip_${chip.lowercase().replace(" ", "_")}")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            query.isBlank() -> {
                Text(
                    text = stringResource(R.string.section_browse_all),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 4.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("browse_all_grid")
                ) {
                    items(BROWSE_CATEGORIES, key = { it.title }) { category ->
                        BrowseCategoryTile(
                            category = category,
                            onClick = { onQuickChipClick(category.query) }
                        )
                    }
                }
            }

            isSearching && (searchState as? ShelfState.Ready)?.tracks.isNullOrEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Searching catalog…",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedInk
                    )
                }
            }

            searchState is ShelfState.Error -> {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF151522).copy(alpha = 0.90f),
                    border = BorderStroke(0.75.dp, palette.secondaryAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Search error",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = searchState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk
                        )
                    }
                }
            }

            searchState is ShelfState.Ready -> {
                if (searchState.tracks.isEmpty()) {
                    RetroEmptyState(
                        title = "No matching tracks",
                        subtitle = "Try a different song title, singer, or Bollywood film name."
                    )
                } else {
                    val (topMatch, otherTracks) = remember(query, searchState.tracks) {
                        rankByExactMatch(query, searchState.tracks)
                    }
                    val orderedAll = remember(topMatch, otherTracks) {
                        if (topMatch != null) listOf(topMatch) + otherTracks else otherTracks
                    }
                    val isExactTitleMatch = topMatch != null &&
                        topMatch.title.trim().equals(query.trim(), ignoreCase = true)

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 4.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("search_results_list")
                    ) {
                        if (topMatch != null) {
                            item(key = "top_match_${topMatch.id}") {
                                TopMatchHeroCard(
                                    track = topMatch,
                                    badgeLabel = if (isExactTitleMatch) "EXACT MATCH" else "TOP MATCH",
                                    isLiked = topMatch.id in likedIds,
                                    onPlay = { onPlayTrack(topMatch, orderedAll) },
                                    onToggleLike = { onToggleLike(topMatch) }
                                )
                            }
                        }

                        if (otherTracks.isNotEmpty()) {
                            item {
                                Text(
                                    text = "More Results",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedInk,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(otherTracks, key = { "sr_${it.id}" }) { track ->
                                TrackListRow(
                                    track = track,
                                    isCurrent = track.id == currentId,
                                    isPlaying = playbackState.isPlaying,
                                    isLiked = track.id in likedIds,
                                    isOfflineSaved = track.id in offlineIds,
                                    onPlay = { onPlayTrack(track, orderedAll) },
                                    onToggleLike = { onToggleLike(track) },
                                    onAddToQueue = { onAddToQueue(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                    onToggleOffline = { onToggleOffline(track) }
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
private fun BrowseCategoryTile(
    category: BrowseCategory,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.48f)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        category.startColor.copy(alpha = 0.62f),
                        category.endColor.copy(alpha = 0.42f),
                        Color(0xFF14141E).copy(alpha = 0.85f)
                    )
                )
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .testTag("browse_tile_${category.title.lowercase().replace(" ", "_")}")
    ) {
        // Subtle inner sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        radius = 360f
                    )
                )
        )

        Icon(
            imageVector = category.icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.22f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(46.dp)
        )

        Text(
            text = category.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun TopMatchHeroCard(
    track: Track,
    badgeLabel: String,
    isLiked: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit
) {
    val palette = LocalRetroPalette.current
    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF12121A).copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_top_match_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = palette.secondaryAccent
                    )
                    if (track.durationSec > 0) {
                        Text(
                            text = formatDurationSec(track.durationSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedInk
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AlbumArtwork(
                        url = track.artworkUrl,
                        contentDescription = track.title,
                        cornerRadius = 16.dp,
                        modifier = Modifier.size(92.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 26.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = track.displayArtist,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.secondaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (track.displayAlbum.isNotBlank()) {
                            Text(
                                text = track.displayAlbum,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = if (isLiked) palette.secondaryAccent else Color.White
                        )
                    }

                    Surface(
                        onClick = onPlay,
                        shape = RoundedCornerShape(99.dp),
                        color = Color.White,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play top match",
                                    tint = Color(0xFF0A0A10),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = "Play Now",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0A0A10)
                            )
                        }
                    }
                }
            }
        }
    }
}
