package flow.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import flow.designsystem.R
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.drawables.Icon
import flow.designsystem.theme.AppTheme

/**
 * Scrolls the screen's list to its top or to its end. Hidden until the list is scrolled, so
 * it doesn't cover the first items; the button down is hidden at the end of the list.
 */
@Composable
fun ScrollBackFloatingActionButton(modifier: Modifier = Modifier) {
    val scrollState = LocalScrollState.current
    AnimatedVisibility(
        modifier = modifier,
        visible = scrollState.canScrollUp,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium)) {
            ScrollButton(
                icon = FlowIcons.ScrollToTop,
                contentDescription = stringResource(R.string.designsystem_action_scroll_to_top),
                onClick = scrollState::scrollUp,
            )
            AnimatedVisibility(
                visible = scrollState.canScrollDown,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                ScrollButton(
                    icon = FlowIcons.ScrollToBottom,
                    contentDescription = stringResource(R.string.designsystem_action_scroll_to_bottom),
                    onClick = scrollState::scrollDown,
                )
            }
        }
    }
}

@Composable
private fun ScrollButton(
    icon: Icon,
    contentDescription: String,
    onClick: () -> Unit,
) = Surface(
    modifier = Modifier.size(AppTheme.sizes.default),
    onClick = onClick,
    color = AppTheme.colors.primaryContainer,
    shape = AppTheme.shapes.large,
    shadowElevation = AppTheme.elevations.medium,
    content = {
        Icon(
            modifier = Modifier.padding(AppTheme.spaces.medium),
            icon = icon,
            contentDescription = contentDescription,
        )
    },
)

@Composable
@NonRestartableComposable
fun AddCommentFloatingActionButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = Surface(
    modifier = modifier.size(AppTheme.sizes.default),
    onClick = onClick,
    color = AppTheme.colors.primaryContainer,
    shape = AppTheme.shapes.large,
    shadowElevation = AppTheme.elevations.medium,
    content = {
        Icon(
            modifier = Modifier.padding(AppTheme.spaces.medium),
            icon = FlowIcons.Comment,
            contentDescription = null, // TODO: add contentDescription
        )
    },
)

@ThemePreviews
@Composable
private fun ScrollBackFloatingActionButtonPreview() {
    AddCommentFloatingActionButton {}
}
