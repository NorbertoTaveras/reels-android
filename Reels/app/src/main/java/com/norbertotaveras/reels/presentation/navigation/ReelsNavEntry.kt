/*
 * Copyright (c) 2026 Norberto Taveras. All rights reserved.
 *
 * This source code is proprietary and confidential. Unauthorized copying,
 * modification, distribution, or use is prohibited.
 */

package com.norbertotaveras.reels.presentation.navigation

import androidx.navigation3.runtime.NavKey
import java.util.UUID
import kotlinx.serialization.Serializable

// Identity belongs to a visit, not a movie: A -> B -> A needs independent entry state.
@Serializable
internal data class ReelsNavEntry(
    val destination: ReelsDestination,
    val id: String = UUID.randomUUID().toString(),
) : NavKey

