/*
 * Copyright (c) 2026 Norberto Taveras. All rights reserved.
 *
 * This source code is proprietary and confidential. Unauthorized copying,
 * modification, distribution, or use is prohibited.
 */

package com.norbertotaveras.reels

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.norbertotaveras.reels.domain.account.model.TmdbAuthenticationCallback
import com.norbertotaveras.reels.domain.settings.model.AppSettings
import com.norbertotaveras.reels.domain.settings.model.AppTheme
import com.norbertotaveras.reels.domain.settings.usecase.ObserveSettingsUseCase
import com.norbertotaveras.reels.presentation.navigation.ReelsNavHost
import com.norbertotaveras.reels.presentation.ui.theme.ReelsTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var observeSettingsUseCase: ObserveSettingsUseCase
    private var tmdbAuthCallbackId by mutableStateOf<Long?>(null)
    private var deepLinkRequest by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleIntent(intent)
        } else {
            deepLinkRequest = savedInstanceState.getString(PENDING_DEEP_LINK)
            tmdbAuthCallbackId = if (savedInstanceState.containsKey(PENDING_AUTH_CALLBACK)) {
                savedInstanceState.getLong(PENDING_AUTH_CALLBACK)
            } else null
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val settings by observeSettingsUseCase().collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val systemInDarkTheme = isSystemInDarkTheme()
            val darkTheme = when (settings.theme) {
                AppTheme.System -> systemInDarkTheme
                AppTheme.Dark -> true
                AppTheme.Light -> false
            }

            ReelsTheme(
                darkTheme = darkTheme,
                imageQuality = settings.imageQuality
            ) {
                ReelsNavHost(
                    modifier = Modifier.fillMaxSize(),
                    tmdbAuthCallbackId = tmdbAuthCallbackId,
                    onTmdbAuthCallbackConsumed = { callbackId ->
                        if (tmdbAuthCallbackId == callbackId) {
                            tmdbAuthCallbackId = null
                        }
                    },
                    deepLinkRequest = deepLinkRequest,
                    onDeepLinkConsumed = { request ->
                        if (deepLinkRequest == request) deepLinkRequest = null
                    },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        deepLinkRequest?.let { outState.putString(PENDING_DEEP_LINK, it) }
        tmdbAuthCallbackId?.let { outState.putLong(PENDING_AUTH_CALLBACK, it) }
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val callbackUri = intent?.data ?: return
        val isTmdbCallback = callbackUri.scheme == TmdbAuthenticationCallback.SCHEME &&
            callbackUri.host == TmdbAuthenticationCallback.HOST &&
            callbackUri.path == TmdbAuthenticationCallback.PATH

        if (isTmdbCallback) {
            tmdbAuthCallbackId = SystemClock.elapsedRealtimeNanos()
            return
        }

        if (callbackUri.scheme == "reels") {
            deepLinkRequest = when (callbackUri.host) {
                "plans" -> "plans:${callbackUri.getQueryParameter("tab") ?: "releases"}"
                "movie" -> callbackUri.pathSegments.firstOrNull()?.let { "movie:$it" }
                else -> null
            }
        }
    }

    private companion object {
        const val PENDING_DEEP_LINK = "reels.pendingDeepLink"
        const val PENDING_AUTH_CALLBACK = "reels.pendingAuthCallback"
    }
}
