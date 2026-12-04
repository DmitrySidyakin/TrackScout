package flow.search.result.categories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.logger.api.LoggerFactory
import flow.models.forum.Category
import flow.models.forum.ForumCategory
import flow.search.result.categories.CategorySelectionAction.ExpandClick
import flow.search.result.categories.CategorySelectionAction.QueryChange
import flow.search.result.categories.CategorySelectionAction.RetryClick
import flow.search.result.categories.CategorySelectionAction.SelectClick
import flow.search.result.domain.GetFlattenForumTreeUseCase
import flow.search.result.domain.expandedForPicks
import flow.search.result.domain.toggleForum
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.Syntax
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
internal class CategorySelectionViewModel @Inject constructor(
    private val getFlattenForumTreeUseCase: GetFlattenForumTreeUseCase,
    loggerFactory: LoggerFactory,
) : ViewModel(), ContainerHost<CategorySelectionState, CategorySelectionSideEffect> {
    private val logger = loggerFactory.get("CategorySelectionViewModel")

    // Intents run side by side, so quick presses of a remote could each read the
    // picks before the other wrote them; changes to the tree go one at a time.
    private val mutex = Mutex()
    private var selectedIds = linkedSetOf<String>()
    private var expandedIds = setOf<String>()

    /** What was open before a search over the names, to go back to when it is cleared. */
    private var expandedBeforeQuery: Set<String>? = null

    /** The search over the forum names, written by the field directly. */
    var query by mutableStateOf("")
        private set

    override val container: Container<CategorySelectionState, CategorySelectionSideEffect> =
        container(CategorySelectionState.Loading)

    /** Starts the picker over: these picks, opened where they are, no search. */
    fun setSelectedCategories(categories: Collection<Category>) {
        query = ""
        intent {
            mutex.withLock {
                selectedIds = categories.mapTo(linkedSetOf(), Category::id)
                expandedBeforeQuery = null
                expandedIds = runSuspendCatching {
                    expandedForPicks(getFlattenForumTreeUseCase.roots(), selectedIds)
                }.getOrDefault(emptySet())
                loadForumTree()
            }
        }
    }

    fun perform(action: CategorySelectionAction) {
        when (action) {
            is ExpandClick -> onExpandClick(action.item.id)
            is RetryClick -> onRetry()
            is SelectClick -> onSelectClick(action.item.id)
            is QueryChange -> onQueryChange(action.query)
        }
    }

    private fun onRetry() = intent {
        reduce { CategorySelectionState.Loading }
        mutex.withLock { loadForumTree() }
    }

    private fun onQueryChange(value: String) {
        query = value
        intent {
            mutex.withLock {
                val current = query
                if (current.isBlank()) {
                    expandedBeforeQuery?.let { expandedIds = it }
                    expandedBeforeQuery = null
                } else {
                    val before = expandedBeforeQuery ?: expandedIds.also { expandedBeforeQuery = it }
                    expandedIds = before + runSuspendCatching {
                        getFlattenForumTreeUseCase.expandedForQuery(current)
                    }.getOrDefault(emptySet())
                }
                loadForumTree()
            }
        }
    }

    private fun onExpandClick(id: String) = intent {
        mutex.withLock {
            expandedIds = if (id in expandedIds) expandedIds - id else expandedIds + id
            loadForumTree()
        }
    }

    private fun onSelectClick(id: String) = intent {
        mutex.withLock {
            runSuspendCatching {
                val roots = getFlattenForumTreeUseCase.roots()
                val old = selectedIds
                val new = toggleForum(roots, old, id)
                selectedIds = LinkedHashSet(new)
                val names = buildMap { roots.forEach { it.collectNames(this) } }
                fun categories(ids: Collection<String>) = ids.map { Category(it, names[it].orEmpty()) }
                val added = new.filterNot(old::contains)
                val removed = old.filterNot(new::contains)
                if (added.isNotEmpty()) postSideEffect(CategorySelectionSideEffect.OnSelect(categories(added)))
                if (removed.isNotEmpty()) postSideEffect(CategorySelectionSideEffect.OnRemove(categories(removed)))
            }.onFailure { logger.e(it) { "onSelectClick" } }
            loadForumTree()
        }
    }

    private suspend fun Syntax<CategorySelectionState, CategorySelectionSideEffect>.loadForumTree() {
        runSuspendCatching { getFlattenForumTreeUseCase(expandedIds, selectedIds, query) }
            .onSuccess { reduce { CategorySelectionState.Success(it) } }
            .onFailure { error ->
                logger.e(error) { "loadForumTree" }
                reduce { CategorySelectionState.Error(error) }
            }
    }
}

private fun ForumCategory.collectNames(names: MutableMap<String, String>) {
    names[id] = name
    children.forEach { it.collectNames(names) }
}
