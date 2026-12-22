/*
 * Copyright (c) 2026 Norberto Taveras. All rights reserved.
 *
 * This source code is proprietary and confidential. Unauthorized copying,
 * modification, distribution, or use is prohibited.
 */

package com.norbertotaveras.reels.presentation.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay

@Composable
fun ReelsNavHost(
    modifier: Modifier = Modifier,
    tmdbAuthCallbackId: Long? = null,
    onTmdbAuthCallbackConsumed: (Long) -> Unit = {},
    deepLinkRequest: String? = null,
    onDeepLinkConsumed: (String) -> Unit = {},
) {
    val navigation = rememberReelsNavigationState()
    val context = LocalContext.current
    // Nav3 caches entry content until its stack changes; callbacks must remain observable.
    val currentAuthCallbackId by rememberUpdatedState(tmdbAuthCallbackId)
    val currentAuthCallbackConsumed by rememberUpdatedState(onTmdbAuthCallbackConsumed)
    val openExternalUrl: (String) -> Unit = openExternalUrl@{ url ->
        val uri = url.toUri()
        if (!uri.scheme.equals("http", true) && !uri.scheme.equals("https", true)) {
            Toast.makeText(context, "Unsupported link", Toast.LENGTH_SHORT).show()
            return@openExternalUrl
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            })
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(tmdbAuthCallbackId) {
        if (tmdbAuthCallbackId != null) {
            navigation.selectTab(ReelsDestination.Settings, resetToRoot = true)
        }
    }
    LaunchedEffect(deepLinkRequest) {
        val request = deepLinkRequest ?: return@LaunchedEffect
        when {
            request.startsWith("plans:") ->
                navigation.openPlans(request.substringAfter(':'))
            request.startsWith("movie:") ->
                request.substringAfter(':').toIntOrNull()?.takeIf { it > 0 }?.let {
                    navigation.navigate(ReelsDestination.MovieDetails(it))
                }
        }
        onDeepLinkConsumed(request)
    }

    val current = navigation.currentDestination
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (reelsBottomNavItems.any { it.route == current }) {
                ReelsBottomNavigationBar(
                    currentRoute = current,
                    onItemClick = { navigation.selectTab(it) },
                )
            }
        },
    ) { innerPadding ->
        NavDisplay(
            entries = navigation.entries { key ->
                val entry = key as ReelsNavEntry
                NavEntry(key = key, contentKey = entry.id) {
                    ReelsDestinationContent(
                        destination = entry.destination,
                        navigation = navigation,
                        openExternalUrl = openExternalUrl,
                        tmdbAuthCallbackId = currentAuthCallbackId,
                        onTmdbAuthCallbackConsumed = currentAuthCallbackConsumed,
                    )
                }
            },
            onBack = { navigation.goBack() },
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }
}
