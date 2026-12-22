/*
 * Copyright (c) 2026 Norberto Taveras. All rights reserved.
 *
 * This source code is proprietary and confidential. Unauthorized copying,
 * modification, distribution, or use is prohibited.
 */

package com.norbertotaveras.reels.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ReelsDestination {
    @Serializable
    data object Home : ReelsDestination

    @Serializable
    data object Search : ReelsDestination

    @Serializable
    data object Discover : ReelsDestination

    @Serializable
    data object Library : ReelsDestination

    @Serializable
    data object Settings : ReelsDestination

    @Serializable
    data class MovieDetails(val movieId: Int) : ReelsDestination

    @Serializable
    data class MovieCast(val movieId: Int) : ReelsDestination

    @Serializable
    data class MovieCategory(val category: String) : ReelsDestination

    @Serializable
    data class CastDetails(val personId: Int) : ReelsDestination

    @Serializable
    data class Filmography(val personId: Int) : ReelsDestination

    @Serializable
    data class Plans(val tab: String = "releases") : ReelsDestination
}

