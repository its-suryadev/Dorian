package com.example.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState as PlatformPlaybackState
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.model.PlaybackState
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

class PlayerController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    val mediaSession: MediaSession = MediaSession(context, "DorianMediaSession").apply {
        setCallback(object : MediaSession.Callback() {
            override fun onPlay() = resume()
            override fun onPause() = pause()
            override fun onSkipToNext() = skipNext()
            override fun onSkipToPrevious() = skipPrevious()
            override fun onSeekTo(pos: Long) = seekTo(pos)
            override fun onStop() = pause()
        })
        isActive = true
    }

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var artworkJob: Job? = null
    private var currentArtworkBitmap: Bitmap? = null
    private var focusRequest: AudioFocusRequest? = null
    private var resumeOnFocusGain = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeOnFocusGain = false
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                resumeOnFocusGain = _state.value.isPlaying
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mediaPlayer?.setVolume(0.25f, 0.25f)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                mediaPlayer?.setVolume(1f, 1f)
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false
                    resume()
                }
            }
        }
    }

    fun getCurrentArtwork(): Bitmap? = currentArtworkBitmap

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        val queue = when {
            !newQueue.isNullOrEmpty() -> newQueue
            _state.value.queue.any { it.id == track.id } -> _state.value.queue
            else -> listOf(track)
        }
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                queueIndex = index,
                isBuffering = true,
                isPlaying = false,
                positionMs = 0L,
                durationMs = track.durationSec * 1000L,
                errorMessage = null
            )
        }
        scope.launch {
            val offlinePath = repository.resolveOfflinePathIfPresent(track.id)
            val resolvedTrack = if (offlinePath != null) {
                track.copy(localFilePath = offlinePath)
            } else {
                track
            }
            repository.recordRecentPlay(resolvedTrack)
            _state.update { it.copy(currentTrack = resolvedTrack) }
            prepareAndStart(resolvedTrack)
        }
        loadArtworkForSession(track)
    }

    fun playFromQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        playTrack(queue[index], queue)
    }

    fun addToQueue(track: Track) {
        _state.update { current ->
            if (current.queue.isEmpty()) {
                return@update current.copy(queue = listOf(track))
            }
            if (current.queue.any { it.id == track.id }) {
                current
            } else {
                current.copy(queue = current.queue + track)
            }
        }
    }

    fun removeFromQueue(index: Int) {
        val current = _state.value
        if (index !in current.queue.indices) return
        val mutable = current.queue.toMutableList()
        mutable.removeAt(index)
        val newIndex = when {
            mutable.isEmpty() -> -1
            index < current.queueIndex -> current.queueIndex - 1
            index == current.queueIndex -> current.queueIndex.coerceAtMost(mutable.lastIndex)
            else -> current.queueIndex
        }
        _state.update { it.copy(queue = mutable, queueIndex = newIndex) }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.currentTrack == null) return
        if (current.isPlaying) pause() else resume()
    }

    fun resume() {
        val player = mediaPlayer
        val track = _state.value.currentTrack ?: return
        if (player == null) {
            prepareAndStart(track)
            return
        }
        if (requestAudioFocus()) {
            runCatching {
                player.start()
                _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null) }
                startProgressTicker()
                updateMediaSessionState()
                notifyService()
            }.onFailure {
                prepareAndStart(track)
            }
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
        progressJob?.cancel()
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
        updateMediaSessionState()
        notifyService()
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching {
            mediaPlayer?.seekTo(clamped.toInt())
        }
        _state.update { it.copy(positionMs = clamped) }
        updateMediaSessionState()
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update { current ->
            val next = when (current.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            current.copy(repeatMode = next)
        }
    }

    fun skipNext() {
        val current = _state.value
        val queue = current.queue
        if (queue.isEmpty()) return

        if (current.repeatMode == RepeatMode.ONE) {
            seekTo(0L)
            resume()
            return
        }

        val nextIndex = if (current.shuffleEnabled && queue.size > 1) {
            var candidate = Random.nextInt(queue.size)
            while (candidate == current.queueIndex) {
                candidate = Random.nextInt(queue.size)
            }
            candidate
        } else {
            val proposed = current.queueIndex + 1
            if (proposed < queue.size) proposed else 0
        }
        playTrack(queue[nextIndex], queue)
    }

    fun skipPrevious() {
        val current = _state.value
        if (current.positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        val queue = current.queue
        if (queue.isEmpty()) return
        val prevIndex = if (current.queueIndex > 0) current.queueIndex - 1 else queue.lastIndex
        playTrack(queue[prevIndex], queue)
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun prepareAndStart(track: Track) {
        releasePlayer()
        val source = track.effectiveSource
        if (source.isBlank()) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "No playable audio URL found for this track."
                )
            }
            return
        }

        if (!requestAudioFocus()) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Audio focus unavailable right now."
                )
            }
            return
        }

        val player = MediaPlayer()
        mediaPlayer = player
        runCatching {
            player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            when {
                source.startsWith("http://") || source.startsWith("https://") -> {
                    player.setDataSource(source)
                }
                source.startsWith("content://") -> {
                    player.setDataSource(context, Uri.parse(source))
                }
                else -> {
                    val file = File(source)
                    if (!file.exists()) {
                        throw IllegalStateException("Local audio file not found.")
                    }
                    player.setDataSource(file.absolutePath)
                }
            }

            player.setOnPreparedListener { mp ->
                val dur = mp.duration.toLong().takeIf { it > 0L } ?: (track.durationSec * 1000L)
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        durationMs = dur,
                        errorMessage = null
                    )
                }
                mp.start()
                startProgressTicker()
                updateMediaMetadata(track, dur)
                updateMediaSessionState()
                notifyService()
            }

            player.setOnCompletionListener {
                val snap = _state.value
                when (snap.repeatMode) {
                    RepeatMode.ONE -> {
                        seekTo(0L)
                        resume()
                    }
                    RepeatMode.ALL -> skipNext()
                    RepeatMode.OFF -> {
                        if (snap.queueIndex < snap.queue.lastIndex) {
                            skipNext()
                        } else {
                            progressJob?.cancel()
                            _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                            updateMediaSessionState()
                            notifyService()
                        }
                    }
                }
            }

            player.setOnErrorListener { _, what, extra ->
                progressJob?.cancel()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Couldn't load stream ($what/$extra). Try another song or Import MP3."
                    )
                }
                updateMediaSessionState()
                notifyService()
                true
            }

            player.prepareAsync()
            updateMediaMetadata(track, track.durationSec * 1000L)
            updateMediaSessionState()
            notifyService()
        }.onFailure { err ->
            releasePlayer()
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = err.message ?: "Unable to start playback."
                )
            }
            updateMediaSessionState()
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val player = mediaPlayer
                if (player != null && _state.value.isPlaying) {
                    val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { player.duration.toLong() }.getOrDefault(0L)
                    _state.update {
                        it.copy(
                            positionMs = pos.coerceAtLeast(0L),
                            durationMs = if (dur > 0L) dur else it.durationMs
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun loadArtworkForSession(track: Track) {
        artworkJob?.cancel()
        currentArtworkBitmap = null
        if (track.artworkUrl.isBlank()) return
        artworkJob = scope.launch(Dispatchers.IO) {
            val bitmap = runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(track.artworkUrl)
                    .size(256, 256)
                    .allowHardware(false)
                    .build()
                val res = loader.execute(req)
                (res as? SuccessResult)?.drawable?.let { (it as? BitmapDrawable)?.bitmap }
            }.getOrNull()
            if (_state.value.currentTrack?.id == track.id && bitmap != null) {
                currentArtworkBitmap = bitmap
                updateMediaMetadata(track, _state.value.durationMs)
                notifyService()
            }
        }
    }

    private fun updateMediaMetadata(track: Track, durationMs: Long) {
        val builder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, track.id)
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.displayArtist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.displayAlbum)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs.coerceAtLeast(0L))
        currentArtworkBitmap?.let {
            builder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it)
        }
        mediaSession.setMetadata(builder.build())
    }

    private fun updateMediaSessionState() {
        val snap = _state.value
        val stateCode = when {
            snap.isBuffering -> PlatformPlaybackState.STATE_BUFFERING
            snap.isPlaying -> PlatformPlaybackState.STATE_PLAYING
            snap.currentTrack != null -> PlatformPlaybackState.STATE_PAUSED
            else -> PlatformPlaybackState.STATE_NONE
        }
        val actions = PlatformPlaybackState.ACTION_PLAY or
            PlatformPlaybackState.ACTION_PAUSE or
            PlatformPlaybackState.ACTION_PLAY_PAUSE or
            PlatformPlaybackState.ACTION_SKIP_TO_NEXT or
            PlatformPlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlatformPlaybackState.ACTION_SEEK_TO or
            PlatformPlaybackState.ACTION_STOP

        mediaSession.setPlaybackState(
            PlatformPlaybackState.Builder()
                .setActions(actions)
                .setState(stateCode, snap.positionMs, if (snap.isPlaying) 1f else 0f)
                .build()
        )
    }

    private fun notifyService() {
        val track = _state.value.currentTrack ?: return
        val intent = Intent(context, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_UPDATE
        }
        runCatching {
            if (_state.value.isPlaying) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { focusRequest = it }
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun releasePlayer() {
        progressJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
