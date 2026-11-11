package flow.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import flow.designsystem.component.IconButton
import flow.designsystem.component.Text
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.theme.AppTheme
import flow.navigation.viewModel
import flow.ui.component.ZoomableRemoteImage
import org.orbitmvi.orbit.compose.collectAsState

/** Shows the [images] of a post full-screen, starting at [initialIndex]; swipe to switch. */
@Composable
internal fun ImageViewer(
    images: List<PostImage>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) = Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    ),
) {
    val viewModel: ImageViewerViewModel = viewModel()
    val state by viewModel.collectAsState()
    val pagerState = rememberPagerState(initialPage = initialIndex) { images.size }
    val openLink = rememberLinkHandler()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            modifier = Modifier.fillMaxSize(),
            state = pagerState,
        ) { page ->
            val image = images[page]
            LaunchedEffect(image) { viewModel.perform(ImageViewerAction.ImageShown(image)) }
            ZoomableRemoteImage(
                modifier = Modifier.fillMaxSize(),
                src = state.fullImages[image],
                placeholderSrc = image.src,
                contentDescription = null,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.5f))
                .safeDrawingPadding()
                .padding(horizontal = AppTheme.spaces.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                icon = FlowIcons.Clear,
                contentDescription = null,
                tint = Color.White,
                onClick = onDismiss,
            )
            Text(
                modifier = Modifier.weight(1f),
                text = "${pagerState.currentPage + 1} / ${images.size}",
                color = Color.White,
            )
            val link = images[pagerState.currentPage].link
            if (link != null) {
                IconButton(
                    icon = FlowIcons.OpenInBrowser,
                    contentDescription = null,
                    tint = Color.White,
                    onClick = { openLink(link) },
                )
            }
        }
    }
}
