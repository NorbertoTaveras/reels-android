/*
 * Copyright (c) 2026 Norberto Taveras. All rights reserved.
 *
 * This source code is proprietary and confidential. Unauthorized copying,
 * modification, distribution, or use is prohibited.
 */

package com.norbertotaveras.reels.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

@Composable
internal fun rememberReelsNavigationState(): ReelsNavigationState {
    val selectedTab = rememberSaveable { mutableIntStateOf(0) }
    val roots = reelsBottomNavItems.map { it.route }
    val stacks = roots.map { root ->
        key(root) {
            val initialEntry = remember(root) { ReelsNavEntry(root) }
            rememberNavBackStack(initialEntry)
        }
    }
    return remember { ReelsNavigationState(selectedTab, roots, stacks) }
}

internal class ReelsNavigationState(
    selectedTab: MutableIntState,
    private val roots: List<ReelsDestination>,
    private val stacks: List<NavBackStack<NavKey>>,
) {
    private var selectedTabIndex by selectedTab
    private val currentStack get() = stacks[selectedTabIndex]
    val currentDestination get() = (currentStack.last() as ReelsNavEntry).destination

    fun navigate(destination: ReelsDestination) {
        if (currentDestination != destination) currentStack.add(ReelsNavEntry(destination))
    }

    fun openPlans(tab: String) {
        val entry = ReelsNavEntry(ReelsDestination.Plans(tab))
        if (currentDestination is ReelsDestination.Plans) {
            currentStack[currentStack.lastIndex] = entry
        } else {
            currentStack.add(entry)
        }
    }

    fun selectTab(destination: ReelsDestination, resetToRoot: Boolean = false) {
        val index = roots.indexOf(destination)
        require(index >= 0) { "Not a top-level destination: $destination" }
        selectedTabIndex = index
        if (resetToRoot) while (currentStack.size > 1) currentStack.removeLastOrNull()
    }

    fun goBack() {
        if (currentStack.size > 1) currentStack.removeLastOrNull()
        else if (selectedTabIndex != 0) selectedTabIndex = 0
    }

    @Composable
    fun entries(provider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        // Decorate every stack, including inactive tabs, so switching tabs retains its owners.
        val decorated = stacks.mapIndexed { index, stack ->
            key(roots[index]) {
                rememberDecoratedNavEntries(
                    backStack = stack,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = provider,
                )
            }
        }
        return if (selectedTabIndex == 0) decorated[0]
        else decorated[0] + decorated[selectedTabIndex]
    }
}

