package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.PlaybackState
import com.example.data.model.ShelfState
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.BlurGlassSurface
import com.example.ui.components.TrackListRow
import com.example.ui.components.resolveArtworkModel
import com.example.ui.theme.LocalRetroPalette

private data class ArtistAlbumGroup(
    val name: String,
    val artworkUrl: String,
    val year: String,
    val tracks: List<Track>
)

@Composable
fun ArtistAlbumScreen(
    artistName: String,
    shelfState: ShelfState,
    playbackState: PlaybackState,
    likedIds: Set<String>,
    offlineIds: Set<String>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onToggleOffline: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    var selectedAlbumName by remember(artistName) { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    val allTracks = (shelfState as? ShelfState.Ready)?.tracks.orEmpty()
    val heroArtwork = remember(allTracks, playbackState.currentTrack) {
        allTracks.firstOrNull { it.artworkUrl.isNotBlank() }?.artworkUrl
            ?: playbackState.currentTrack?.artworkUrl.orEmpty()
    }

    val albumGroups = remember(allTracks) {
        allTracks
            .groupBy { it.displayAlbum }
            .map { (albumName, tracks) ->
                ArtistAlbumGroup(
                    name = albumName,
                    artworkUrl = tracks.firstOrNull { it.artworkUrl.isNotBlank() }?.artworkUrl.orEmpty(),
                    year = tracks.firstOrNull { it.year.isNotBlank() }?.year.orEmpty(),
                    tracks = tracks
                )
            }
            .sortedByDescending { it.tracks.size }
    }

    val displayedTracks = remember(allTracks, selectedAlbumName, albumGroups) {
        if (selectedAlbumName == null) {
            allTracks
        } else {
            albumGroups.firstOrNull { it.name == selectedAlbumName }?.tracks ?: allTracks
        }
    }

    // 100% opaque Artist Album full screen backed by heavily blurred artist artwork
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090910))
            .testTag("artist_album_screen")
    ) {
        val resolvedHeroArtwork = remember(heroArtwork) { resolveArtworkModel(heroArtwork) }
        if (resolvedHeroArtwork != null) {
            AsyncImage(
                model = resolvedHeroArtwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(58.dp)
                        } else Modifier
                    )
                    .graphicsLayer {
                        alpha = 0.40f
                        scaleX = 1.2f
                        scaleY = 1.2f
                    }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0xFF090912).copy(alpha = 0.48f),
                        0.38f to Color(0xFF0A0A14).copy(alpha = 0.78f),
                        1.00f to Color(0xFF07070D).copy(alpha = 0.96f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top bar with frosted back button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("artist_album_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Text(
                    text = "ARTIST ALBUMS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White.copy(alpha = 0.70f)
                )

                Spacer(modifier = Modifier.size(48.dp))
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Hero Artist Banner (no bulky outer card — sits directly on blurred backdrop)
                item(key = "artist_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        ) {
                            AlbumArtwork(
                                url = heroArtwork,
                                contentDescription = "$artistName artwork",
                                cornerRadius = 999.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.6).sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = when (shelfState) {
                                is ShelfState.Ready -> "${albumGroups.size} albums · ${allTracks.size} songs"
                                is ShelfState.Loading -> "Loading albums & tracks…"
                                is ShelfState.Error -> "Could not load catalog"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.68f)
                        )

                        if (allTracks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        onPlayTrack(displayedTracks.first(), displayedTracks)
                                    },
                                    shape = RoundedCornerShape(99.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF0A0A12)
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("artist_play_all_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (selectedAlbumName != null) "Play Album" else "Play All",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val shuffled = displayedTracks.shuffled()
                                        onPlayTrack(shuffled.first(), shuffled)
                                    },
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("artist_shuffle_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }

                when (shelfState) {
                    is ShelfState.Loading -> {
                        item(key = "artist_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                            }
                        }
                    }

                    is ShelfState.Error -> {
                        item(key = "artist_error") {
                            BlurGlassSurface(
                                cornerRadius = 24.dp,
                                tintAlpha = 0.80f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = shelfState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = onRetry,
                                        shape = RoundedCornerShape(99.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color(0xFF0A0A12)
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }

                    is ShelfState.Ready -> {
                        if (albumGroups.isNotEmpty()) {
                            item(key = "artist_albums_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Album,
                                            contentDescription = null,
                                            tint = palette.secondaryAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Albums & Singles",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }

                                    if (selectedAlbumName != null) {
                                        Text(
                                            text = "Show All",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.secondaryAccent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedAlbumName = null }
                                                .padding(horizontal = 10.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }

                            item(key = "artist_albums_row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(albumGroups, key = { it.name }) { album ->
                                        val isSelected = selectedAlbumName == album.name
                                        Surface(
                                            onClick = {
                                                selectedAlbumName = if (isSelected) null else album.name
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (isSelected) {
                                                Color(0xFF23253A).copy(alpha = 0.94f)
                                            } else {
                                                Color(0xFF131320).copy(alpha = 0.86f)
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 1.dp else 0.75.dp,
                                                color = if (isSelected) {
                                                    palette.secondaryAccent.copy(alpha = 0.85f)
                                                } else {
                                                    Color.White.copy(alpha = 0.16f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .width(142.dp)
                                                .testTag("artist_album_card_${album.name.hashCode()}")
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                AlbumArtwork(
                                                    url = album.artworkUrl,
                                                    contentDescription = "${album.name} album art",
                                                    cornerRadius = 14.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(1f)
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = album.name,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) palette.secondaryAccent else Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        if (album.year.isNotBlank()) {
                                                            append(album.year)
                                                            append(" · ")
                                                        }
                                                        append("${album.tracks.size} ${if (album.tracks.size == 1) "song" else "songs"}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.60f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "artist_songs_header") {
                            Text(
                                text = selectedAlbumName ?: "Songs",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                            )
                        }

                        if (displayedTracks.isEmpty()) {
                            item(key = "artist_empty") {
                                Text(
                                    text = "No songs found for $artistName.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.68f),
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                                )
                            }
                        } else {
                            itemsIndexed(displayedTracks, key = { idx, t -> "artist_${idx}_${t.id}" }) { _, track ->
                                TrackListRow(
                                    track = track,
                                    isCurrent = playbackState.currentTrack?.id == track.id,
                                    isPlaying = playbackState.isPlaying && playbackState.currentTrack?.id == track.id,
                                    isLiked = track.id in likedIds,
                                    isOfflineSaved = track.id in offlineIds,
                                    onPlay = { onPlayTrack(track, displayedTracks) },
                                    onToggleLike = { onToggleLike(track) },
                                    onAddToQueue = { onAddToQueue(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                    onToggleOffline = { onToggleOffline(track) },
                                    modifier = Modifier
                                        .padding(horizontal = 18.dp)
                                        .animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
