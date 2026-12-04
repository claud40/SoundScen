package com.soundscene.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.soundscene.app.domain.discovery.ContentDiscoveryRepository
import com.soundscene.app.domain.discovery.ContentDiscoveryState
import com.soundscene.app.domain.discovery.MovieContentDiscovery
import com.soundscene.app.domain.discovery.MovieWatchCapability
import com.soundscene.app.domain.discovery.MusicContentDiscovery
import com.soundscene.app.domain.discovery.MusicPlaybackCapability
import com.soundscene.app.domain.discovery.MusicSourceKind
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.WatchAccessType
import com.soundscene.app.playback.MusicPreviewPlayer
import com.soundscene.app.playback.PreviewPlaybackState
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.RestrainedRed
import com.soundscene.app.ui.theme.SuccessGreen
import com.soundscene.app.ui.theme.WarningAmber
import com.soundscene.app.utils.openSafeHttpsUrl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ContentDiscoveryViewModel @Inject constructor(
    private val discoveryRepository: ContentDiscoveryRepository,
    private val previewPlayer: MusicPreviewPlayer
) : ViewModel() {

    private val _musicDiscovery =
        MutableStateFlow<ContentDiscoveryState<MusicContentDiscovery>>(ContentDiscoveryState.Idle)
    val musicDiscovery: StateFlow<ContentDiscoveryState<MusicContentDiscovery>> =
        _musicDiscovery.asStateFlow()

    private val _movieDiscovery =
        MutableStateFlow<ContentDiscoveryState<MovieContentDiscovery>>(ContentDiscoveryState.Idle)
    val movieDiscovery: StateFlow<ContentDiscoveryState<MovieContentDiscovery>> =
        _movieDiscovery.asStateFlow()

    val playbackState: StateFlow<PreviewPlaybackState> = previewPlayer.playbackState

    fun discoverMusic(track: MusicTrack) {
        viewModelScope.launch {
            _musicDiscovery.value = ContentDiscoveryState.Checking
            val result = discoveryRepository.discoverMusicSources(track)
            _musicDiscovery.value = ContentDiscoveryState.Ready(result)
        }
    }

    fun discoverMovie(media: MovieMedia) {
        viewModelScope.launch {
            _movieDiscovery.value = ContentDiscoveryState.Checking
            val region = Locale.getDefault().country.ifBlank { "US" }
            val result = discoveryRepository.discoverMovieSources(media, region)
            _movieDiscovery.value = ContentDiscoveryState.Ready(result)
        }
    }

    fun toggleMusicPreview(trackId: String, previewUrl: String?) {
        previewPlayer.togglePreview(trackId, previewUrl)
    }

    fun stopPreview() {
        previewPlayer.stop()
    }
}

