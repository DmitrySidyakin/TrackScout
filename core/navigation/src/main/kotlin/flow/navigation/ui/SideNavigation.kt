package flow.navigation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey
import flow.designsystem.component.NavigationRail
import flow.designsystem.component.NavigationRailItem
import flow.navigation.model.NavigationBarItem

/**
 * @param focusSelected when true the selected item takes the remote focus, so
 * the first D-pad press after launch moves through the menu instead of only
 * waking focus up somewhere on the screen.
 */
@Composable
internal fun SideNavigation(
    items: List<NavigationBarItem>,
    selected: NavKey?,
    onClick: (NavKey) -> Unit,
    focusSelected: Boolean = false,
    onSelectedFocused: () -> Unit = {},
) = NavigationRail {
    val selectedFocus = remember { FocusRequester() }
    items.forEach { tab ->
        val isSelected = tab.route == selected
        NavigationRailItem(
            modifier = if (isSelected) Modifier.focusRequester(selectedFocus) else Modifier,
            icon = tab.icon,
            label = stringResource(tab.labelResId),
            selected = isSelected,
            onClick = { onClick(tab.route) },
        )
    }
    LaunchedEffect(focusSelected) {
        if (focusSelected && selectedFocus.requestFocus()) {
            onSelectedFocused()
        }
    }
}
