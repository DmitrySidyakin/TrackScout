package flow.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import flow.designsystem.R
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.drawables.Icon
import flow.designsystem.theme.AppTheme
import kotlinx.coroutines.delay

/**
 * Scrolls the screen's list to its top or to its end. Shown while the list is being scrolled
 * and for [HideDelayMillis] after, so it doesn't cover the content the rest of the time; never
 * at the top of the list, and the button down not at its end.
 */
@Composable
fun ScrollBackFloatingActionButton(modifier: Modifier = Modifier) {
    val scrollState = LocalScrollState.current
    var recentlyScrolled by remember { mutableStateOf(false) }
    LaunchedEffect(scrollState.isScrolling) {
        if (scrollState.isScrolling) {
            recentlyScrolled = true
        } else {
            delay(HideDelayMillis)
            recentlyScrolled = false
        }
    }
    AnimatedVisibility(
        modifier = modifier,
        visible = scrollState.canScrollUp && recentlyScrolled,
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

private const val HideDelayMillis = 2_500L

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
