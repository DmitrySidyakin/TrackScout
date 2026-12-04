package flow.search.result.section

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.domain.usecase.AddSectionUseCase
import flow.domain.usecase.GetForumUseCase
import flow.domain.usecase.GetSectionUseCase
import flow.domain.usecase.UpdateSectionUseCase
import flow.logger.api.LoggerFactory
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.QueryParts
import flow.models.search.isSameSearch
import flow.ui.component.QueryPartsEditorState
import flow.ui.component.sectionTitle
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

/**
 * Makes a new section, or with a [sectionId] changes an existing one: its
 * name, forum sections and query. What the form does not show, the sort,
 * period and author of a saved search, is kept as it was.
 */
@HiltViewModel(assistedFactory = SectionEditorViewModel.Factory::class)
internal class SectionEditorViewModel @AssistedInject constructor(
    @Assisted private val sectionId: Long?,
    private val addSectionUseCase: AddSectionUseCase,
    private val getSectionUseCase: GetSectionUseCase,
    private val getForumUseCase: GetForumUseCase,
    private val updateSectionUseCase: UpdateSectionUseCase,
    loggerFactory: LoggerFactory,
) : ViewModel(), ContainerHost<SectionEditorState, SectionEditorSideEffect> {
    private val logger = loggerFactory.get("SectionEditorViewModel")

    @AssistedFactory
    interface Factory {
        fun create(sectionId: Long?): SectionEditorViewModel
    }

    // What is typed lives in Compose state the fields write to directly, as in
    // the dialogs that share the editor; held here so it outlives a rotation.
    var title by mutableStateOf("")
    var editor by mutableStateOf(QueryPartsEditorState(QueryParts()))
        private set

    /** The section as it was opened, to tell whether leaving loses anything. */
    private var initialTitle = ""
    private var initialFilter = Filter()

    override val container: Container<SectionEditorState, SectionEditorSideEffect> = container(
        initialState = SectionEditorState(sectionId = sectionId, loading = sectionId != null),
        onCreate = {
            if (sectionId != null) load(sectionId)
            loadForumMap()
        },
    )

    // Without the map the chips just list every forum one by one.
    private fun loadForumMap() = intent {
        runSuspendCatching { getForumUseCase().children }
            .onSuccess { roots -> reduce { state.copy(forumMap = roots) } }
            .onFailure { logger.e(it) { "Forum map error" } }
    }

    private fun load(id: Long) = intent {
        val section = runSuspendCatching { getSectionUseCase(id) }.getOrNull()
        if (section == null) {
            logger.e { "Section $id not found" }
            postSideEffect(SectionEditorSideEffect.Back)
            return@intent
        }
        initialTitle = section.title
        initialFilter = section.filter
        title = section.title
        editor = QueryPartsEditorState(QueryParts.parse(section.filter.query))
        reduce { state.copy(loading = false, categories = section.filter.categories.orEmpty()) }
    }

    /** The search the form describes so far. */
    fun filter(categories: List<Category>): Filter = initialFilter.copy(
        query = editor.parts.toQuery(),
        categories = categories.takeIf(List<Category>::isNotEmpty),
    )

    fun perform(action: SectionEditorAction) {
        logger.d { "Perform $action" }
        when (action) {
            is SectionEditorAction.BackClick -> intent {
                if (isDirty(state)) {
                    reduce { state.copy(exitDialog = true) }
                } else {
                    postSideEffect(SectionEditorSideEffect.Back)
                }
            }
            is SectionEditorAction.ExitConfirm -> intent {
                reduce { state.copy(exitDialog = false) }
                postSideEffect(SectionEditorSideEffect.Back)
            }
            is SectionEditorAction.ExitDismiss -> intent { reduce { state.copy(exitDialog = false) } }
            is SectionEditorAction.ForumsClick -> intent { reduce { state.copy(forumPicker = true) } }
            is SectionEditorAction.ForumsDismiss -> intent { reduce { state.copy(forumPicker = false) } }
            is SectionEditorAction.ForumsPicked -> intent {
                reduce { state.copy(categories = action.categories, forumPicker = false) }
            }
            is SectionEditorAction.RemoveForums -> intent {
                reduce { state.copy(categories = state.categories.filterNot { it.id in action.ids }) }
            }
            is SectionEditorAction.SaveClick -> onSave()
            is SectionEditorAction.ShowResultsClick -> intent {
                if (state.canSearch(editor)) {
                    postSideEffect(SectionEditorSideEffect.OpenSearchResult(filter(state.categories)))
                }
            }
        }
    }

    /** Whether leaving would throw away something the user put in or changed. */
    fun isDirty(state: SectionEditorState): Boolean =
        !state.loading && (title != initialTitle || !filter(state.categories).isSameSearch(initialFilter))

    private fun onSave() = intent {
        reduce { state.copy(exitDialog = false) }
        if (!state.canSearch(editor)) return@intent
        val filter = filter(state.categories)
        val title = title.trim().ifBlank { filter.sectionTitle() }
        runSuspendCatching {
            if (sectionId != null) {
                updateSectionUseCase(sectionId, title, filter)
            } else {
                addSectionUseCase(title, filter)
            }
        }
            .onSuccess { postSideEffect(SectionEditorSideEffect.Back) }
            .onFailure { error ->
                logger.e(error) { "Save section error" }
                postSideEffect(SectionEditorSideEffect.ShowSaveError)
            }
    }
}

/**
 * A section needs something to narrow the tracker down: forum sections, words
 * or refinements. Without them it would list the whole tracker.
 */
internal fun SectionEditorState.canSearch(editor: QueryPartsEditorState): Boolean =
    !loading && editor.isValid && (categories.isNotEmpty() || editor.parts.toQuery() != null)
