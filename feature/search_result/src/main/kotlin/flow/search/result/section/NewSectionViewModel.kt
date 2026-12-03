package flow.search.result.section

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.domain.usecase.AddSectionUseCase
import flow.logger.api.LoggerFactory
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.QueryParts
import flow.ui.component.QueryPartsEditorState
import flow.ui.component.sectionTitle
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
internal class NewSectionViewModel @Inject constructor(
    private val addSectionUseCase: AddSectionUseCase,
    loggerFactory: LoggerFactory,
) : ViewModel(), ContainerHost<NewSectionState, NewSectionSideEffect> {
    private val logger = loggerFactory.get("NewSectionViewModel")

    // What is typed lives in Compose state the fields write to directly, as in
    // the dialogs that share the editor; held here so it outlives a rotation.
    var title by mutableStateOf("")
    val editor = QueryPartsEditorState(QueryParts())

    override val container: Container<NewSectionState, NewSectionSideEffect> = container(NewSectionState())

    /** The search the form describes so far. */
    fun filter(categories: List<Category>): Filter = Filter(
        query = editor.parts.toQuery(),
        categories = categories.takeIf(List<Category>::isNotEmpty),
    )

    fun perform(action: NewSectionAction) {
        logger.d { "Perform $action" }
        when (action) {
            is NewSectionAction.BackClick -> intent {
                if (isDirty(state)) {
                    reduce { state.copy(exitDialog = true) }
                } else {
                    postSideEffect(NewSectionSideEffect.Back)
                }
            }
            is NewSectionAction.ExitConfirm -> intent {
                reduce { state.copy(exitDialog = false) }
                postSideEffect(NewSectionSideEffect.Back)
            }
            is NewSectionAction.ExitDismiss -> intent { reduce { state.copy(exitDialog = false) } }
            is NewSectionAction.ForumsClick -> intent { reduce { state.copy(forumPicker = true) } }
            is NewSectionAction.ForumsDismiss -> intent { reduce { state.copy(forumPicker = false) } }
            is NewSectionAction.ForumsPicked -> intent {
                reduce { state.copy(categories = action.categories, forumPicker = false) }
            }
            is NewSectionAction.RemoveForum -> intent {
                reduce { state.copy(categories = state.categories.filter { it.id != action.category.id }) }
            }
            is NewSectionAction.SaveClick -> onSave()
            is NewSectionAction.ShowResultsClick -> intent {
                if (state.canSearch(editor)) {
                    postSideEffect(NewSectionSideEffect.OpenSearchResult(filter(state.categories)))
                }
            }
        }
    }

    /** Whether leaving would throw away something the user put in. */
    fun isDirty(state: NewSectionState): Boolean =
        title.isNotBlank() || state.categories.isNotEmpty() || editor.parts != QueryParts()

    private fun onSave() = intent {
        reduce { state.copy(exitDialog = false) }
        if (!state.canSearch(editor)) return@intent
        val filter = filter(state.categories)
        val title = title.trim().ifBlank { filter.sectionTitle() }
        runSuspendCatching { addSectionUseCase(title, filter) }
            .onSuccess { postSideEffect(NewSectionSideEffect.Back) }
            .onFailure { error ->
                logger.e(error) { "Save section error" }
                postSideEffect(NewSectionSideEffect.ShowSaveError)
            }
    }
}

/**
 * A section needs something to narrow the tracker down: forum sections, words
 * or refinements. Without them it would list the whole tracker.
 */
internal fun NewSectionState.canSearch(editor: QueryPartsEditorState): Boolean =
    editor.isValid && (categories.isNotEmpty() || editor.parts.toQuery() != null)
