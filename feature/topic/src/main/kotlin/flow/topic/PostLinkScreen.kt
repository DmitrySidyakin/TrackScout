package flow.topic

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import flow.designsystem.component.AppBar
import flow.designsystem.component.BackButton
import flow.designsystem.component.LazyList
import flow.designsystem.component.Scaffold
import flow.models.topic.PostLocation
import flow.ui.component.errorItem
import flow.ui.component.loadingItem
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/** Shown while the topic of a linked post is being found. */
@Composable
internal fun PostLinkScreen(
    viewModel: PostLinkViewModel,
    back: () -> Unit,
    openTopic: (PostLocation) -> Unit,
) {
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is PostLinkSideEffect.Back -> back()
            is PostLinkSideEffect.OpenTopic -> openTopic(sideEffect.location)
        }
    }
    val state by viewModel.collectAsState()
    Scaffold(
        topBar = { appBarState ->
            AppBar(
                navigationIcon = { BackButton { viewModel.perform(PostLinkAction.BackClick) } },
                appBarState = appBarState,
            )
        },
        content = { padding ->
            LazyList(modifier = Modifier.padding(padding)) {
                when (state) {
                    is PostLinkState.Loading -> loadingItem()
                    is PostLinkState.Error -> errorItem(
                        onRetryClick = { viewModel.perform(PostLinkAction.RetryClick) },
                    )
                }
            }
        },
    )
}
