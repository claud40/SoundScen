package com.soundscene.app.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.domain.model.MovieMedia
import com.soundscene.app.domain.model.UiState
import com.soundscene.app.ui.components.EmptyStateView
import com.soundscene.app.ui.components.ErrorStateView
import com.soundscene.app.ui.components.LoadingStateView
import com.soundscene.app.ui.components.MediaArtwork
import com.soundscene.app.ui.components.MediaRowCard
import com.soundscene.app.ui.components.OfflineBanner
import com.soundscene.app.ui.components.TmdbAttributionFooter
import com.soundscene.app.ui.theme.CyanAccent
import com.soundscene.app.ui.theme.ElectricBlue
import com.soundscene.app.ui.theme.WarningAmber
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchExploreScreen(
    onBack: () -> Unit,
    onMovieClick: (tmdbId: Int, category: MediaCategory) -> Unit,
    onMusicTrackClick: (trackId: String) -> Unit,
    initialQuery: String = "",
    initialTab: String = "MOVIES",
    viewModel: SearchExploreViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val trendingState by viewModel.trendingState.collectAsStateWithLifecycle()
    val popularState by viewModel.popularState.collectAsStateWithLifecycle()
    val featuredMusicState by viewModel.featuredMusicState.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val visibleRecentSearches = if (activeTab == SearchCategoryTab.MUSIC) {
        recentSearches.filter { it.categoryFilter.equals(SearchCategoryTab.MUSIC.name, ignoreCase = true) }
    } else {
        recentSearches
    }

    LaunchedEffect(initialQuery, initialTab) {
        viewModel.applyInitialNavigation(initialQuery, initialTab)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Search & Explore",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (!isOnline) {
                OfflineBanner()
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            when (activeTab) {
                                SearchCategoryTab.MOVIES -> "Search movies by title..."
                                SearchCategoryTab.TV -> "Search TV shows..."
                                SearchCategoryTab.MUSIC -> "Search songs or artists..."
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CyanAccent
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = viewModel::clearSearch,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.executeSearch() }),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SearchCategoryTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) ElectricBlue
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .clickable { viewModel.selectTab(tab) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (searchState is UiState.Idle && visibleRecentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = viewModel::clearRecentSearches) {
                                Text("Clear", color = ElectricBlue)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(visibleRecentSearches, key = { it.id }) { item ->
                                InputChip(
                                    selected = false,
                                    onClick = { viewModel.executeRecentSearch(item) },
                                    label = {
                                        Text(
                                            text = item.query,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = InputChipDefaults.inputChipBorder(
                                        enabled = true,
                                        selected = false,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                    ),
                                    colors = InputChipDefaults.inputChipColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = CyanAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable {
                                                    viewModel.deleteRecentSearch(item.id)
                                                }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                when (val currentSearch = searchState) {
                    UiState.Loading -> {
                        item { LoadingStateView("Searching...") }
                    }
                    is UiState.Error -> {
                        item {
                            ErrorStateView(
                                message = currentSearch.message,
                                onRetry = { viewModel.executeSearch() }
                            )
                        }
                    }
                    is UiState.Empty -> {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.SearchOff,
                                title = "No Results",
                                subtitle = currentSearch.message,
                                actionLabel = "Clear Search",
                                onAction = viewModel::clearSearch
                            )
                        }
                    }
                    is UiState.Success -> {
                        items(currentSearch.data.movies, key = { "${it.mediaCategory}_${it.tmdbId}" }) { movie ->
                            MediaRowCard(
                                title = movie.title,
                                subtitle = movie.overview.ifBlank { movie.mediaCategory.label },
                                category = movie.mediaCategory,
                                artworkUrl = movie.posterUrl,
                                metaBadge = listOfNotNull(
                                    movie.releaseYear,
                                    movie.voteAverage?.let {
                                        "★ ${String.format(Locale.US, "%.1f", it)}"
                                    }
                                ).joinToString(" • "),
                                onClick = { onMovieClick(movie.tmdbId, movie.mediaCategory) }
                            )
                        }
                        items(currentSearch.data.music, key = { it.id }) { track ->
                            MediaRowCard(
                                title = track.title,
                                subtitle = track.artist,
                                category = MediaCategory.MUSIC,
                                artworkUrl = track.artworkUrl,
                                metaBadge = listOfNotNull(track.album, track.genre)
                                    .joinToString(" • "),
                                onClick = {
                                    scope.launch {
                                        val savedId = viewModel.saveAndOpenMusicTrack(track)
                                        onMusicTrackClick(savedId)
                                    }
                                }
                            )
                        }
                    }
                    UiState.Idle -> {
                        if (activeTab == SearchCategoryTab.MUSIC) {
                            item {
                                Text(
                                    text = "Discover Music",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val musicQuickTopics = listOf(
                                        "Pop Hits",
                                        "Synthwave",
                                        "Hip Hop",
                                        "Indie Acoustic",
                                        "Film Soundtracks",
                                        "Afrobeats"
                                    )
                                    items(musicQuickTopics) { topic ->
                                        InputChip(
                                            selected = false,
                                            onClick = { viewModel.executeSearch(topic) },
                                            label = { Text(topic) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = InputChipDefaults.inputChipBorder(
                                                enabled = true,
                                                selected = false,
                                                borderColor = ElectricBlue.copy(alpha = 0.4f)
                                            ),
                                            colors = InputChipDefaults.inputChipColors(
                                                containerColor = MaterialTheme.colorScheme.surface
                                            )
                                        )
                                    }
                                }
                            }
                            when (val musicFeed = featuredMusicState) {
                                UiState.Loading, UiState.Idle -> {
                                    item { LoadingStateView("Loading music...") }
                                }
                                is UiState.Error -> {
                                    item {
                                        ErrorStateView(
                                            message = musicFeed.message,
                                            onRetry = { viewModel.loadMusicExploreFeed(force = true) }
                                        )
                                    }
                                }
                                is UiState.Empty -> {
                                    item {
                                        Text(
                                            text = musicFeed.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    item {
                                        Text(
                                            text = "Popular Songs",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    items(musicFeed.data, key = { it.id }) { track ->
                                        MediaRowCard(
                                            title = track.title,
                                            subtitle = track.artist,
                                            category = MediaCategory.MUSIC,
                                            artworkUrl = track.artworkUrl,
                                            metaBadge = listOfNotNull(track.album, track.genre)
                                                .joinToString(" • "),
                                            onClick = {
                                                scope.launch {
                                                    val savedId = viewModel.saveAndOpenMusicTrack(track)
                                                    onMusicTrackClick(savedId)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            item {
                                ExploreCarouselSection(
                                    title = "Trending Now",
                                    state = trendingState,
                                    onRetry = { viewModel.loadExploreFeeds(force = true) },
                                    onMovieClick = onMovieClick
                                )
                            }
                            item {
                                ExploreCarouselSection(
                                    title = "Popular Movies",
                                    state = popularState,
                                    onRetry = { viewModel.loadExploreFeeds(force = true) },
                                    onMovieClick = onMovieClick
                                )
                            }
                        }
                    }
                }

                if (activeTab != SearchCategoryTab.MUSIC) {
                    item {
                        TmdbAttributionFooter()
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreCarouselSection(
    title: String,
    state: UiState<List<MovieMedia>>,
    onRetry: () -> Unit,
    onMovieClick: (Int, MediaCategory) -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        when (state) {
            UiState.Loading, UiState.Idle -> LoadingStateView("Loading $title...")
            is UiState.Error -> ErrorStateView(state.message, onRetry = onRetry)
            is UiState.Empty -> Text(
                text = state.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            is UiState.Success -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.data, key = { it.tmdbId }) { movie ->
                        Card(
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onMovieClick(movie.tmdbId, movie.mediaCategory) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Box {
                                    MediaArtwork(
                                        imageUrl = movie.posterUrl,
                                        category = movie.mediaCategory,
                                        contentDescription = movie.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(172.dp),
                                        cornerRadius = 12
                                    )
                                    movie.voteAverage?.takeIf { it > 0.0 }?.let { score ->
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                                            border = BorderStroke(
                                                1.dp,
                                                WarningAmber.copy(alpha = 0.45f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = 6.dp,
                                                    vertical = 3.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = WarningAmber,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", score),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = movie.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                movie.releaseYear?.let { year ->
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = year,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
