package com.soundscene.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.ui.components.SoundSceneBottomBar
import com.soundscene.app.ui.components.soundSceneBottomDestinations
import com.soundscene.app.ui.screens.discoveries.DiscoveriesScreen
import com.soundscene.app.ui.screens.favourites.FavouritesScreen
import com.soundscene.app.ui.screens.home.HomeScreen
import com.soundscene.app.ui.screens.movie.MovieDetailsScreen
import com.soundscene.app.ui.screens.movie.MovieRecognitionScreen
import com.soundscene.app.ui.screens.movie.MovieResultScreen
import com.soundscene.app.ui.screens.music.MusicRecognitionScreen
import com.soundscene.app.ui.screens.music.MusicResultScreen
import com.soundscene.app.ui.screens.onboarding.OnboardingScreen
import com.soundscene.app.ui.screens.profile.ProfileScreen
import com.soundscene.app.ui.screens.search.SearchExploreScreen
import com.soundscene.app.ui.screens.settings.SettingsScreen

@Composable
fun SoundSceneNavGraph(
    onboardingCompleted: Boolean,
    navController: NavHostController = rememberNavController()
) {
    val startDestination = if (onboardingCompleted) Screen.Home.route else Screen.Onboarding.route
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val topLevelRoutes = soundSceneBottomDestinations.map { it.route }.toSet()
    val showBottomBar = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                SoundSceneBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route -> navigateTopLevel(route) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
            enterTransition = {
                fadeIn(animationSpec = tween(220)) + slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(240),
                    initialOffset = { it / 12 }
                )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(180))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(180)) + slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220),
                    targetOffset = { it / 12 }
                )
            }
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onFinished = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    onIdentifyMusicClick = { navigateTopLevel(Screen.Music.route) },
                    onIdentifyMovieClick = { navigateTopLevel(Screen.Movies.route) },
                    onSearchClick = { navController.navigate(Screen.Search.createRoute()) },
                    onProfileClick = { navigateTopLevel(Screen.Profile.route) },
                    onFavouritesClick = { navController.navigate(Screen.Favourites.route) },
                    onDiscoveriesClick = { navigateTopLevel(Screen.Discoveries.route) },
                    onDiscoveryItemClick = { record ->
                        if (record.mediaCategory == MediaCategory.MUSIC) {
                            navController.navigate(Screen.MusicResult.createRoute(Uri.encode(record.externalId)))
                        } else {
                            record.externalId.toIntOrNull()?.let { tmdbId ->
                                navController.navigate(Screen.MovieDetails.createRoute(tmdbId, record.mediaCategory))
                            }
                        }
                    }
                )
            }

            composable(Screen.Music.route) {
                MusicRecognitionScreen(
                    onMatchFound = { trackId ->
                        navController.navigate(Screen.MusicResult.createRoute(Uri.encode(trackId)))
                    },
                    onOpenMusicSearch = {
                        navController.navigate(Screen.Search.createRoute(tab = "MUSIC"))
                    }
                )
            }

            composable(
                route = Screen.MusicResult.route,
                arguments = listOf(navArgument("trackId") { type = NavType.StringType })
            ) { entry ->
                val trackId = Uri.decode(entry.arguments?.getString("trackId").orEmpty())
                MusicResultScreen(
                    trackId = trackId,
                    onBack = { navController.popBackStack() },
                    onRetry = {
                        navController.popBackStack()
                        navigateTopLevel(Screen.Music.route)
                    },
                    onSearchTrack = { query ->
                        navController.navigate(Screen.Search.createRoute(query = query, tab = "MUSIC"))
                    }
                )
            }

            composable(Screen.Movies.route) {
                MovieRecognitionScreen(
                    onResultReady = {
                        navController.navigate(Screen.MovieResult.route)
                    }
                )
            }

            composable(Screen.MovieResult.route) {
                MovieResultScreen(
                    onBack = { navController.popBackStack() },
                    onRetry = { navController.popBackStack() },
                    onCandidateClick = { tmdbId, category ->
                        navController.navigate(Screen.MovieDetails.createRoute(tmdbId, category))
                    }
                )
            }

            composable(
                route = Screen.MovieDetails.route,
                arguments = listOf(
                    navArgument("tmdbId") { type = NavType.IntType },
                    navArgument("category") { type = NavType.StringType }
                )
            ) { entry ->
                val tmdbId = entry.arguments?.getInt("tmdbId") ?: 0
                val categoryName = entry.arguments?.getString("category") ?: MediaCategory.MOVIE.name
                val category = runCatching { MediaCategory.valueOf(categoryName) }
                    .getOrDefault(MediaCategory.MOVIE)

                MovieDetailsScreen(
                    tmdbId = tmdbId,
                    category = category,
                    onBack = { navController.popBackStack() },
                    onRecommendationClick = { recId, recCategory ->
                        navController.navigate(Screen.MovieDetails.createRoute(recId, recCategory))
                    }
                )
            }

            composable(Screen.Discoveries.route) {
                DiscoveriesScreen(
                    onOpenRecord = { record ->
                        if (record.mediaCategory == MediaCategory.MUSIC) {
                            navController.navigate(Screen.MusicResult.createRoute(Uri.encode(record.externalId)))
                        } else {
                            record.externalId.toIntOrNull()?.let { tmdbId ->
                                navController.navigate(Screen.MovieDetails.createRoute(tmdbId, record.mediaCategory))
                            }
                        }
                    },
                    onExploreClick = { navController.navigate(Screen.Search.createRoute()) }
                )
            }

            composable(Screen.Favourites.route) {
                FavouritesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFavourite = { item ->
                        if (item.mediaCategory == MediaCategory.MUSIC) {
                            navController.navigate(Screen.MusicResult.createRoute(Uri.encode(item.externalId)))
                        } else {
                            item.externalId.toIntOrNull()?.let { tmdbId ->
                                navController.navigate(Screen.MovieDetails.createRoute(tmdbId, item.mediaCategory))
                            }
                        }
                    },
                    onExploreClick = { navController.navigate(Screen.Search.createRoute()) }
                )
            }

            composable(
                route = Screen.Search.route,
                arguments = listOf(
                    navArgument("query") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("tab") {
                        type = NavType.StringType
                        defaultValue = "MOVIES"
                    }
                )
            ) { entry ->
                val rawQuery = entry.arguments?.getString("query").orEmpty()
                val initialQuery = runCatching { Uri.decode(rawQuery) }.getOrDefault(rawQuery)
                val initialTab = entry.arguments?.getString("tab").orEmpty()
                SearchExploreScreen(
                    initialQuery = initialQuery,
                    initialTab = initialTab,
                    onBack = { navController.popBackStack() },
                    onMovieClick = { tmdbId, category ->
                        navController.navigate(Screen.MovieDetails.createRoute(tmdbId, category))
                    },
                    onMusicTrackClick = { trackId ->
                        navController.navigate(Screen.MusicResult.createRoute(Uri.encode(trackId)))
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onOpenFavourites = { navController.navigate(Screen.Favourites.route) },
                    onOpenSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onManageAccount = {
                        navController.popBackStack()
                        navigateTopLevel(Screen.Profile.route)
                    }
                )
            }
        }
        }
    }
}
