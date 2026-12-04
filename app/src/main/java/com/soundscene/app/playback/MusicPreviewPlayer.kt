package com.soundscene.app.playback

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

sealed interface PreviewPlaybackState {
    data object Idle : PreviewPlaybackState
    data class Preparing(val trackId: String) : PreviewPlaybackState
    data class Playing(
        val trackId: String,
        val progressFraction: Float,
        val positionSeconds: Int,
        val durationSeconds: Int
    ) : PreviewPlaybackState
    data class Error(val trackId: String, val message: String) : PreviewPlaybackState
}

/**
 * Dedicated audio preview playback module using Android MediaPlayer for verified HTTPS
 * preview URLs only. Never fakes playback when no playable source URL exists.
 */
@Singleton
class MusicPreviewPlayer @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _playbackState = MutableStateFlow<PreviewPlaybackState>(PreviewPlaybackState.Idle)
    val playbackState: StateFlow<PreviewPlaybackState> = _playbackState.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var currentTrackId: String? = null

    fun togglePreview(trackId: String, previewUrl: String?) {
        val current = _playbackState.value
        if (current is PreviewPlaybackState.Playing && current.trackId == trackId) {
            stop()
            return
        }
        if (current is PreviewPlaybackState.Preparing && current.trackId == trackId) {
            stop()
            return
        }

        val cleanUrl = previewUrl?.trim()
        if (cleanUrl.isNullOrBlank() || !cleanUrl.startsWith("https://", ignoreCase = true)) {
            _playbackState.value = PreviewPlaybackState.Error(
                trackId = trackId,
                message = "Direct audio preview is unavailable for this track."
            )
            return
        }

        stopInternal()
        currentTrackId = trackId
        _playbackState.value = PreviewPlaybackState.Preparing(trackId)

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(cleanUrl)
                setOnPreparedListener { mp ->
                    if (currentTrackId != trackId) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    mp.start()
                    startProgressUpdates(trackId, mp)
                }
                setOnCompletionListener {
                    if (currentTrackId == trackId) {
                        stop()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (currentTrackId == trackId) {
                        stopInternal()
                        _playbackState.value = PreviewPlaybackState.Error(
                            trackId = trackId,
                            message = "Unable to stream preview audio. Open a supported streaming source instead."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (err: Exception) {
            stopInternal()
            _playbackState.value = PreviewPlaybackState.Error(
                trackId = trackId,
                message = "Audio preview unavailable on this device."
            )
        }
    }

    fun stop() {
        stopInternal()
        _playbackState.value = PreviewPlaybackState.Idle
    }

    private fun startProgressUpdates(trackId: String, mp: MediaPlayer) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && currentTrackId == trackId) {
                val isPlaying = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!isPlaying) break
                val durationMs = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(1)
                val positionMs = runCatching { mp.currentPosition }.getOrDefault(0).coerceIn(0, durationMs)
                _playbackState.value = PreviewPlaybackState.Playing(
                    trackId = trackId,
                    progressFraction = positionMs.toFloat() / durationMs.toFloat(),
                    positionSeconds = positionMs / 1000,
                    durationSeconds = durationMs / 1000
                )
                delay(250L)
            }
        }
    }

    private fun stopInternal() {
        currentTrackId = null
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }
}
