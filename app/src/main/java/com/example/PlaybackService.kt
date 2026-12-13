package com.example

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground MediaSessionService using AndroidX Media3 ExoPlayer.
 * Coordinates with AudioDspManager for hardware audio processing.
 */
class PlaybackService : MediaSessionService() {

    private val tag = "PlaybackService"
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    companion object {
        private val _currentTrack = MutableStateFlow<MusicTrack?>(null)
        val currentTrack: StateFlow<MusicTrack?> = _currentTrack.asStateFlow()

        private val _isPlaying = MutableStateFlow(false)
        val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

        private val _playbackPositionMs = MutableStateFlow(0L)
        val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

        private val _durationMs = MutableStateFlow(0L)
        val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

        private val _playlist = MutableStateFlow<List<MusicTrack>>(MusicLibrary.FEATURED_YOUTUBE_TRACKS)
        val playlist: StateFlow<List<MusicTrack>> = _playlist.asStateFlow()

        private val _isShuffle = MutableStateFlow(false)
        val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

        private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
        val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

        // Active instance reference for UI coordination
        var activeInstance: PlaybackService? = null
            private set

        fun startService(context: Context) {
            val intent = Intent(context, PlaybackService::class.java)
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.w("PlaybackService", "Service start warning: ${e.message}")
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        activeInstance = this

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "rmusic_playback_channel",
                "r-music Playback",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls and media notification for background playback"
            }
            val nm = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.createNotificationChannel(channel)
        }

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer = player

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
                if (playing) {
                    startProgressTracking()
                } else {
                    stopProgressTracking()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _durationMs.value = player.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED) {
                    playNextTrack()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Log.d(tag, "AudioSessionId changed to: $audioSessionId")
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                    AudioDspManager.instance.attachAudioSession(audioSessionId)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(tag, "ExoPlayer error: ${error.message}", error)
            }
        })

        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(pendingIntent)
            .build()

        // Connect DSP if audioSessionId is already known
        val sessionId = player.audioSessionId
        if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
            AudioDspManager.instance.attachAudioSession(sessionId)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    fun playTrack(track: MusicTrack) {
        _currentTrack.value = track
        val player = exoPlayer ?: return

        try {
            val mediaItem = MediaItem.Builder()
                .setUri(track.mediaUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .build()
                )
                .build()

            player.setMediaItem(mediaItem)
            player.prepare()
            player.play()
            _isPlaying.value = true

            // Trigger DSP attachment
            val sessionId = player.audioSessionId
            if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
                AudioDspManager.instance.attachAudioSession(sessionId)
            }
        } catch (e: Exception) {
            Log.e(tag, "Error loading track: ${track.title}", e)
        }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE || player.currentMediaItem == null) {
                _currentTrack.value?.let { playTrack(it) } ?: run {
                    val first = _playlist.value.firstOrNull()
                    if (first != null) playTrack(first)
                }
            } else {
                player.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        exoPlayer?.seekTo(positionMs)
        _playbackPositionMs.value = positionMs
    }

    fun playNextTrack() {
        val list = _playlist.value
        if (list.isEmpty()) return
        val current = _currentTrack.value
        val currentIndex = list.indexOfFirst { it.id == current?.id }
        val nextIndex = if (_isShuffle.value) {
            list.indices.random()
        } else {
            if (currentIndex in 0 until list.size - 1) currentIndex + 1 else 0
        }
        playTrack(list[nextIndex])
    }

    fun playPreviousTrack() {
        val list = _playlist.value
        if (list.isEmpty()) return
        val current = _currentTrack.value
        val currentIndex = list.indexOfFirst { it.id == current?.id }
        val prevIndex = if (currentIndex > 0) currentIndex - 1 else list.size - 1
        playTrack(list[prevIndex])
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun toggleRepeatMode() {
        val next = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = next
        exoPlayer?.repeatMode = next
    }

    fun setQueue(tracks: List<MusicTrack>, startWithIndex: Int = 0) {
        _playlist.value = tracks
        if (tracks.isNotEmpty() && startWithIndex in tracks.indices) {
            playTrack(tracks[startWithIndex])
        }
    }

    private fun startProgressTracking() {
        stopProgressTracking()
        progressJob = serviceScope.launch {
            while (isActive) {
                exoPlayer?.let { player ->
                    _playbackPositionMs.value = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration
                    if (dur > 0L) {
                        _durationMs.value = dur
                    }
                }
                delay(500)
            }
        }
    }

    private fun stopProgressTracking() {
        progressJob?.cancel()
        progressJob = null
    }

    override fun onDestroy() {
        activeInstance = null
        stopProgressTracking()
        try {
            exoPlayer?.release()
            exoPlayer = null
            mediaSession?.run {
                release()
                mediaSession = null
            }
            AudioDspManager.instance.release()
        } catch (e: Exception) {
            Log.e(tag, "Error destroying PlaybackService", e)
        }
        super.onDestroy()
    }
}
