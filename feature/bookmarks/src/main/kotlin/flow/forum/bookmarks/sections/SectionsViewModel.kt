package flow.forum.bookmarks.sections

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.domain.usecase.AddSectionUseCase
import flow.domain.usecase.ObserveSectionsUseCase
import flow.domain.usecase.ParseSearchLinkUseCase
import flow.domain.usecase.RemoveSectionUseCase
import flow.domain.usecase.SetSectionsOrderUseCase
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
    private val setSectionsOrderUseCase: SetSectionsOrderUseCase,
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
                postSideEffect(SectionsSideEffect.OpenSearch(action.section.filter, action.section.id))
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
            is SectionsAction.Move -> intent {
                val sections = state.sections ?: return@intent
                val from = sections.indexOfFirst { it.id == action.fromId }
                val to = sections.indexOfFirst { it.id == action.toId }
                if (from < 0 || to < 0) return@intent
                reduce { state.copy(sections = sections.toMutableList().apply { add(to, removeAt(from)) }) }
            }
            is SectionsAction.MoveFinished -> intent {
                val ids = state.sections?.map { it.id } ?: return@intent
                runSuspendCatching { setSectionsOrderUseCase(ids) }
                    .onFailure { error -> logger.e(error) { "Save sections order error" } }
            }
            is SectionsAction.EditClick -> intent { postSideEffect(SectionsSideEffect.OpenEditor(action.section.id)) }
            is SectionsAction.DismissDialog -> intent {
                reduce { state.copy(addDialog = false, removeConfirmation = null) }
            }
        }
    }
}
