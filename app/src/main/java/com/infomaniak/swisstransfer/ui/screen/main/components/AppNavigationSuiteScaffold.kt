/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2024-2026 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.swisstransfer.ui.screen.main.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.infomaniak.core.ui.compose.margin.Margin
import com.infomaniak.multiplatform_swisstransfer.common.matomo.MatomoCategory
import com.infomaniak.swisstransfer.R
import com.infomaniak.swisstransfer.ui.LocalUser
import com.infomaniak.swisstransfer.ui.NewTransferActivity
import com.infomaniak.swisstransfer.ui.components.BrandTopAppBar
import com.infomaniak.swisstransfer.ui.components.LargeButton
import com.infomaniak.swisstransfer.ui.components.SwissTransferFab
import com.infomaniak.swisstransfer.ui.components.SwissTransferTopAppBar
import com.infomaniak.swisstransfer.ui.images.AppImages.AppIcons
import com.infomaniak.swisstransfer.ui.images.icons.Add
import com.infomaniak.swisstransfer.ui.navigation.ArrowAnimationState
import com.infomaniak.swisstransfer.ui.navigation.MainNavigation
import com.infomaniak.swisstransfer.ui.navigation.NavigationItem
import com.infomaniak.swisstransfer.ui.navigation.rememberArrowAnimationState
import com.infomaniak.swisstransfer.ui.theme.SwissTransferTheme
import kotlinx.coroutines.launch

/**
 * Layout for a [NavigationSuiteScaffold]'s content. This function wraps the [content] and places
 * the [NavigationSuite] component according to the given [layoutType].
 *
 * @param layoutType The current [NavigationSuiteType]. It determines whether
 * the app will use a bottom navigation bar ([NavigationSuiteType.NavigationBar]),
 * a navigation rail ([NavigationSuiteType.NavigationRail]) or a navigation drawer
 * ([NavigationSuiteType.NavigationDrawer]).
 *
 * @param navigationItems The navigation items to be displayed.
 *
 * @param currentDestination The current selected item in the navigation suite. It represents
 * the active navigation item that the user is currently on, which will be highlighted or selected
 * in the navigation UI.
 *
 * @param navigateToSelectedItem A lambda function that handles the navigation logic when a user
 * selects a different item in the navigation suite. It receives the selected [MainNavigation]
 * item and performs the necessary navigation.
 *
 * @param content The content of your screen
 */
