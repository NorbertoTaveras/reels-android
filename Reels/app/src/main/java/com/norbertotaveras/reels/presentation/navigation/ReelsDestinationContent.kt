/*
 * Copyright (c) 2026 Norberto Taveras. All rights reserved.
 *
 * This source code is proprietary and confidential. Unauthorized copying,
 * modification, distribution, or use is prohibited.
 */

package com.norbertotaveras.reels.presentation.navigation

import androidx.compose.runtime.Composable
import com.norbertotaveras.reels.presentation.features.discover.DiscoverRoute
import com.norbertotaveras.reels.presentation.features.home.MoviesListRoute
import com.norbertotaveras.reels.presentation.features.library.FavoritesRoute
import com.norbertotaveras.reels.presentation.features.movie.cast.MovieCastRoute
import com.norbertotaveras.reels.presentation.features.movie.category.MovieCategoryRoute
import com.norbertotaveras.reels.presentation.features.movie.details.MovieDetailsRoute
import com.norbertotaveras.reels.presentation.features.person.details.CastDetailsRoute
import com.norbertotaveras.reels.presentation.features.person.filmography.FilmographyRoute
import com.norbertotaveras.reels.presentation.features.plans.overview.PlansRoute
import com.norbertotaveras.reels.presentation.features.search.SearchRoute
import com.norbertotaveras.reels.presentation.features.settings.SettingsRoute

@Composable
internal fun ReelsDestinationContent(
    destination: ReelsDestination,
    navigation: ReelsNavigationState,
    openExternalUrl: (String) -> Unit,
    tmdbAuthCallbackId: Long?,
    onTmdbAuthCallbackConsumed: (Long) -> Unit,
) {
    val openMovie: (Int) -> Unit = { navigation.navigate(ReelsDestination.MovieDetails(it)) }
    val openPerson: (Int) -> Unit = { navigation.navigate(ReelsDestination.CastDetails(it)) }
    when (destination) {
        ReelsDestination.Home -> MoviesListRoute(
            onMovieClick = openMovie,
            onSeeAllClick = { navigation.navigate(ReelsDestination.MovieCategory(it)) },
        )
        ReelsDestination.Search -> SearchRoute(onMovieClick = openMovie)
        ReelsDestination.Discover -> DiscoverRoute(onMovieClick = openMovie)
        ReelsDestination.Library -> FavoritesRoute(
            onMovieClick = openMovie,
            onPersonClick = openPerson,
            onNavigateToSettings = {
                navigation.selectTab(ReelsDestination.Settings, resetToRoot = true)
            },
        )
        ReelsDestination.Settings -> SettingsRoute(
            onNavigateToLibrary = {
                navigation.selectTab(ReelsDestination.Library, resetToRoot = true)
            },
            onNavigateToPlans = { navigation.navigate(ReelsDestination.Plans()) },
            onOpenExternalUrl = openExternalUrl,
            tmdbAuthCallbackId = tmdbAuthCallbackId,
            onTmdbAuthCallbackConsumed = onTmdbAuthCallbackConsumed,
        )
        is ReelsDestination.MovieDetails -> MovieDetailsRoute(
            movieId = destination.movieId,
            onBackClick = navigation::goBack,
            onCastClick = openPerson,
            onCastSeeAllClick = { navigation.navigate(ReelsDestination.MovieCast(it)) },
            onTrailerClick = openExternalUrl,
            onSimilarMovieClick = openMovie,
        )
        is ReelsDestination.MovieCast -> MovieCastRoute(
            movieId = destination.movieId,
            onBackClick = navigation::goBack,
            onCastClick = openPerson,
        )
        is ReelsDestination.MovieCategory -> MovieCategoryRoute(
            categoryRoute = destination.category,
            onBackClick = navigation::goBack,
            onMovieClick = openMovie,
        )
        is ReelsDestination.CastDetails -> CastDetailsRoute(
            personId = destination.personId,
            onBackClick = navigation::goBack,
            onFilmographyClick = { navigation.navigate(ReelsDestination.Filmography(it)) },
            onMovieClick = openMovie,
        )
        is ReelsDestination.Filmography -> FilmographyRoute(
            personId = destination.personId,
            onBackClick = navigation::goBack,
            onMovieClick = openMovie,
        )
        is ReelsDestination.Plans -> PlansRoute(
            initialTab = destination.tab,
            onBrowseReleases = {
                navigation.selectTab(ReelsDestination.Search, resetToRoot = true)
            },
            onBrowseMovies = {
                navigation.selectTab(ReelsDestination.Discover, resetToRoot = true)
            },
            onBackClick = navigation::goBack,
            onMovieClick = openMovie,
        )
    }
}
