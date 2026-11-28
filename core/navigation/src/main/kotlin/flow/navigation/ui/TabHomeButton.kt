package flow.navigation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import flow.designsystem.component.HomeButton
import flow.navigation.Navigator

internal val LocalTabNavigator = staticCompositionLocalOf<Navigator?> { null }

/**
 * Returns to the first screen of the current tab, e.g. from a topic opened after several searches.
 * Shown only when it saves more than one Back.
 */
@Composable
fun TabHomeButton() {
    val navigator = LocalTabNavigator.current ?: return
    if (navigator.state.currentBackStack.size > 2) {
        HomeButton(onClick = navigator::popToRoot)
    }
}