@Composable
fun MusicListenSection(
    track: MusicTrack,
    modifier: Modifier = Modifier,
    viewModel: ContentDiscoveryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val discoveryState by viewModel.musicDiscovery.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    var showSourcesSheet by remember { mutableStateOf(false) }

    LaunchedEffect(track.id, track.title, track.artist) {
        viewModel.discoverMusic(track)
    }

    DisposableEffect(track.id) {
        onDispose { viewModel.stopPreview() }
    }

    val discovery = (discoveryState as? ContentDiscoveryState.Ready)?.data
    val isChecking = discoveryState is ContentDiscoveryState.Checking
    val isCurrentPlaying =
        playbackState is PreviewPlaybackState.Playing &&
            (playbackState as PreviewPlaybackState.Playing).trackId == track.id
    val isCurrentPreparing =
        playbackState is PreviewPlaybackState.Preparing &&
            (playbackState as PreviewPlaybackState.Preparing).trackId == track.id
    val playbackError =
        (playbackState as? PreviewPlaybackState.Error)?.takeIf { it.trackId == track.id }?.message

    val streamSources = discovery?.sources
        ?.filter { it.kind == MusicSourceKind.STREAM }
        .orEmpty()
        .ifEmpty {
            track.externalLinks.map {
                com.soundscene.app.domain.discovery.MusicListenSource(
                    provider = it.provider,
                    url = it.url,
                    kind = MusicSourceKind.STREAM
                )
            }
        }

    val effectivePreviewUrl = discovery?.previewUrl ?: track.previewUrl
    val canListen = effectivePreviewUrl != null || streamSources.isNotEmpty()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Listen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = ElectricBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    isChecking -> "Checking supported playback & streaming sources..."
                    discovery != null -> discovery.availabilityNote
                    canListen -> "Check available playback and streaming sources."
                    else -> "No playable preview or supported streaming source found."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isCurrentPlaying) {
                val playing = playbackState as PreviewPlaybackState.Playing
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { playing.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = CyanAccent,
                    trackColor = ElectricBlue.copy(alpha = 0.18f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Playing verified preview • 0:${playing.positionSeconds.toString().padStart(2, '0')} / 0:${playing.durationSeconds.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
            }

            if (playbackError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = playbackError,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningAmber
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        when {
                            effectivePreviewUrl != null -> {
                                viewModel.toggleMusicPreview(track.id, effectivePreviewUrl)
                            }
                            streamSources.isNotEmpty() -> {
                                showSourcesSheet = true
                            }
                        }
                    },
                    enabled = canListen && !isChecking,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCurrentPlaying) RestrainedRed else ElectricBlue
                    )
                ) {
                    Icon(
                        imageVector = when {
                            isCurrentPlaying -> Icons.Rounded.Stop
                            isCurrentPreparing -> Icons.Rounded.Pause
                            else -> Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCurrentPlaying -> "Stop Preview"
                            isCurrentPreparing -> "Loading..."
                            effectivePreviewUrl != null -> "Listen"
                            streamSources.isNotEmpty() -> "Listen"
                            else -> "Unavailable"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (streamSources.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showSourcesSheet = true },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sources (${streamSources.size})")
                    }
                }
            }
        }
    }

    if (showSourcesSheet) {
        AlertDialog(
            onDismissRequest = { showSourcesSheet = false },
            title = { Text("Supported Listen Sources") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (effectivePreviewUrl != null) {
                            "Stream full song on a supported music platform:"
                        } else {
                            "Direct in-app playback is unavailable. Open one of these supported sources to listen:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (streamSources.isEmpty()) {
                        Text(
                            text = "No supported streaming links found for this song.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    } else {
                        streamSources.forEach { source ->
                            OutlinedButton(
                                onClick = { openSafeHttpsUrl(context, source.url) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Listen on ${source.provider}")
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSourcesSheet = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun MovieWatchSection(
    media: MovieMedia,
    modifier: Modifier = Modifier,
    viewModel: ContentDiscoveryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val discoveryState by viewModel.movieDiscovery.collectAsStateWithLifecycle()
    var showWatchDialog by remember { mutableStateOf(false) }

    LaunchedEffect(media.tmdbId, media.mediaCategory) {
        viewModel.discoverMovie(media)
    }

    val discovery = (discoveryState as? ContentDiscoveryState.Ready)?.data
    val isChecking = discoveryState is ContentDiscoveryState.Checking

    val providers = discovery?.providers ?: media.watchAvailability?.providers.orEmpty()
    val watchPageUrl = discovery?.watchPageUrl ?: media.watchAvailability?.watchPageUrl
    val trailerUrl = discovery?.trailerUrl ?: media.trailerUrl
    val hasWatchSources = providers.isNotEmpty() || !watchPageUrl.isNullOrBlank() || !trailerUrl.isNullOrBlank()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Watch",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = ElectricBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    isChecking -> "Checking verified streaming & watch sources..."
                    discovery != null -> discovery.availabilityNote
                    hasWatchSources -> "Supported watch sources found."
                    else -> "No supported streaming or watch source was found for this title."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (providers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Available on: ${providers.take(4).joinToString(" • ") { it.providerName }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SuccessGreen,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showWatchDialog = true },
                    enabled = hasWatchSources && !isChecking,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasWatchSources || isChecking) "Watch" else "Unavailable",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!trailerUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { openSafeHttpsUrl(context, trailerUrl) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Trailer")
                    }
                }
            }
        }
    }

    if (showWatchDialog) {
        AlertDialog(
            onDismissRequest = { showWatchDialog = false },
            title = { Text("Where to Watch") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = discovery?.availabilityNote
                            ?: "Direct playback is provided via supported streaming partners.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (providers.isNotEmpty()) {
                        providers.forEach { provider ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (provider.logoUrl != null) {
                                            AsyncImage(
                                                model = provider.logoUrl,
                                                contentDescription = provider.providerName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        Text(
                                            text = provider.providerName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = when (provider.accessType) {
                                            WatchAccessType.STREAM, WatchAccessType.FREE ->
                                                SuccessGreen.copy(alpha = 0.16f)
                                            else -> ElectricBlue.copy(alpha = 0.16f)
                                        }
                                    ) {
                                        Text(
                                            text = provider.accessType.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (provider.accessType) {
                                                WatchAccessType.STREAM, WatchAccessType.FREE -> SuccessGreen
                                                else -> CyanAccent
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WarningAmber.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "No streaming providers listed for this region.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarningAmber
                                )
                            }
                        }
                    }

                    if (!watchPageUrl.isNullOrBlank()) {
                        Button(
                            onClick = { openSafeHttpsUrl(context, watchPageUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Text("Open Watch Options")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (!trailerUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { openSafeHttpsUrl(context, trailerUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Watch Official Trailer")
                        }
                    }

                    Text(
                        text = discovery?.attribution ?: "Watch data powered by TMDB & JustWatch",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showWatchDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
