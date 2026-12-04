package com.soundscene.app.ui.screens.movie

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.soundscene.app.domain.download.DownloadMediaQuery
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieCandidate
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.repository.FavouritesRepository
import com.soundscene.app.ui.components.ConfidenceBadge
import com.soundscene.app.ui.components.EmptyStateView
import com.soundscene.app.ui.components.MediaArtwork
import com.soundscene.app.ui.components.MovieWatchSection
import com.soundscene.app.ui.components.TmdbAttributionFooter
import com.soundscene.app.ui.components.VidMateDownloadSection
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.RestrainedRed
import com.soundscene.app.ui.theme.WarningAmber
import com.soundscene.app.utils.openSafeHttpsUrl
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieResultViewModel @Inject constructor(
    resultHolder: MovieRecognitionResultHolder,
    private val favouritesRepository: FavouritesRepository
) : ViewModel() {
    val result = resultHolder.latestResult

    val favouriteKeys: StateFlow<Set<String>> = favouritesRepository.observeAllFavourites()
        .map { list -> list.map { "${it.mediaCategory.name}:${it.externalId}" }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggleFavourite(media: MovieMedia) {
        viewModelScope.launch {
            favouritesRepository.toggleFavouriteMovie(media)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieResultScreen(
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onCandidateClick: (tmdbId: Int, category: MediaCategory) -> Unit,
    viewModel: MovieResultViewModel = hiltViewModel()
) {
    val result by viewModel.result.collectAsStateWithLifecycle()
    val favouriteKeys by viewModel.favouriteKeys.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recognition Results") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val current = result
        if (current == null) {
            EmptyStateView(
                icon = Icons.Rounded.MovieFilter,
                title = "No Recognition Result",
                subtitle = "Run an audio or visual movie recognition scan to inspect candidate matches.",
                actionLabel = "Scan Now",
                onAction = onRetry,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        ConfidenceBadge(confidence = current.overallConfidence)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = current.method.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = current.summaryNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!current.transcript.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Detected Dialogue:",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanAccent
                            )
                            Text(
                                text = "\"${current.transcript}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (current.detectedClues.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Clues: ${current.detectedClues.joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (current.candidates.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.MovieFilter,
                        title = "Inconclusive Match",
                        subtitle = "No reliable TMDB title could be matched from this sample. Try capturing a clearer scene or dialogue.",
                        actionLabel = "Try Again",
                        onAction = onRetry
                    )
                }
            } else {
                items(current.candidates, key = { "${it.media.mediaCategory}_${it.media.tmdbId}" }) { candidate ->
                    val favKey = "${candidate.media.mediaCategory.name}:${candidate.media.tmdbId}"
                    val isFav = favouriteKeys.contains(favKey)

                    MovieCandidateCard(
                        candidate = candidate,
                        isFavourite = isFav,
                        onOpenDetails = {
                            onCandidateClick(candidate.media.tmdbId, candidate.media.mediaCategory)
                        },
                        onToggleFavourite = { viewModel.toggleFavourite(candidate.media) },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Discovered on SoundScene: ${candidate.media.title} (${candidate.media.releaseYear ?: ""})"
                                )
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(share, "Share Movie"))
                            }
                        },
                        onWatchTrailer = { url ->
                            openSafeHttpsUrl(context, url)
                        }
                    )
                }
            }

            if (current.candidates.isNotEmpty()) {
                item {
                    val topMedia = current.candidates.first().media
                    MovieWatchSection(media = topMedia)
                }
                item {
                    val topMedia = current.candidates.first().media
                    VidMateDownloadSection(
                        query = DownloadMediaQuery(
                            title = topMedia.title,
                            subtitle = topMedia.releaseYear ?: topMedia.mediaCategory.label,
                            category = topMedia.mediaCategory,
                            releaseYear = topMedia.releaseYear,
                            externalId = topMedia.tmdbId.toString()
                        ),
                        onReturnToResults = onBack
                    )
                }
            }

            item {
                TmdbAttributionFooter()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovieCandidateCard(
    candidate: MovieCandidate,
    isFavourite: Boolean,
    onOpenDetails: () -> Unit,
    onToggleFavourite: () -> Unit,
    onShare: () -> Unit,
    onWatchTrailer: (String) -> Unit
) {
    val media = candidate.media
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.28f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                MediaArtwork(
                    imageUrl = media.posterUrl,
                    category = media.mediaCategory,
                    contentDescription = media.title,
                    modifier = Modifier
                        .width(104.dp)
                        .height(154.dp)
                        .shadow(10.dp, RoundedCornerShape(14.dp)),
                    cornerRadius = 14
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    ConfidenceBadge(confidence = candidate.confidence)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        media.releaseYear?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        media.voteAverage?.let { rating ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format("%.1f", rating),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (media.genres.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            media.genres.take(3).forEach { genre ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (media.cast.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Cast: ${media.cast.take(3).joinToString(", ") { it.name }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (media.overview.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = media.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = candidate.matchReason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onToggleFavourite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFavourite) RestrainedRed else ElectricBlue
                    )
                ) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFavourite) "Saved" else "Favourite")
                }

                if (media.trailerUrl != null) {
                    OutlinedButton(
                        onClick = { onWatchTrailer(media.trailerUrl) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trailer")
                    }
                }

                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
