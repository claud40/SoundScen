package com.soundscene.app.ui.screens.movie

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.soundscene.app.domain.download.DownloadMediaQuery
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.UiState
import com.soundscene.app.ui.components.ErrorStateView
import com.soundscene.app.ui.components.LoadingStateView
import com.soundscene.app.ui.components.MediaArtwork
import com.soundscene.app.ui.components.MovieWatchSection
import com.soundscene.app.ui.components.TmdbAttributionFooter
import com.soundscene.app.ui.components.VidMateDownloadSection
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.RestrainedRed
import com.soundscene.app.ui.theme.WarningAmber
import com.soundscene.app.utils.openSafeHttpsUrl

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MovieDetailsScreen(
    tmdbId: Int,
    category: MediaCategory,
    onBack: () -> Unit,
    onRecommendationClick: (tmdbId: Int, category: MediaCategory) -> Unit,
    viewModel: MovieDetailsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val state by viewModel.detailsState.collectAsStateWithLifecycle()
    val recommendations by viewModel.recommendations.collectAsStateWithLifecycle()
    val isFavourite by viewModel.isFavourite.collectAsStateWithLifecycle()

    LaunchedEffect(tmdbId, category) {
        viewModel.load(tmdbId, category)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (category == MediaCategory.TV) "TV Show Details" else "Movie Details") },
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
        when (val current = state) {
            UiState.Loading, UiState.Idle -> {
                LoadingStateView(
                    message = "Loading details from TMDB...",
                    modifier = Modifier.padding(innerPadding)
                )
            }

            is UiState.Error -> {
                ErrorStateView(
                    message = current.message,
                    onRetry = { viewModel.load(tmdbId, category) },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            is UiState.Empty -> Unit

            is UiState.Success -> {
                val media = current.data
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Cinematic Backdrop Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        media.backdropUrl?.let { backdrop ->
                            AsyncImage(
                                model = backdrop,
                                contentDescription = media.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                            MaterialTheme.colorScheme.background
                                        )
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            MediaArtwork(
                                imageUrl = media.posterUrl,
                                category = media.mediaCategory,
                                contentDescription = media.title,
                                modifier = Modifier
                                    .width(114.dp)
                                    .height(168.dp)
                                    .shadow(14.dp, RoundedCornerShape(14.dp)),
                                cornerRadius = 14
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = media.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val infoLine = listOfNotNull(
                                    media.releaseYear,
                                    media.runtimeMinutes?.let { "${it}m" },
                                    media.numberOfSeasons?.let { "$it Season${if (it == 1) "" else "s"}" }
                                ).joinToString(" • ")
                                if (infoLine.isNotBlank()) {
                                    Text(
                                        text = infoLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyanAccent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                media.voteAverage?.let { rating ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format("%.1f / 10", rating),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }

                        if (media.genres.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                media.genres.forEach { genre ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                        )
                                    ) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        media.director?.let { director ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Director: $director",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggleFavourite(media) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFavourite) RestrainedRed else ElectricBlue
                                )
                            ) {
                                Icon(
                                    imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isFavourite) "Saved" else "Favourite")
                            }

                            media.trailerUrl?.let { trailer ->
                                OutlinedButton(
                                    onClick = {
                                        openSafeHttpsUrl(context, trailer)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Trailer")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Check out ${media.title} (${media.releaseYear ?: ""}) discovered on SoundScene!"
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(share, "Share"))
                                    }
                                },
                                modifier = Modifier.height(50.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share")
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        MovieWatchSection(media = media)

                        Spacer(modifier = Modifier.height(14.dp))
                        VidMateDownloadSection(
                            query = DownloadMediaQuery(
                                title = media.title,
                                subtitle = media.releaseYear ?: media.mediaCategory.label,
                                category = media.mediaCategory,
                                releaseYear = media.releaseYear,
                                externalId = media.tmdbId.toString()
                            ),
                            onReturnToResults = onBack
                        )

                        if (media.overview.isNotBlank()) {
                            Spacer(modifier = Modifier.height(22.dp))
                            Text("Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = media.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (media.cast.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(22.dp))
                            Text("Main Cast", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 12.dp)
                            ) {
                                items(media.cast.take(12), key = { it.id }) { member ->
                                    Card(
                                        modifier = Modifier.width(108.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        ),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (member.profileUrl != null) {
                                                    AsyncImage(
                                                        model = member.profileUrl,
                                                        contentDescription = member.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = member.name,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            member.character?.let {
                                                Text(
                                                    text = it,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (recommendations.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(22.dp))
                            Text("Recommended Movies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(recommendations, key = { it.tmdbId }) { rec ->
                                    Column(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .clickable {
                                                onRecommendationClick(rec.tmdbId, rec.mediaCategory)
                                            }
                                    ) {
                                        MediaArtwork(
                                            imageUrl = rec.posterUrl,
                                            category = rec.mediaCategory,
                                            contentDescription = rec.title,
                                            modifier = Modifier
                                                .width(120.dp)
                                                .height(172.dp),
                                            cornerRadius = 12
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = rec.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        TmdbAttributionFooter()
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
