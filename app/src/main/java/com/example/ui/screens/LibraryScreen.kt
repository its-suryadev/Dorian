package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.FrostedGlassPanel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.LibraryTab
import com.example.data.model.PlaybackState
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.RetroBadge
import com.example.ui.components.RetroEmptyState
import com.example.ui.components.TrackListRow
import com.example.ui.components.formatFileSize
import com.example.ui.theme.LocalRetroPalette

@Composable
fun LibraryScreen(
    activeTab: LibraryTab,
    likedTracks: List<Track>,
    playlists: List<PlaylistSummary>,
    selectedPlaylistId: Long?,
    selectedPlaylistTracks: List<Track>,
    offlineTracks: List<Track>,
    recentTracks: List<Track>,
    offlineTotalBytes: Long,
    playbackState: PlaybackState,
    likedIds: Set<String>,
    offlineIds: Set<String>,
    onSelectTab: (LibraryTab) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onSelectPlaylist: (Long?) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onClearHistory: () -> Unit,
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
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    val dismissCreateDialog: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        showCreateDialog = false
    }

    if (selectedPlaylistId != null && activeTab == LibraryTab.PLAYLISTS) {
        BackHandler { onSelectPlaylist(null) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.nav_library),
                style = MaterialTheme.typography.headlineLarge,
                color = palette.onSurface
            )

            OutlinedButton(
                onClick = onImportMp3,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag("library_import_mp3_btn")
            ) {
                Icon(Icons.Rounded.UploadFile, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.import_mp3), style = MaterialTheme.typography.labelLarge, color = palette.accent)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Individual Box Bars for every Library section (2x2 grid)
        val libraryBoxes = listOf(
            LibraryBoxItem(
                tab = LibraryTab.LIKED,
                label = stringResource(R.string.library_liked),
                subtitle = if (likedTracks.size == 1) "1 song" else "${likedTracks.size} songs",
                icon = Icons.Rounded.Favorite,
                accentColor = Color(0xFFEC4899)
            ),
            LibraryBoxItem(
                tab = LibraryTab.PLAYLISTS,
                label = stringResource(R.string.library_playlists),
                subtitle = if (playlists.size == 1) "1 playlist" else "${playlists.size} playlists",
                icon = Icons.Rounded.LibraryMusic,
                accentColor = palette.accent
            ),
            LibraryBoxItem(
                tab = LibraryTab.OFFLINE,
                label = stringResource(R.string.library_offline),
                subtitle = if (offlineTracks.size == 1) "1 saved" else "${offlineTracks.size} saved",
                icon = Icons.Rounded.DownloadDone,
                accentColor = palette.secondaryAccent
            ),
            LibraryBoxItem(
                tab = LibraryTab.HISTORY,
                label = stringResource(R.string.library_history),
                subtitle = if (recentTracks.size == 1) "1 played" else "${recentTracks.size} played",
                icon = Icons.Rounded.History,
                accentColor = Color(0xFF60A5FA)
            )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            libraryBoxes.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        LibraryBoxBar(
                            item = item,
                            selected = activeTab == item.tab,
                            onClick = {
                                onSelectTab(item.tab)
                                if (item.tab != LibraryTab.PLAYLISTS) onSelectPlaylist(null)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "library_section_transition",
            modifier = Modifier.weight(1f)
        ) { currentTab ->
        when (currentTab) {
            LibraryTab.LIKED -> {
                if (likedTracks.isEmpty()) {
                    RetroEmptyState(
                        title = "No Liked Songs Yet",
                        subtitle = "Tap the heart icon on any track to keep your favorites right here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(bottom = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Favorite, null, tint = palette.secondaryAccent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${likedTracks.size} saved favorites",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedInk
                                )
                            }
                        }
                        items(likedTracks, key = { "liked_${it.id}" }) { track ->
                            TrackListRow(
                                track = track,
                                isCurrent = track.id == currentId,
                                isPlaying = playbackState.isPlaying,
                                isLiked = true,
                                isOfflineSaved = track.id in offlineIds,
                                onPlay = { onPlayTrack(track, likedTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleOffline = { onToggleOffline(track) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }

            LibraryTab.PLAYLISTS -> {
                val selectedSummary = playlists.firstOrNull { it.id == selectedPlaylistId }
                if (selectedSummary != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSelectPlaylist(null) },
                                modifier = Modifier.testTag("playlist_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to playlists",
                                    tint = palette.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedSummary.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedPlaylistTracks.size} tracks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedInk
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(selectedSummary.id) },
                                modifier = Modifier.testTag("playlist_delete_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete playlist",
                                    tint = palette.secondaryAccent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (selectedPlaylistTracks.isEmpty()) {
                            RetroEmptyState(
                                title = "Playlist is Empty",
                                subtitle = "Use the menu on any song to add it to \"${selectedSummary.name}\"."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = bottomPadding.calculateBottomPadding() + 20.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(selectedPlaylistTracks, key = { "pl_${selectedSummary.id}_${it.id}" }) { track ->
                                    TrackListRow(
                                        track = track,
                                        isCurrent = track.id == currentId,
                                        isPlaying = playbackState.isPlaying,
                                        isLiked = track.id in likedIds,
                                        isOfflineSaved = track.id in offlineIds,
                                        onPlay = { onPlayTrack(track, selectedPlaylistTracks) },
                                        onToggleLike = { onToggleLike(track) },
                                        onAddToQueue = { onAddToQueue(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) },
                                        onToggleOffline = { onToggleOffline(track) },
                                        onRemove = { onRemoveFromPlaylist(selectedSummary.id, track.id) },
                                        removeLabel = "Remove from Playlist"
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Button(
                                onClick = {
                                    newPlaylistName = ""
                                    showCreateDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("create_playlist_btn")
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.new_playlist), style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (playlists.isEmpty()) {
                            item {
                                RetroEmptyState(
                                    title = "No Mixtapes Yet",
                                    subtitle = "Create a custom playlist to curate late-night Bollywood sessions."
                                )
                            }
                        } else {
                            items(playlists, key = { "playlist_${it.id}" }) { playlist ->
                                Surface(
                                    onClick = { onSelectPlaylist(playlist.id) },
                                    color = palette.cardSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("playlist_card_${playlist.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AlbumArtwork(
                                            url = playlist.coverUrl,
                                            contentDescription = playlist.name,
                                            cornerRadius = 12.dp,
                                            modifier = Modifier.size(56.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = playlist.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LibraryMusic,
                                                    contentDescription = null,
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "${playlist.trackCount} tracks",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedInk
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeletePlaylist(playlist.id) },
                                            modifier = Modifier.testTag("delete_playlist_${playlist.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete playlist",
                                                tint = palette.mutedInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.OFFLINE -> {
                if (offlineTracks.isEmpty()) {
                    RetroEmptyState(
                        title = "No Offline Audio",
                        subtitle = "Save streaming tracks offline from Now Playing, or import your own MP3 files.",
                        action = {
                            Button(
                                onClick = onImportMp3,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                )
                            ) {
                                Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.import_mp3))
                            }
                        }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 20.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardSurface,
                                border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadDone,
                                            contentDescription = null,
                                            tint = palette.secondaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${offlineTracks.size} offline files",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.onSurface
                                        )
                                    }
                                    RetroBadge(label = formatFileSize(offlineTotalBytes), useSecondary = true)
                                }
                            }
                        }
                        items(offlineTracks, key = { "offline_${it.id}" }) { track ->
                            TrackListRow(
                                track = track,
                                isCurrent = track.id == currentId,
                                isPlaying = playbackState.isPlaying,
                                isLiked = track.id in likedIds,
                                isOfflineSaved = true,
                                onPlay = { onPlayTrack(track, offlineTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleOffline = { onToggleOffline(track) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }

            LibraryTab.HISTORY -> {
                val totalSec = remember(recentTracks) { recentTracks.sumOf { it.durationSec.coerceAtLeast(0) } }
                val totalTimeLabel = remember(totalSec) {
                    val mins = totalSec / 60
                    val hrs = mins / 60
                    val remMins = mins % 60
                    when {
                        totalSec <= 0 -> "0m"
                        hrs > 0 -> "${hrs}h ${remMins}m"
                        else -> "${mins.coerceAtLeast(1)}m"
                    }
                }
                val topArtist = remember(recentTracks, likedTracks) {
                    val combined = recentTracks + likedTracks
                    combined
                        .map { it.displayArtist.substringBefore(",").trim() }
                        .filter { it.isNotBlank() && it != "Unknown Artist" }
                        .groupingBy { it }
                        .eachCount()
                        .maxByOrNull { it.value }
                        ?.key ?: "—"
                }

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomPadding.calculateBottomPadding() + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("library_history_list")
                ) {
                    item(key = "stats_card") {
                        FrostedGlassPanel(
                            cornerRadius = 24.dp,
                            fillAlpha = 0.06f,
                            borderAlpha = 0.14f,
                            borderWidth = 0.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoGraph,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.section_listening_stats),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                    if (recentTracks.isNotEmpty()) {
                                        TextButton(
                                            onClick = onClearHistory,
                                            modifier = Modifier.testTag("history_clear_btn")
                                        ) {
                                            Text("Clear", color = palette.secondaryAccent, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatTile(
                                        label = "Played",
                                        value = "${recentTracks.size}",
                                        accentColor = palette.accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatTile(
                                        label = "Time",
                                        value = totalTimeLabel,
                                        accentColor = palette.secondaryAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatTile(
                                        label = "Liked",
                                        value = "${likedTracks.size}",
                                        accentColor = Color(0xFFEC4899),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.56f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Top Artist: ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.60f)
                                    )
                                    Text(
                                        text = topArtist,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    item(key = "history_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        ) {
                            Icon(Icons.Rounded.History, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
                            Text(
                                text = "Recently Played History",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    if (recentTracks.isEmpty()) {
                        item(key = "history_empty") {
                            RetroEmptyState(
                                title = "No Listening History",
                                subtitle = "Play any track on Dorian and your song stats and history will appear here."
                            )
                        }
                    } else {
                        items(recentTracks, key = { "history_${it.id}" }) { track ->
                            TrackListRow(
                                track = track,
                                isCurrent = track.id == currentId,
                                isPlaying = playbackState.isPlaying,
                                isLiked = track.id in likedIds,
                                isOfflineSaved = track.id in offlineIds,
                                onPlay = { onPlayTrack(track, recentTracks) },
                                onToggleLike = { onToggleLike(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onToggleOffline = { onToggleOffline(track) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = dismissCreateDialog,
            containerColor = palette.cardSurface,
            title = {
                Text(stringResource(R.string.new_playlist), color = palette.onSurface)
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("e.g. Monsoon 90s Mixtape", color = palette.mutedInk) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.outline,
                        focusedTextColor = palette.onSurface,
                        unfocusedTextColor = palette.onSurface,
                        cursorColor = palette.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName)
                            dismissCreateDialog()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier.testTag("confirm_create_playlist_btn")
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = dismissCreateDialog) {
                    Text("Cancel", color = palette.mutedInk)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF181826).copy(alpha = 0.88f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1
            )
        }
    }
}

private data class LibraryBoxItem(
    val tab: LibraryTab,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color
)

@Composable
private fun LibraryBoxBar(
    item: LibraryBoxItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.025f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = 380f
        ),
        label = "library_box_scale_${item.tab.name}"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) item.accentColor.copy(alpha = 0.22f) else Color(0xFF14141F).copy(alpha = 0.88f),
        animationSpec = tween(220),
        label = "library_box_bg_${item.tab.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) item.accentColor.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(220),
        label = "library_box_border_${item.tab.name}"
    )
    val iconBgColor by animateColorAsState(
        targetValue = if (selected) item.accentColor else item.accentColor.copy(alpha = 0.18f),
        animationSpec = tween(220),
        label = "library_box_icon_bg_${item.tab.name}"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color.White else item.accentColor,
        animationSpec = tween(220),
        label = "library_box_icon_tint_${item.tab.name}"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.25.dp else 0.75.dp, borderColor),
        shadowElevation = if (selected) 6.dp else 0.dp,
        modifier = modifier
            .height(66.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("library_tab_${item.tab.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (selected) 0.14f else 0.05f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.56f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

