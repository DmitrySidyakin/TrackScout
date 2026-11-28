package flow.navigation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import flow.designsystem.component.Scaffold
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
    Scaffold(
        content = { padding ->
            NavDisplay(
                modifier = Modifier.padding(padding),
                entries = entries,
                onBack = { navigator.popBackStack() },
                sceneStrategies = remember { listOf(DialogSceneStrategy()) },
                transitionSpec = forwardTransitionSpec(),
                popTransitionSpec = backTransitionSpec(),
                predictivePopTransitionSpec = predictiveBackTransitionSpec(),
            )
        },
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
