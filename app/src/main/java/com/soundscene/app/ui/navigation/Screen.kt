package com.soundscene.app.ui.navigation

import com.soundscene.app.domain.model.MediaCategory

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Home : Screen("home")
    data object Music : Screen("music")
    data object MusicResult : Screen("music_result/{trackId}") {
        fun createRoute(trackId: String): String = "music_result/$trackId"
    }
    data object Movies : Screen("movies")
    data object MovieResult : Screen("movie_result")
    data object MovieDetails : Screen("movie_details/{tmdbId}/{category}") {
        fun createRoute(tmdbId: Int, category: MediaCategory): String =
            "movie_details/$tmdbId/${category.name}"
    }
    data object Discoveries : Screen("discoveries")
    data object Favourites : Screen("favourites")
    data object Search : Screen("search?query={query}&tab={tab}") {
        fun createRoute(query: String? = null, tab: String = "MOVIES"): String {
            val encodedQuery = if (query.isNullOrBlank()) "" else android.net.Uri.encode(query)
            return "search?query=$encodedQuery&tab=$tab"
        }
    }
    data object Profile : Screen("profile")
    data object Settings : Screen("settings")
}
