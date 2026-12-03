package flow.forum.bookmarks.sections

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.domain.usecase.AddSectionUseCase
import flow.domain.usecase.ObserveSectionsUseCase
import flow.domain.usecase.ParseSearchLinkUseCase
import flow.domain.usecase.RemoveSectionUseCase
import flow.domain.usecase.UpdateSectionUseCase
import flow.logger.api.LoggerFactory
import kotlinx.coroutines.flow.collectLatest
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
internal class SectionsViewModel @Inject constructor(
    private val observeSectionsUseCase: ObserveSectionsUseCase,
    private val addSectionUseCase: AddSectionUseCase,
    private val removeSectionUseCase: RemoveSectionUseCase,
    private val parseSearchLinkUseCase: ParseSearchLinkUseCase,
    private val updateSectionUseCase: UpdateSectionUseCase,
    loggerFactory: LoggerFactory,
) : ViewModel(), ContainerHost<SectionsState, SectionsSideEffect> {
    private val logger = loggerFactory.get("SectionsViewModel")

    override val container: Container<SectionsState, SectionsSideEffect> = container(
        initialState = SectionsState(),
        onCreate = {
            repeatOnSubscription {
                observeSectionsUseCase().collectLatest { sections ->
                    reduce { state.copy(sections = sections) }
                }
            }
        },
    )

    fun isLinkValid(link: String): Boolean = parseSearchLinkUseCase(link) != null

    fun perform(action: SectionsAction) {
        logger.d { "Perform $action" }
        when (action) {
            is SectionsAction.SectionClick -> intent {
                postSideEffect(SectionsSideEffect.OpenSearch(action.section.filter))
            }
            is SectionsAction.NewClick -> intent { postSideEffect(SectionsSideEffect.OpenNewSection) }
            is SectionsAction.AddClick -> intent { reduce { state.copy(addDialog = true) } }
            is SectionsAction.AddByLink -> intent {
                val filter = parseSearchLinkUseCase(action.link) ?: return@intent
                reduce { state.copy(addDialog = false) }
                addSectionUseCase(action.title, filter)
            }
            is SectionsAction.RemoveClick -> intent {
                reduce { state.copy(removeConfirmation = action.section) }
            }
            is SectionsAction.ConfirmRemove -> intent {
                val section = state.removeConfirmation ?: return@intent
                reduce { state.copy(removeConfirmation = null) }
                removeSectionUseCase(section.id)
            }
            is SectionsAction.EditClick -> intent { reduce { state.copy(editing = action.section) } }
            is SectionsAction.SaveEdit -> intent {
                val section = state.editing ?: return@intent
                reduce { state.copy(editing = null) }
                updateSectionUseCase(section.id, action.title, action.parts.toQuery())
            }
            is SectionsAction.DismissDialog -> intent {
                reduce { state.copy(addDialog = false, removeConfirmation = null, editing = null) }
            }
        }
    }
}
