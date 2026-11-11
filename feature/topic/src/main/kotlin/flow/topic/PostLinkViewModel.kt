package flow.topic

import androidx.lifecycle.ViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.domain.usecase.FindPostUseCase
import flow.logger.api.LoggerFactory
import flow.models.topic.PostLocation
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

/** Finds the topic of the post [postId] to open it in place of the post link. */
@HiltViewModel(assistedFactory = PostLinkViewModel.Factory::class)
internal class PostLinkViewModel @AssistedInject constructor(
    @Assisted private val postId: String,
    private val findPostUseCase: FindPostUseCase,
    loggerFactory: LoggerFactory,
) : ViewModel(), ContainerHost<PostLinkState, PostLinkSideEffect> {
    private val logger = loggerFactory.get("PostLinkViewModel")

    @AssistedFactory
    interface Factory {
        fun create(postId: String): PostLinkViewModel
    }

    override val container: Container<PostLinkState, PostLinkSideEffect> = container(
        initialState = PostLinkState.Loading,
        onCreate = { findPost() },
    )

    fun perform(action: PostLinkAction) = when (action) {
        is PostLinkAction.BackClick -> intent { postSideEffect(PostLinkSideEffect.Back) }
        is PostLinkAction.RetryClick -> findPost()
    }

    private fun findPost() = intent {
        reduce { PostLinkState.Loading }
        runSuspendCatching { findPostUseCase(postId) }
            .onSuccess { location -> postSideEffect(PostLinkSideEffect.OpenTopic(location)) }
            .onFailure { error ->
                logger.e(error) { "Find post error" }
                reduce { PostLinkState.Error }
            }
    }
}

internal sealed interface PostLinkState {
    data object Loading : PostLinkState
    data object Error : PostLinkState
}

internal sealed interface PostLinkAction {
    data object BackClick : PostLinkAction
    data object RetryClick : PostLinkAction
}

internal sealed interface PostLinkSideEffect {
    data object Back : PostLinkSideEffect
    data class OpenTopic(val location: PostLocation) : PostLinkSideEffect
}
