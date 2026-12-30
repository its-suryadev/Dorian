package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DownloadStatus
import com.example.data.model.MainTab
import com.example.data.model.PlaylistSummary
import com.example.data.model.Track
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.ArtistAlbumScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.ui.components.AnimatedMeshBackground
import com.example.ui.components.BlurGlassSurface
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.example.ui.theme.LocalRetroPalette
import com.example.ui.theme.SargamTheme
import com.example.ui.viewmodel.MainViewModel

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(MainTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(MainTab.SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    NavDestination(MainTab.LIBRARY, R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavDestination(MainTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SargamApp(viewModel: MainViewModel) {
    val retroPalette by viewModel.retroPalette.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeLibraryTab by viewModel.activeLibraryTab.collectAsStateWithLifecycle()
    val nowPlayingOpen by viewModel.nowPlayingOpen.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val trendingShelf by viewModel.trendingShelf.collectAsStateWithLifecycle()
    val ninetiesShelf by viewModel.ninetiesShelf.collectAsStateWithLifecycle()
    val acousticShelf by viewModel.acousticShelf.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()

    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val offlineTracks by viewModel.offlineTracks.collectAsStateWithLifecycle()
    val offlineIds by viewModel.offlineIds.collectAsStateWithLifecycle()
    val offlineTotalBytes by viewModel.offlineTotalBytes.collectAsStateWithLifecycle()

    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistId.collectAsStateWithLifecycle()
    val selectedPlaylistTracks by viewModel.selectedPlaylistTracks.collectAsStateWithLifecycle()

    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()

    val apiBaseUrl by viewModel.apiBaseUrl.collectAsStateWithLifecycle()
    val apiTestMessage by viewModel.apiTestMessage.collectAsStateWithLifecycle()
    val isTestingApi by viewModel.isTestingApi.collectAsStateWithLifecycle()
    val trackForPlaylist by viewModel.trackForPlaylistSheet.collectAsStateWithLifecycle()
    val selectedArtistName by viewModel.selectedArtistName.collectAsStateWithLifecycle()
    val artistShelfState by viewModel.artistShelfState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Zero-permission SAF audio file picker
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalAudio(uri)
        }
    }

    // Request POST_NOTIFICATIONS on Android 13+ when playback starts for media notification controls
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* playback proceeds either way */ }

    var askedNotificationPermission by remember { mutableStateOf(false) }
    LaunchedEffect(playbackState.isPlaying) {
        if (playbackState.isPlaying && !askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        val err = playbackState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    val launchMp3Picker: () -> Unit = {
        audioPickerLauncher.launch(arrayOf("audio/*"))
    }

    SargamTheme(targetPalette = retroPalette) {
        val palette = LocalRetroPalette.current

        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A11))) {
            val contentBackdropLayer = rememberGraphicsLayer()
            var contentOriginInRoot by remember { mutableStateOf(Offset.Zero) }

            // Record BOTH the animated mesh backdrop and all scrolling tab content so
            // MiniPlayerBar and FloatingGlassNavDock blur rich color + album covers behind them
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        contentOriginInRoot = coords.positionInRoot()
                    }
                    .drawWithContent {
                        contentBackdropLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(contentBackdropLayer)
                    }
            ) {
                AnimatedMeshBackground(
                    isPlaying = playbackState.isPlaying,
                    modifier = Modifier.fillMaxSize()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        val useNavRail = maxWidth >= 700.dp
                        val miniPlayerReserve = if (playbackState.currentTrack != null) 82.dp else 0.dp
                        val contentBottomPadding = PaddingValues(
                            bottom = miniPlayerReserve + if (useNavRail) 12.dp else 94.dp
                        )

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavRail) {
                                NavigationRail(
                                    containerColor = Color(0xFF0E0E17).copy(alpha = 0.92f),
                                    contentColor = palette.onSurface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    NAV_DESTINATIONS.forEach { dest ->
                                        val selected = activeTab == dest.tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(dest.labelRes)) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = palette.onAccent,
                                                selectedTextColor = palette.accent,
                                                indicatorColor = palette.accent,
                                                unselectedIconColor = palette.mutedInk,
                                                unselectedTextColor = palette.mutedInk
                                            ),
                                            modifier = Modifier.testTag("nav_rail_${dest.tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AnimatedContent(
                                    targetState = activeTab,
                                    label = "mainTabContent"
                                ) { tab ->
                            when (tab) {
                                MainTab.HOME -> {
                                    HomeScreen(
                                        trendingShelf = trendingShelf,
                                        ninetiesShelf = ninetiesShelf,
                                        acousticShelf = acousticShelf,
                                        recentTracks = recentTracks,
                                        playbackState = playbackState,
                                        lyricsState = lyricsState,
                                        likedIds = likedIds,
                                        offlineIds = offlineIds,
                                        onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                                        onOpenNowPlaying = { viewModel.setNowPlayingOpen(true) },
                                        onOpenSearch = { viewModel.selectTab(MainTab.SEARCH) },
                                        onOpenSettings = { viewModel.selectTab(MainTab.SETTINGS) },
                                        onToggleLike = viewModel::toggleLike,
                                        onAddToQueue = viewModel::addToQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPicker,
                                        onToggleOffline = viewModel::toggleOfflineDownload,
                                        onQuickSearch = viewModel::submitQuickSearch,
                                        onImportMp3 = launchMp3Picker,
                                        onRetryShelves = viewModel::loadHomeShelves,
                                        bottomPadding = contentBottomPadding
                                    )
                                }

                                MainTab.SEARCH -> {
                                    SearchScreen(
                                        query = searchQuery,
                                        searchState = searchState,
                                        isSearching = isSearching,
                                        playbackState = playbackState,
                                        likedIds = likedIds,
                                        offlineIds = offlineIds,
                                        onQueryChange = viewModel::onSearchQueryChanged,
                                        onQuickChipClick = viewModel::submitQuickSearch,
                                        onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                                        onToggleLike = viewModel::toggleLike,
                                        onAddToQueue = viewModel::addToQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPicker,
                                        onToggleOffline = viewModel::toggleOfflineDownload,
                                        onImportMp3 = launchMp3Picker,
                                        bottomPadding = contentBottomPadding
                                    )
                                }

                                MainTab.LIBRARY -> {
                                    LibraryScreen(
                                        activeTab = activeLibraryTab,
                                        likedTracks = likedTracks,
                                        playlists = playlists,
                                        selectedPlaylistId = selectedPlaylistId,
                                        selectedPlaylistTracks = selectedPlaylistTracks,
                                        offlineTracks = offlineTracks,
                                        recentTracks = recentTracks,
                                        offlineTotalBytes = offlineTotalBytes,
                                        playbackState = playbackState,
                                        likedIds = likedIds,
                                        offlineIds = offlineIds,
                                        onSelectTab = viewModel::selectLibraryTab,
                                        onCreatePlaylist = viewModel::createPlaylist,
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onSelectPlaylist = viewModel::selectPlaylist,
                                        onRemoveFromPlaylist = viewModel::removeTrackFromPlaylist,
                                        onClearHistory = viewModel::clearRecents,
                                        onPlayTrack = { track, q -> viewModel.playTrack(track, q) },
                                        onToggleLike = viewModel::toggleLike,
                                        onAddToQueue = viewModel::addToQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPicker,
                                        onToggleOffline = viewModel::toggleOfflineDownload,
                                        onImportMp3 = launchMp3Picker,
                                        bottomPadding = contentBottomPadding
                                    )
                                }

                                MainTab.SETTINGS -> {
                                    SettingsScreen(
                                        apiBaseUrl = apiBaseUrl,
                                        apiTestMessage = apiTestMessage,
                                        isTestingApi = isTestingApi,
                                        offlineCount = offlineTracks.size,
                                        offlineTotalBytes = offlineTotalBytes,
                                        onSaveApiUrl = viewModel::saveApiBaseUrl,
                                        onResetApiUrl = viewModel::resetApiBaseUrl,
                                        onTestApiConnection = viewModel::testApiConnection,
                                        onClearOffline = viewModel::clearAllOffline,
                                        onClearRecents = viewModel::clearRecents,
                                        onImportMp3 = launchMp3Picker,
                                        bottomPadding = contentBottomPadding
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

            // Floating Frosted Blur-Glass Mini-Player + Dock Bar layered above recorded backdrop
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val useNavRail = maxWidth >= 700.dp
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = if (useNavRail) 80.dp else 0.dp)
                ) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    AnimatedVisibility(
                        visible = playbackState.currentTrack != null && !nowPlayingOpen,
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        )
                    ) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            lyricsState = lyricsState,
                            onOpenNowPlaying = { viewModel.setNowPlayingOpen(true) },
                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                            onSkipNext = { viewModel.playerController.skipNext() },
                            onSkipPrevious = { viewModel.playerController.skipPrevious() },
                            backdropLayer = contentBackdropLayer,
                            backdropOriginInRoot = contentOriginInRoot,
                            modifier = Modifier
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        )
                    }

                    if (!useNavRail) {
                        FloatingGlassNavDock(
                            activeTab = activeTab,
                            onSelectTab = viewModel::selectTab,
                            backdropLayer = contentBackdropLayer,
                            backdropOriginInRoot = contentOriginInRoot,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                .height(64.dp)
                        )
                    }
                }
            }

            // Full-Screen Opaque Now Playing Song Card (slides up from song bar and back down smoothly)
            AnimatedVisibility(
                visible = nowPlayingOpen && playbackState.currentTrack != null,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 260f)
                ),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = spring(dampingRatio = 0.90f, stiffness = 320f)
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                val track = playbackState.currentTrack
                if (track != null) {
                    NowPlayingScreen(
                        playbackState = playbackState,
                        lyricsState = lyricsState,
                        isLiked = track.id in likedIds,
                        isOfflineSaved = track.id in offlineIds,
                        downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                        onDismiss = { viewModel.setNowPlayingOpen(false) },
                        onOpenArtist = { artist -> viewModel.openArtistAlbum(artist) },
                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                        onSeekTo = { pos -> viewModel.playerController.seekTo(pos) },
                        onSkipPrevious = { viewModel.playerController.skipPrevious() },
                        onSkipNext = { viewModel.playerController.skipNext() },
                        onToggleShuffle = { viewModel.playerController.toggleShuffle() },
                        onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
                        onToggleLike = viewModel::toggleLike,
                        onAddToPlaylist = viewModel::openPlaylistPicker,
                        onToggleOffline = viewModel::toggleOfflineDownload,
                        onPlayQueueIndex = { idx -> viewModel.playerController.playFromQueueIndex(idx) },
                        onRemoveQueueIndex = { idx -> viewModel.playerController.removeFromQueue(idx) }
                    )
                }
            }

            // Full-Screen Artist Album Page (slides in when user taps singer/artist name)
            AnimatedVisibility(
                visible = selectedArtistName != null,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight / 3 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 290f)
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight / 3 },
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(180)),
                modifier = Modifier.fillMaxSize()
            ) {
                val artist = selectedArtistName
                if (artist != null) {
                    ArtistAlbumScreen(
                        artistName = artist,
                        shelfState = artistShelfState,
                        playbackState = playbackState,
                        likedIds = likedIds,
                        offlineIds = offlineIds,
                        onBack = { viewModel.closeArtistAlbum() },
                        onRetry = { viewModel.openArtistAlbum(artist) },
                        onPlayTrack = { track, queue -> viewModel.playTrack(track, queue) },
                        onToggleLike = viewModel::toggleLike,
                        onAddToQueue = viewModel::addToQueue,
                        onAddToPlaylist = viewModel::openPlaylistPicker,
                        onToggleOffline = viewModel::toggleOfflineDownload
                    )
                }
            }

            // In-window Animated Add-to-Playlist Sheet (avoids detached Dialog window inset errors)
            val pickerTrack = trackForPlaylist
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            val closePickerCleanly: () -> Unit = {
                focusManager.clearFocus()
                keyboardController?.hide()
                viewModel.closePlaylistPicker()
            }

            if (pickerTrack != null) {
                BackHandler { closePickerCleanly() }
            }

            AnimatedVisibility(
                visible = pickerTrack != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = closePickerCleanly
                        )
                )
            }

            AnimatedVisibility(
                visible = pickerTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (pickerTrack != null) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            color = Color(0xFF10101A).copy(alpha = 0.96f),
                            contentColor = palette.onSurface,
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
                            shadowElevation = 24.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(38.dp)
                                            .height(4.dp)
                                            .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(99.dp))
                                    )
                                }
                                AddToPlaylistSheetContent(
                                    track = pickerTrack,
                                    playlists = playlists,
                                    onSelectPlaylist = { playlistId ->
                                        viewModel.addTrackToPlaylist(playlistId, pickerTrack)
                                        closePickerCleanly()
                                    },
                                    onCreateAndAdd = { name ->
                                        viewModel.createPlaylist(name)
                                    }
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
private fun FloatingGlassNavDock(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    backdropLayer: GraphicsLayer,
    backdropOriginInRoot: Offset,
    modifier: Modifier = Modifier
) {
    val targetIndex = NAV_DESTINATIONS.indexOfFirst { it.tab == activeTab }.coerceAtLeast(0)
    val bubblePos = remember { Animatable(targetIndex.toFloat()) }
    val bubbleBounce = remember { Animatable(0f) }

    LaunchedEffect(targetIndex) {
        launch {
            bubbleBounce.snapTo(1f)
            bubbleBounce.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.36f,
                    stiffness = 280f
                )
            )
        }
        bubblePos.animateTo(
            targetValue = targetIndex.toFloat(),
            animationSpec = spring(
                dampingRatio = 0.48f,
                stiffness = 320f
            )
        )
    }

    BlurGlassSurface(
        modifier = modifier,
        cornerRadius = 32.dp,
        blurRadius = 34.dp,
        tintColor = Color(0xFF0C0C14),
        tintAlpha = 0.72f,
        borderTopAlpha = 0.34f,
        borderBottomAlpha = 0.14f,
        borderWidth = 0.75.dp,
        shadowElevation = 24.dp,
        backdropLayer = backdropLayer,
        backdropOriginInRoot = backdropOriginInRoot
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            val count = NAV_DESTINATIONS.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val currentPos = bubblePos.value
            val travelDistance = abs(targetIndex.toFloat() - currentPos).coerceIn(0f, 1.5f)
            val bouncePulse = bubbleBounce.value
            val baseBubbleWidth = (slotWidth - 8.dp).coerceIn(48.dp, 68.dp)
            val bubbleHeight = 44.dp
            val centerX = slotWidth * (currentPos + 0.5f)

            // Matte bouncy sliding bubble behind active tab icon (no shine or glow)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = centerX - (baseBubbleWidth / 2f))
                    .size(width = baseBubbleWidth, height = bubbleHeight)
                    .graphicsLayer {
                        val stretchX = 1f + (travelDistance * 0.24f) + (bouncePulse * 0.12f)
                        val squashY = (1f - (travelDistance * 0.13f) + (bouncePulse * 0.08f))
                            .coerceIn(0.76f, 1.18f)
                        scaleX = stretchX
                        scaleY = squashY
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.13f))
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NAV_DESTINATIONS.forEach { dest ->
                    val selected = activeTab == dest.tab
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.18f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = 380f
                        ),
                        label = "dock_icon_scale_${dest.tab.name}"
                    )
                    val iconLiftDp by animateFloatAsState(
                        targetValue = if (selected) -2.5f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = 360f
                        ),
                        label = "dock_icon_lift_${dest.tab.name}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(dest.tab) }
                            .testTag("nav_bar_${dest.tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.labelRes),
                            tint = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    translationY = iconLiftDp * density
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistSheetContent(
    track: Track,
    playlists: List<PlaylistSummary>,
    onSelectPlaylist: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    val palette = LocalRetroPalette.current
    var newName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AlbumArtwork(
                url = track.artworkUrl,
                contentDescription = track.title,
                cornerRadius = 16.dp,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("Add to Playlist", style = MaterialTheme.typography.titleLarge, color = palette.onSurface)
                Text(track.title, style = MaterialTheme.typography.bodySmall, color = palette.mutedInk, maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text("New playlist name", color = palette.mutedInk) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.outline,
                    focusedTextColor = palette.onSurface,
                    unfocusedTextColor = palette.onSurface
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreateAndAdd(newName)
                        newName = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
            }
        }

        if (playlists.isEmpty()) {
            Text(
                text = "Create your first playlist above, then tap it to save this song.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk
            )
        } else {
            playlists.forEach { playlist ->
                Surface(
                    onClick = { onSelectPlaylist(playlist.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.primarySurface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Text("${playlist.trackCount} songs", style = MaterialTheme.typography.labelSmall, color = palette.mutedInk)
                    }
                }
            }
        }
    }
}
