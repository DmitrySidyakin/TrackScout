package flow.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import flow.designsystem.drawables.Icon
import flow.designsystem.theme.AppTheme
import flow.designsystem.theme.contentColorFor

/**
 * Side navigation for TV: the same destinations as [NavigationBar], laid out
 * in a column along the left edge so they are one D-pad press away.
 */
@Composable
fun NavigationRail(
    modifier: Modifier = Modifier,
    containerColor: Color = AppTheme.colors.surface,
    contentColor: Color = AppTheme.colors.contentColorFor(containerColor),
    tonalElevation: Dp = AppTheme.elevations.large,
    content: @Composable ColumnScope.() -> Unit,
) = Surface(
    modifier = modifier.fillMaxHeight(),
    color = containerColor,
    tonalElevation = tonalElevation,
    shadowElevation = tonalElevation,
) {
    androidx.compose.material3.NavigationRail(
        modifier = Modifier.selectableGroup(),
        containerColor = Color.Transparent,
        contentColor = contentColor,
        windowInsets = WindowInsets.systemBars,
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(
                space = AppTheme.spaces.medium,
                alignment = Alignment.CenterVertically,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
fun ColumnScope.NavigationRailItem(
    modifier: Modifier = Modifier,
    icon: Icon,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    // On a TV the remote focus is the only cursor, so a focused item must
    // stand out as clearly as a selected one does.
    val highlighted = selected || focused
    NavigationRailItem(
        selected = highlighted,
        onClick = onClick,
        icon = { Icon(icon = icon, contentDescription = label) },
        modifier = modifier,
        enabled = true,
        label = { Text(label) },
        alwaysShowLabel = true,
        interactionSource = interactionSource,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = if (focused) AppTheme.colors.onPrimary else AppTheme.colors.onPrimaryContainer,
            selectedTextColor = if (focused) AppTheme.colors.primary else AppTheme.colors.onPrimaryContainer,
            indicatorColor = if (focused) AppTheme.colors.primary else AppTheme.colors.primaryContainer,
            unselectedIconColor = AppTheme.colors.onSurface,
            unselectedTextColor = AppTheme.colors.onSurface,
        ),
    )
}
