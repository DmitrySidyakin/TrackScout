package flow.search.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import flow.common.runSuspendCatching
import flow.domain.model.PagingAction
import flow.domain.model.append
import flow.domain.model.retry
import flow.domain.usecase.AddSearchHistoryUseCase
import flow.domain.usecase.AddSectionUseCase
import flow.domain.usecase.EnrichFilterUseCase
import flow.domain.usecase.ObserveSearchPagingDataUseCase
import flow.domain.usecase.ObserveSectionsUseCase
import flow.domain.usecase.ToggleFavoriteUseCase
import flow.domain.usecase.UpdateSectionUseCase
import flow.logger.api.LoggerFactory
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.Order
import flow.models.search.Period
import flow.models.search.QueryParts
import flow.models.search.Sort
import flow.models.topic.Author
import flow.models.topic.Topic
import flow.models.topic.TopicModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

@HiltViewModel(assistedFactory = SearchResultViewModel.Factory::class)
internal class SearchResultViewModel @AssistedInject constructor(
    @Assisted initialFilter: Filter,
    @Assisted sectionId: Long?,
    loggerFactory: LoggerFactory,
    private val observeSearchPagingDataUseCase: ObserveSearchPagingDataUseCase,
    private val addSearchHistoryUseCase: AddSearchHistoryUseCase,
    private val enrichFilterUseCase: EnrichFilterUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val addSectionUseCase: AddSectionUseCase,
    private val updateSectionUseCase: UpdateSectionUseCase,
    private val observeSectionsUseCase: ObserveSectionsUseCase,
) : ViewModel(), ContainerHost<SearchPageState, SearchResultSideEffect> {
    private val logger = loggerFactory.get("SearchResultViewModel")
    private val mutableFilter = MutableStateFlow(initialFilter)
    private val pagingActions = MutableSharedFlow<PagingAction>()

    @AssistedFactory
    interface Factory {
        fun create(filter: Filter, sectionId: Long?): SearchResultViewModel
    }

    override val container: Container<SearchPageState, SearchResultSideEffect> = container(
        initialState = SearchPageState(filter = mutableFilter.value, openedSectionId = sectionId),
        onCreate = {
            val enriched = enrichFilterUseCase(state.filter)
            mutableFilter.emit(enriched)
            addSearchHistoryUseCase(enriched)
            // Not on subscription: the loaded pages and the scroll position should survive
            // opening a topic and coming back.
            observeSearchResults()
            repeatOnSubscription {
                launch {
                    mutableFilter.collectLatest { filter ->
                        reduce { state.copy(filter = filter) }
                    }
                }
                // To tell whether this search is saved already, or differs from the section it came from.
                launch {
                    observeSectionsUseCase().collectLatest { sections ->
                        reduce { state.copy(sections = sections) }
                    }
                }
            }
        },
    )

    private fun observeSearchResults() = intent {
        logger.d { "Start observing paging data" }
        observeSearchPagingDataUseCase(
            filterFlow = mutableFilter,
            actionsFlow = pagingActions,
            scope = viewModelScope,
        ).collectLatest { (data, loadingState) ->
            reduce {
                state.copy(
                    searchContent = when {
                        data == null -> SearchResultContent.Initial
                        data.isEmpty() -> SearchResultContent.Empty
                        else -> SearchResultContent.Content(
                            torrents = data,
                            categories = data.mapNotNull { it.topic.category }.distinct(),
                        )
                    },
                    loadStates = loadingState,
                )
            }
        }
    }

    fun perform(action: SearchResultAction) {
        logger.d { "Perform $action" }
        when (action) {
            is SearchResultAction.BackClick -> onBackClick()
            is SearchResultAction.ExpandAppBarClick -> onExpandAppBarClick()
            is SearchResultAction.FavoriteClick -> onFavoriteClick(action.topicModel)
            is SearchResultAction.ListBottomReached -> onListBottomReached()
            is SearchResultAction.RetryClick -> onRetryClick()
            is SearchResultAction.SearchClick -> onSearchClick()
            is SearchResultAction.SaveSectionClick -> onSaveSectionClick()
            is SearchResultAction.UpdateSectionConfirm -> onUpdateSection()
            is SearchResultAction.SaveAsNewSectionClick -> intent {
                reduce { state.copy(updateSectionDialog = false, saveSectionDialog = true) }
            }
            is SearchResultAction.UpdateSectionDismiss -> intent { reduce { state.copy(updateSectionDialog = false) } }
            is SearchResultAction.SaveSectionDismiss -> intent { reduce { state.copy(saveSectionDialog = false) } }
            is SearchResultAction.SaveSection -> onSaveSection(action.title)
            is SearchResultAction.RefineClick -> intent { reduce { state.copy(refineDialog = true) } }
            is SearchResultAction.RefineDismiss -> intent { reduce { state.copy(refineDialog = false) } }
            is SearchResultAction.SetQueryParts -> onSetQueryParts(action.parts)
            is SearchResultAction.SetAuthor -> onSetAuthor(action.author)
            is SearchResultAction.SetCategories -> onSetCategories(action.categories)
            is SearchResultAction.SetOrder -> onSetOrder(action.order)
            is SearchResultAction.SetPeriod -> onSetPeriod(action.period)
            is SearchResultAction.SetSort -> onSetSort(action.sort)
            is SearchResultAction.TopicClick -> onTopicClick(action.topicModel)
        }
    }

    private fun onBackClick() = intent {
        postSideEffect(SearchResultSideEffect.Back)
    }

    private fun onExpandAppBarClick() = intent {
        reduce { state.copy(appBarExpanded = !state.appBarExpanded) }
    }

    private fun onFavoriteClick(topicModel: TopicModel<out Topic>) = intent {
        runSuspendCatching { toggleFavoriteUseCase(topicModel.topic.id) }
            .onFailure { postSideEffect(SearchResultSideEffect.ShowFavoriteToggleError) }
    }

    private fun onListBottomReached() = intent {
        pagingActions.append()
    }

    private fun onRetryClick() = intent {
        pagingActions.retry()
    }

    private fun onSearchClick() = intent {
        val filter = state.filter.copy(period = Period.ALL_TIME)
        postSideEffect(SearchResultSideEffect.OpenSearchInput(filter))
    }

    /**
     * Saving a search that is saved already only says where it is; a changed
     * search from a section offers to update it rather than make a copy.
     */
    private fun onSaveSectionClick() = intent {
        val saved = state.savedSection
        when {
            saved != null -> postSideEffect(SearchResultSideEffect.ShowAlreadySaved(saved.title))
            state.openedSection != null -> reduce { state.copy(updateSectionDialog = true) }
            else -> reduce { state.copy(saveSectionDialog = true) }
        }
    }

    private fun onUpdateSection() = intent {
        reduce { state.copy(updateSectionDialog = false) }
        val section = state.openedSection ?: return@intent
        runSuspendCatching { updateSectionUseCase(section.id, section.title, state.filter) }
            .onSuccess { postSideEffect(SearchResultSideEffect.ShowSectionUpdated(section.title)) }
            .onFailure { postSideEffect(SearchResultSideEffect.ShowFavoriteToggleError) }
    }

    private fun onSaveSection(title: String) = intent {
        reduce { state.copy(saveSectionDialog = false) }
        runSuspendCatching { addSectionUseCase(title, state.filter) }
            .onSuccess { postSideEffect(SearchResultSideEffect.ShowSectionSaved) }
            .onFailure { postSideEffect(SearchResultSideEffect.ShowFavoriteToggleError) }
    }

    private fun onSetQueryParts(parts: QueryParts) = intent {
        reduce { state.copy(refineDialog = false) }
        updateFilter { copy(query = parts.toQuery()) }
    }

    private fun onSetAuthor(author: Author?) = intent {
        updateFilter { copy(author = author) }
        reduce { state.copy(appBarExpanded = false) }
    }

    private fun onSetCategories(categories: List<Category>?) = intent {
        updateFilter { copy(categories = categories) }
        reduce { state.copy(appBarExpanded = false) }
    }

    private fun onSetSort(sort: Sort) = intent {
        updateFilter { copy(sort = sort) }
    }

    private fun onSetOrder(order: Order) = intent {
        updateFilter { copy(order = order) }
    }

    private suspend fun updateFilter(transform: Filter.() -> Filter) {
        val updated = mutableFilter.value.transform()
        mutableFilter.emit(updated)
        addSearchHistoryUseCase(updated)
    }

    private fun onSetPeriod(period: Period) = intent {
        val filter = state.filter.copy(query = null, period = period)
        postSideEffect(SearchResultSideEffect.OpenSearchResult(filter))
    }

    private fun onTopicClick(topicModel: TopicModel<out Topic>) = intent {
        postSideEffect(SearchResultSideEffect.OpenTopic(topicModel.topic.id))
    }
}
