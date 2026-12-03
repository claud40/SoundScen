package com.soundscene.app.ui.screens.movie

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.soundscene.app.ui.components.ErrorStateView
import com.soundscene.app.ui.components.LoadingStateView
import com.soundscene.app.ui.components.OfflineBanner
import com.soundscene.app.ui.components.PermissionRationaleCard
import com.soundscene.app.ui.components.RecognitionOrbButton
import com.soundscene.app.ui.components.WaveformVisualizer
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.RestrainedRed
import com.soundscene.app.utils.PermissionHelper
import com.soundscene.app.utils.PermissionStatus
import java.io.File

@Composable
fun MovieRecognitionScreen(
    onResultReady: () -> Unit,
    viewModel: MovieRecognitionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val capturedFrames by viewModel.capturedFrames.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var isCameraWorkspaceOpen by rememberSaveable { mutableStateOf(false) }

    var hasRequestedMic by rememberSaveable { mutableStateOf(false) }
    var micPermission by remember {
        mutableStateOf(
            PermissionHelper.evaluateStatus(context, Manifest.permission.RECORD_AUDIO, hasRequestedMic)
        )
    }
    var showMicRationale by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedMic = true
        micPermission = PermissionHelper.evaluateStatus(
            context,
            Manifest.permission.RECORD_AUDIO,
            hasRequestedMic
        )
        if (granted) {
            showMicRationale = false
            viewModel.selectMode(MovieRecognitionMode.AUDIO)
            viewModel.startAudioRecognition()
        } else {
            showMicRationale = true
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.selectMode(MovieRecognitionMode.VISUAL)
            viewModel.addSelectedFrames(uris)
            isCameraWorkspaceOpen = true
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is MovieRecognitionUiState.ResultReady) {
            isCameraWorkspaceOpen = false
            onResultReady()
            viewModel.resetToIdle()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (!isOnline) {
            OfflineBanner()
        }

        AnimatedContent(
            targetState = uiState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "movie_recognition_stage"
        ) { state ->
            when (state) {
                MovieRecognitionUiState.Analyzing -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LoadingStateView(
                                message = if (mode == MovieRecognitionMode.VISUAL) {
                                    "Analyzing visual scene clues & matching TMDB..."
                                } else {
                                    "Transcribing dialogue & matching candidate films on TMDB..."
                                }
                            )
                            OutlinedButton(
                                onClick = { viewModel.cancelAnalysis() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Cancel Analysis")
                            }
                        }
                    }
                }

                is MovieRecognitionUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ErrorStateView(
                            message = state.message,
                            onRetry = {
                                if (mode == MovieRecognitionMode.VISUAL) {
                                    viewModel.analyzeCapturedFrames()
                                } else {
                                    viewModel.startAudioRecognition()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { viewModel.resetToIdle() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Back to Options")
                        }
                    }
                }

                is MovieRecognitionUiState.RecordingAudio -> {
                    MovieAudioListeningSection(
                        elapsedSeconds = state.elapsedSeconds,
                        amplitude = state.amplitude,
                        onCancel = { viewModel.cancelAnalysis() }
                    )
                }

                MovieRecognitionUiState.Idle,
                is MovieRecognitionUiState.ResultReady -> {
                    if (isCameraWorkspaceOpen) {
                        VisualMovieCaptureSection(
                            context = context,
                            capturedFrames = capturedFrames,
                            onBackToOptions = { isCameraWorkspaceOpen = false },
                            onAddFrame = viewModel::addCapturedFrame,
                            onOpenGallery = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveFrame = viewModel::removeCapturedFrame,
                            onClearFrames = viewModel::clearCapturedFrames,
                            onAnalyze = {
                                viewModel.selectMode(MovieRecognitionMode.VISUAL)
                                viewModel.analyzeCapturedFrames()
                            }
                        )
                    } else {
                        MovieOptionsHub(
                            showMicRationale = showMicRationale,
                            micPermanentlyDenied = micPermission == PermissionStatus.PERMANENTLY_DENIED,
                            onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onOpenSettings = { PermissionHelper.openAppSettings(context) },
                            onStartAudioListening = {
                                val current = PermissionHelper.evaluateStatus(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                    hasRequestedMic
                                )
                                micPermission = current
                                if (current == PermissionStatus.GRANTED) {
                                    showMicRationale = false
                                    viewModel.selectMode(MovieRecognitionMode.AUDIO)
                                    viewModel.startAudioRecognition()
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onOpenCamera = {
                                showMicRationale = false
                                viewModel.selectMode(MovieRecognitionMode.VISUAL)
                                isCameraWorkspaceOpen = true
                            },
                            onPickFromGallery = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieOptionsHub(
    showMicRationale: Boolean,
    micPermanentlyDenied: Boolean,
    onRequestMic: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartAudioListening: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickFromGallery: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Identify Movie or Series",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Choose how you'd like to discover what's playing on screen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (showMicRationale) {
            PermissionRationaleCard(
                title = "Microphone Access Needed",
                explanation = "SoundScene captures an 8-second dialogue & score clip to search for candidate movies and TV series.",
                isPermanentlyDenied = micPermanentlyDenied,
                onRequestPermission = onRequestMic,
                onOpenSettings = onOpenSettings
            )
        }

        // Option 1: Audio Recognition
        RecognitionOptionCard(
            title = "Audio Recognition",
            description = "Listen to spoken dialogue, score cues, or trailer audio to find candidate films and TV shows.",
            icon = Icons.Rounded.Mic,
            accent = ElectricBlue,
            primaryActionLabel = "Start Listening",
            onPrimaryAction = onStartAudioListening
        )

        // Option 2: Visual Recognition
        RecognitionOptionCard(
            title = "Visual Recognition",
            description = "Point your camera at a screen or capture up to 4 scene frames for AI-assisted visual identification.",
            icon = Icons.Rounded.CameraAlt,
            accent = CyanAccent,
            primaryActionLabel = "Open Camera",
            onPrimaryAction = onOpenCamera,
            secondaryActionLabel = "Select Scene from Gallery",
            onSecondaryAction = onPickFromGallery
        )
    }
}

@Composable
private fun RecognitionOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.10f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (accent == CyanAccent) ElectricBlue else accent
                )
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(primaryActionLabel, fontWeight = FontWeight.SemiBold)
            }

            if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}

@Composable
private fun VisualMovieCaptureSection(
    context: Context,
    capturedFrames: List<Uri>,
    onBackToOptions: () -> Unit,
    onAddFrame: (Uri) -> Unit,
    onOpenGallery: () -> Unit,
    onRemoveFrame: (Uri) -> Unit,
    onClearFrames: () -> Unit,
    onAnalyze: () -> Unit
) {
    var hasRequestedCamera by rememberSaveable { mutableStateOf(false) }
    var cameraPermission by remember {
        mutableStateOf(
            PermissionHelper.evaluateStatus(context, Manifest.permission.CAMERA, hasRequestedCamera)
        )
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        hasRequestedCamera = true
        cameraPermission = PermissionHelper.evaluateStatus(
            context,
            Manifest.permission.CAMERA,
            hasRequestedCamera
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var captureError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackToOptions,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to options"
                    )
                }
                Text(
                    text = "Visual Scene Capture",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f))
            ) {
                Text(
                    text = "${capturedFrames.size}/4",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (cameraPermission != PermissionStatus.GRANTED) {
            PermissionRationaleCard(
                title = "Camera Access Needed",
                explanation = "SoundScene uses your camera to capture frames of a movie or TV scene on screen for AI-assisted visual identification.",
                isPermanentlyDenied = cameraPermission == PermissionStatus.PERMANENTLY_DENIED,
                onRequestPermission = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                onOpenSettings = { PermissionHelper.openAppSettings(context) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOpenGallery,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select Scene Image from Gallery")
            }
        } else {
            // Native CameraX Preview with Capture Controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        ElectricBlue.copy(alpha = 0.4f),
                        RoundedCornerShape(22.dp)
                    )
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture
                                )
                            }.onFailure {
                                captureError = "Camera preview unavailable on this device."
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )

                // Bottom Capture Controls Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                        .padding(vertical = 14.dp, horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenGallery,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Select image",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue)
                            .border(3.dp, Color.White, CircleShape)
                            .clickable(enabled = capturedFrames.size < 4) {
                                val scenesDir = File(context.cacheDir, "scenes").apply { mkdirs() }
                                val photoFile = File(scenesDir, "scene_${System.currentTimeMillis()}.jpg")
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                                imageCapture.takePicture(
                                    outputOptions,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                photoFile
                                            )
                                            onAddFrame(uri)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            captureError = exception.message ?: "Failed to capture frame."
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Capture Frame",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = onClearFrames,
                        enabled = capturedFrames.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Retake all",
                            tint = if (capturedFrames.isNotEmpty()) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        captureError?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = RestrainedRed)
        }

        if (capturedFrames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Captured Frames", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onClearFrames) {
                    Text("Clear All", color = RestrainedRed)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(capturedFrames, key = { it.toString() }) { uri ->
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = "Captured scene frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { onRemoveFrame(uri) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(28.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove frame",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAnalyze,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Identify Scene", fontWeight = FontWeight.SemiBold)
            }
        } else if (cameraPermission == PermissionStatus.GRANTED) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Tap the shutter button to capture 1–4 frames from your screen, then tap Identify Scene.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MovieAudioListeningSection(
    elapsedSeconds: Int,
    amplitude: Float,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ElectricBlue.copy(alpha = 0.08f), MaterialTheme.colorScheme.background)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        RecognitionOrbButton(
            icon = Icons.Rounded.Mic,
            contentDescription = "Recording movie audio",
            isActive = true,
            onClick = {},
            size = 160.dp
        )
        Spacer(modifier = Modifier.height(16.dp))
        WaveformVisualizer(amplitude = amplitude, isListening = true)
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ElectricBlue.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
        ) {
            Text(
                text = "Listening to dialogue... ${elapsedSeconds}s / 8s",
                style = MaterialTheme.typography.titleMedium,
                color = CyanAccent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Cancel Recognition")
        }
    }
}