@Composable
fun AppNavigationSuiteScaffold(
    layoutType: NavigationSuiteType,
    navigationItems: List<NavigationItem>,
    currentDestination: MainNavigation,
    isBottomBarHidden: () -> Boolean,
    navigateToSelectedItem: (MainNavigation) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = SwissTransferTheme.materialColors.background
    ) {
        NavigationSuiteScaffoldLayout(
            navigationSuite = {
                when (layoutType) {
                    NavigationSuiteType.None -> Unit
                    NavigationSuiteType.NavigationBar -> {
                        if (!isBottomBarHidden()) AppNavigationBar(navigationItems, currentDestination, navigateToSelectedItem)
                    }
                    NavigationSuiteType.NavigationRail -> AppNavigationRail(
                        navigationItems,
                        currentDestination,
                        navigateToSelectedItem
                    )
                    else -> AppNavigationDrawer(navigationItems, currentDestination, navigateToSelectedItem)
                }
            },
            layoutType = layoutType,
        ) {
            Box(
                modifier = Modifier.consumeWindowInsets(
                    when (layoutType) {
                        NavigationSuiteType.NavigationBar -> NavigationBarDefaults.windowInsets.only(WindowInsetsSides.Bottom)
                        NavigationSuiteType.NavigationRail -> NavigationRailDefaults.windowInsets.only(WindowInsetsSides.Start)
                        NavigationSuiteType.NavigationDrawer -> DrawerDefaults.windowInsets.only(WindowInsetsSides.Start)
                        else -> WindowInsets(0, 0, 0, 0)
                    },
                ),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun AppNavigationBar(
    navigationItems: List<NavigationItem>,
    currentDestination: MainNavigation,
    onClick: (MainNavigation) -> Unit,
) {
    val scope = rememberCoroutineScope()
    NavigationBar(containerColor = SwissTransferTheme.colors.navigationItemBackground) {
        navigationItems.forEach { navigationItem ->
            val arrowAnimationState = rememberArrowAnimationState()
            val selected = currentDestination::class == navigationItem.destination::class

            NavigationBarItem(
                icon = { NavigationIcon(isNavigationBar = true, navigationItem, arrowAnimationState) },
                label = { NavigationLabel(navigationItem) },
                selected = selected,
                onClick = {
                    if (!selected) scope.launch { arrowAnimationState.play() }
                    onClick(navigationItem.destination)
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppNavigationRail(
    navigationItems: List<NavigationItem>,
    currentDestination: MainNavigation,
    onClick: (MainNavigation) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.width(IntrinsicSize.Min),
    ) {
        SwissTransferTopAppBar()

        Row {
            NavigationRail(
                containerColor = SwissTransferTheme.colors.navigationItemBackground,
                windowInsets = NavigationRailDefaults.windowInsets.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                ),
            ) {
                navigationItems.forEach { navigationItem ->
                    val arrowAnimationState = rememberArrowAnimationState()
                    val selected = currentDestination::class == navigationItem.destination::class

                    NavigationRailItem(
                        modifier = Modifier.padding(horizontal = Margin.Mini, vertical = Margin.Medium),
                        selected = selected,
                        onClick = {
                            if (!selected) scope.launch { arrowAnimationState.play() }
                            onClick(navigationItem.destination)
                        },
                        icon = { NavigationIcon(false, navigationItem, arrowAnimationState) },
                        label = { NavigationLabel(navigationItem) },
                        alwaysShowLabel = true,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                SwissTransferFab(
                    onClick = { NewTransferActivity.start(context, MatomoCategory.ImportFileFromSidebar) },
                )
            }

            VerticalDivider()
        }
    }
}

@Composable
private fun AppNavigationDrawer(
    navigationItems: List<NavigationItem>,
    currentDestination: MainNavigation,
    onClick: (MainNavigation) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    PermanentDrawerSheet(
        drawerContainerColor = SwissTransferTheme.colors.navigationItemBackground,
        windowInsets = DrawerDefaults.windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
    ) {
        BrandTopAppBar()
        Column(modifier = Modifier.padding(horizontal = Margin.Mini, vertical = Margin.Medium)) {
            navigationItems.forEachIndexed { index, navigationItem ->
                val arrowAnimationState = rememberArrowAnimationState()
                val selected = currentDestination::class == navigationItem.destination::class

                NavigationDrawerItem(
                    icon = { NavigationIcon(false, navigationItem, arrowAnimationState) },
                    label = { NavigationLabel(navigationItem) },
                    selected = selected,
                    onClick = {
                        if (!selected) scope.launch { arrowAnimationState.play() }
                        onClick(navigationItem.destination)
                    },
                )
                if (index != navigationItems.lastIndex) {
                    Spacer(modifier = Modifier.height(Margin.Micro))
                }
            }

            Spacer(modifier = Modifier.weight(1.0f))
            LargeButton(
                modifier = Modifier.fillMaxWidth(),
                title = stringResource(R.string.contentDescriptionCreateNewTransferButton),
                onClick = { NewTransferActivity.start(context, MatomoCategory.ImportFileFromSidebar) },
                imageVector = AppIcons.Add
            )
        }
    }
}

@Composable
private fun NavigationIcon(isNavigationBar: Boolean, navigationItem: NavigationItem, arrowAnimationState: ArrowAnimationState) {
    val contentDescription = if (isNavigationBar) null else navigationItem.label()
    navigationItem.icon(LocalUser.current, arrowAnimationState, contentDescription)
}

@Composable
private fun NavigationLabel(navigationItem: NavigationItem) {
    Text(text = navigationItem.label())
}
