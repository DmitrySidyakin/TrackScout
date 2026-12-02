package flow.navigation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import flow.designsystem.component.Scaffold
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import flow.navigation.LocalDeepLinks
import flow.navigation.Navigator
import flow.navigation.model.NavigationBarItem

@Composable
fun MobileNavigation(
    navigator: Navigator,
    navigationBarItems: List<NavigationBarItem>,
    entryProvider: (NavKey) -> NavEntry<NavKey>,
) {
    val state = navigator.state
    val entries = state.toEntries(entryProvider = entryProvider)

    CompositionLocalProvider(LocalTabNavigator provides navigator) {
        MobileNavigationScaffold(navigator, navigationBarItems, entries)
    }

    val deepLinks = LocalDeepLinks.current
    LaunchedEffect(deepLinks.initialDeepLink) {
        deepLinks.initialDeepLink?.let(navigator::deeplink)
    }
    LaunchedEffect(deepLinks.deepLink) {
        deepLinks.deepLink?.let(navigator::deeplink)
    }
}

@Composable
private fun MobileNavigationScaffold(
    navigator: Navigator,
    navigationBarItems: List<NavigationBarItem>,
    entries: List<NavEntry<NavKey>>,
) {
    val state = navigator.state
    val navDisplay = @Composable { modifier: Modifier ->
        NavDisplay(
            modifier = modifier,
            entries = entries,
            onBack = { navigator.popBackStack() },
            sceneStrategies = remember { listOf(DialogSceneStrategy()) },
            transitionSpec = forwardTransitionSpec(),
            popTransitionSpec = backTransitionSpec(),
            predictivePopTransitionSpec = predictiveBackTransitionSpec(),
        )
    }
    if (LocalPlatformType.current == PlatformType.TV) {
        // On TV the destinations live in a rail along the left edge: a remote
        // reaches them with one press left instead of a trip to the bottom.
        // The rail takes the focus once per launch, not each time it shows
        // again after a nested screen.
        var focusRail by rememberSaveable { mutableStateOf(true) }
        Scaffold(
            content = { padding ->
                Row(modifier = Modifier.padding(padding)) {
                    AnimatedVisibility(
                        visible = state.isAtTopLevelRoot,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally(),
                    ) {
                        SideNavigation(
                            items = navigationBarItems,
                            selected = state.topLevelRoute,
                            onClick = navigator::navigate,
                            focusSelected = focusRail,
                            onSelectedFocused = { focusRail = false },
                        )
                    }
                    // The rail pads itself for the system bars; the content has
                    // to keep clear of a bottom/end navigation bar some TV boxes show.
                    navDisplay(
                        Modifier
                            .weight(1f)
                            .windowInsetsPadding(
                                WindowInsets.navigationBars.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.End,
                                ),
                            ),
                    )
                }
            },
        )
        return
    }
    Scaffold(
        content = { padding -> navDisplay(Modifier.padding(padding)) },
        bottomBar = {
            AnimatedVisibility(
                visible = state.isAtTopLevelRoot,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                BottomNavigation(
                    items = navigationBarItems,
                    selected = state.topLevelRoute,
                    onClick = navigator::navigate,
                )
            }
        },
    )
}
