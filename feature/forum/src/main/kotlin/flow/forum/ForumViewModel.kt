package flow.forum

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.domain.usecase.GetForumUseCase
import flow.domain.usecase.SetForumOrderUseCase
import flow.logger.api.LoggerFactory
import flow.models.forum.ForumCategory
import kotlinx.coroutines.coroutineScope
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
internal class ForumViewModel @Inject constructor(
    private val getForumUseCase: GetForumUseCase,
    private val setForumOrderUseCase: SetForumOrderUseCase,
    loggerFactory: LoggerFactory,
) : ViewModel(), ContainerHost<ForumState, ForumSideEffect> {
    private val logger = loggerFactory.get("ForumViewModel")

    override val container: Container<ForumState, ForumSideEffect> = container(
        initialState = ForumState.Loading,
        onCreate = { loadForum() },
    )

    fun perform(action: ForumAction) {
        logger.d { "Perform $action" }
        when (action) {
            is ForumAction.CategoryClick -> onCategoryClick(action.category)
            is ForumAction.ExpandClick -> onExpandClick(action.expandable)
            is ForumAction.RetryClick -> loadForum()
            is ForumAction.DragStarted -> onDragStarted()
            is ForumAction.Move -> onMove(action.fromId, action.toId)
            is ForumAction.DragStopped -> onDragStopped()
        }
    }

    private fun loadForum() = intent {
        logger.d { "Launch load forum" }
        reduce { ForumState.Loading }
        runSuspendCatching { coroutineScope { getForumUseCase() } }
            .onSuccess { forum ->
                logger.d { "Forum loaded" }
                reduce { ForumState.Loaded(forum.children.map(::Expandable)) }
            }
            .onFailure { error ->
                logger.e(error) { "Forum load error" }
                reduce { ForumState.Error(error) }
            }
    }

    // Collapsed, the list holds only root categories, so a drag moves among them alone.
    private fun onDragStarted() = intent {
        reduce { state.updateLoaded { forum -> forum.map { it.copy(expanded = false) } } }
    }

    private fun onMove(fromId: String, toId: String) = intent {
        reduce {
            state.updateLoaded { forum ->
                val from = forum.indexOfFirst { it.item.id == fromId }
                val to = forum.indexOfFirst { it.item.id == toId }
                if (from < 0 || to < 0) {
                    forum
                } else {
                    forum.toMutableList().apply { add(to, removeAt(from)) }
                }
            }
        }
    }

    private fun onDragStopped() = intent {
        val forum = (state as? ForumState.Loaded)?.forum ?: return@intent
        logger.d { "Save forum order" }
        runSuspendCatching { setForumOrderUseCase(forum.map { it.item.id }) }
            .onFailure { error -> logger.e(error) { "Save forum order error" } }
    }

    private fun ForumState.updateLoaded(
        update: (List<Expandable<ForumCategory>>) -> List<Expandable<ForumCategory>>,
    ): ForumState = when (this) {
        is ForumState.Loaded -> copy(forum = update(forum))
        else -> this
    }

    private fun onCategoryClick(category: ForumCategory) = intent {
        postSideEffect(ForumSideEffect.OpenCategory(category.id))
    }

    private fun onExpandClick(value: Expandable<ForumCategory>) = intent {
        reduce {
            when (val state = state) {
                is ForumState.Error -> state
                is ForumState.Loaded -> state.copy(
                    forum = state.forum.map { expandable ->
                        if (expandable.item == value.item) {
                            expandable.copy(expanded = !expandable.expanded)
                        } else {
                            expandable.copy(expanded = false)
                        }
                    },
                )

                is ForumState.Loading -> state
            }
        }
    }
}
