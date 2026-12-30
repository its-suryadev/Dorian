package com.example.data.model

import androidx.compose.ui.graphics.Color

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val durationSec: Int = 0,
    val year: String = "",
    val language: String = "hindi",
    val isLocal: Boolean = false,
    val localFilePath: String? = null,
    val qualityLabel: String = ""
) {
    val displayArtist: String get() = artist.ifBlank { "Unknown Artist" }
    val displayAlbum: String get() = album.ifBlank { if (isLocal) "Local Audio" else "Single" }
    val effectiveSource: String get() = localFilePath?.takeIf { it.isNotBlank() } ?: streamUrl
}

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackCount: Int,
    val coverUrl: String
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val originalText: String = text
)

sealed interface LyricsState {
    data object Idle : LyricsState
    data object Loading : LyricsState
    data class Synced(
        val lines: List<LyricLine>,
        val hasDevanagariOriginal: Boolean = false,
        val source: String = "LRCLib"
    ) : LyricsState
    data class Plain(
        val text: String,
        val originalText: String = text,
        val hasDevanagariOriginal: Boolean = false,
        val source: String = "LRCLib"
    ) : LyricsState
    data class NotFound(val message: String) : LyricsState
}

enum class RepeatMode {
    OFF, ALL, ONE
}

data class RetroPalette(
    val primarySurface: Color = Color(0xFF0A0A10),
    val cardSurface: Color = Color(0xFF151520),
    val accent: Color = Color(0xFF8B5CF6),
    val secondaryAccent: Color = Color(0xFF22D3EE),
    val onSurface: Color = Color(0xFFF5F6FA),
    val onAccent: Color = Color(0xFFFFFFFF),
    val mutedInk: Color = Color(0xFFA0A4BA),
    val outline: Color = Color(0xFF2A2B3D),
    val isExtracted: Boolean = false
) {
    companion object {
        val Default = RetroPalette()
    }
}

sealed interface ShelfState {
    data object Loading : ShelfState
    data class Ready(val tracks: List<Track>) : ShelfState
    data class Error(val message: String) : ShelfState
}

enum class MainTab {
    HOME, SEARCH, LIBRARY, SETTINGS
}

enum class LibraryTab {
    LIKED, PLAYLISTS, OFFLINE, HISTORY
}

sealed interface DownloadStatus {
    data object Idle : DownloadStatus
    data class Downloading(val progress: Float) : DownloadStatus
    data class Saved(val localPath: String, val sizeBytes: Long) : DownloadStatus
    data class Failed(val error: String) : DownloadStatus
}

data class PlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val queueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null
)
