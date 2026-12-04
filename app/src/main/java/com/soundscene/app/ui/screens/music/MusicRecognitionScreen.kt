package com.soundscene.app.ui.screens.music

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soundscene.app.domain.repository.MusicIdentificationState
import com.soundscene.app.ui.components.EmptyStateView
import com.soundscene.app.ui.components.ErrorStateView
import com.soundscene.app.ui.components.OfflineBanner
import com.soundscene.app.ui.components.PermissionRationaleCard
import com.soundscene.app.ui.components.RecognitionOrbButton
import com.soundscene.app.ui.components.WaveformVisualizer
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.utils.PermissionHelper
import com.soundscene.app.utils.PermissionStatus

@Composable
fun MusicRecognitionScreen(
    onMatchFound: (trackId: String) -> Unit,
    onOpenMusicSearch: () -> Unit,
    viewModel: MusicRecognitionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var hasRequestedMic by rememberSaveable { mutableStateOf(false) }
    var permissionStatus by remember {
        mutableStateOf(
            PermissionHelper.evaluateStatus(
                context,
                Manifest.permission.RECORD_AUDIO,
                hasRequestedMic
            )
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedMic = true
        permissionStatus = PermissionHelper.evaluateStatus(
            context,
            Manifest.permission.RECORD_AUDIO,
            hasRequestedMic
        )
        if (granted) {
            viewModel.startListening()
        }
    }

    LaunchedEffect(state) {
        if (state is MusicIdentificationState.Matched) {
            val track = (state as MusicIdentificationState.Matched).track
            onMatchFound(track.id)
            viewModel.resetToIdle()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ElectricBlue.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isOnline) {
                OfflineBanner()
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Identify Music",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hold your device near the audio source to identify songs with SoundScene acoustic recognition.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (permissionStatus != PermissionStatus.GRANTED &&
                    state is MusicIdentificationState.Idle
                ) {
                    PermissionRationaleCard(
                        title = "Microphone Access Needed",
                        explanation = "SoundScene records a short, temporary audio sample only when you tap Listen so it can fingerprint and identify the song.",
                        isPermanentlyDenied = permissionStatus == PermissionStatus.PERMANENTLY_DENIED,
                        onRequestPermission = {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onOpenSettings = { PermissionHelper.openAppSettings(context) }
                    )
                } else {
                    AnimatedContent(
                        targetState = state,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "music_recognition_state"
                    ) { current ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (current) {
                                MusicIdentificationState.Idle -> {
                                    RecognitionOrbButton(
                                        icon = Icons.Rounded.Mic,
                                        contentDescription = "Tap to Identify Music",
                                        isActive = false,
                                        onClick = {
                                            val currentStatus = PermissionHelper.evaluateStatus(
                                                context,
                                                Manifest.permission.RECORD_AUDIO,
                                                hasRequestedMic
                                            )
                                            permissionStatus = currentStatus
                                            if (currentStatus == PermissionStatus.GRANTED) {
                                                viewModel.startListening()
                                            } else {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        size = 166.dp
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    WaveformVisualizer(amplitude = 0.12f, isListening = false)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Tap the microphone to listen",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Works best within a few feet of speakers",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    OutlinedButton(
                                        onClick = onOpenMusicSearch,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(46.dp)
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Search Music Manually")
                                    }
                                }

                                is MusicIdentificationState.Listening -> {
                                    RecognitionOrbButton(
                                        icon = Icons.Rounded.Mic,
                                        contentDescription = "Listening for music",
                                        isActive = true,
                                        onClick = {},
                                        size = 166.dp
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    WaveformVisualizer(
                                        amplitude = current.amplitudeLevel,
                                        isListening = true
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ElectricBlue.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "Listening... ${current.elapsedSeconds}s",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CyanAccent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Analyzing live acoustic signature",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.cancelListening() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cancel Recognition")
                                    }
                                }

                                MusicIdentificationState.Matching -> {
                                    Spacer(modifier = Modifier.height(36.dp))
                                    CircularProgressIndicator(
                                        color = ElectricBlue,
                                        modifier = Modifier.size(48.dp),
                                        strokeWidth = 3.5.dp
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Text(
                                        text = "Matching audio fingerprint...",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Searching catalog for your song",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.cancelListening() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Cancel")
                                    }
                                }

                                is MusicIdentificationState.NoMatch -> {
                                    EmptyStateView(
                                        icon = Icons.Rounded.MusicOff,
                                        title = "Song Not Found",
                                        subtitle = current.message,
                                        actionLabel = "Try Again",
                                        onAction = { viewModel.startListening() }
                                    )
                                    OutlinedButton(
                                        onClick = onOpenMusicSearch,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Search Song Manually")
                                    }
                                }

                                is MusicIdentificationState.ConfigurationRequired -> {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f)),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = CyanAccent,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "Music Recognition Setup Required",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = current.reason,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(18.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Button(
                                                    onClick = onOpenMusicSearch,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.height(48.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = ElectricBlue
                                                    )
                                                ) {
                                                    Icon(Icons.Rounded.Search, contentDescription = null)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Search Music")
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.startListening() },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Retry")
                                                }
                                            }
                                        }
                                    }
                                }

                                is MusicIdentificationState.Error -> {
                                    ErrorStateView(
                                        message = current.message,
                                        onRetry = { viewModel.startListening() }
                                    )
                                }

                                is MusicIdentificationState.Matched -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
