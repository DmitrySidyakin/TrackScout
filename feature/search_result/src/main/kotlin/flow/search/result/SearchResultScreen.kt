package flow.search.result

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import flow.designsystem.component.AppBarState
import flow.designsystem.component.BackButton
import flow.designsystem.component.BodyLarge
import flow.designsystem.component.Dialog
import flow.designsystem.component.ExpandableAppBar
import flow.designsystem.component.Icon
import flow.designsystem.component.IconButton
import flow.designsystem.component.InvertedSurface
import flow.designsystem.component.LazyList
import flow.designsystem.component.LocalSnackbarHostState
import flow.designsystem.component.Scaffold
import flow.designsystem.component.ScrollBackFloatingActionButton
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.drawables.Icon
import flow.designsystem.theme.AppTheme
import flow.models.LoadState
import flow.models.search.SearchRefusedException
import flow.models.search.Filter
import flow.models.search.Period
import flow.models.search.QueryParts
import flow.navigation.ui.TabHomeButton
import flow.search.result.filter.FilterBar
import flow.search.result.filter.FilterChips
import flow.search.result.filter.RefineDialog
import flow.ui.component.SectionDialog
import flow.ui.component.TopicListItem
import flow.ui.component.appendItems
import flow.ui.component.emptyItem
import flow.ui.component.errorItem
import flow.ui.component.loadingItem
import flow.ui.component.readableQuery
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import flow.designsystem.R as DsR

@Composable
internal fun SearchResultScreen(
    viewModel: SearchResultViewModel,
    back: () -> Unit,
    openSearchInput: (filter: Filter) -> Unit,
    openSearchResult: (filter: Filter) -> Unit,
    openTopic: (id: String) -> Unit,
    openSections: () -> Unit,
) {
    val snackbarHost = LocalSnackbarHostState.current
    val favoriteToggleError = stringResource(flow.ui.R.string.error_title)
    val sectionSaved = stringResource(flow.ui.R.string.section_saved)
    val context = LocalContext.current
    val open = stringResource(DsR.string.designsystem_action_open)
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is SearchResultSideEffect.Back -> back()
            is SearchResultSideEffect.OpenSearchInput -> openSearchInput(sideEffect.filter)
            is SearchResultSideEffect.OpenSearchResult -> openSearchResult(sideEffect.filter)
            is SearchResultSideEffect.OpenTopic -> openTopic(sideEffect.id)
            is SearchResultSideEffect.ShowFavoriteToggleError -> snackbarHost.showSnackbar(favoriteToggleError)
            // The section lands in another tab, so the message offers the way there.
            is SearchResultSideEffect.ShowSectionSaved -> if (snackbarHost.showSnackbar(sectionSaved, open)) {
                openSections()
            }
            is SearchResultSideEffect.ShowSectionUpdated -> snackbarHost.showSnackbar(
                context.getString(R.string.search_screen_section_updated, sideEffect.title),
            )
            is SearchResultSideEffect.ShowAlreadySaved -> if (
                snackbarHost.showSnackbar(
                    context.getString(R.string.search_screen_section_already_saved, sideEffect.title),
                    open,
                )
            ) {
                openSections()
            }
        }
    }
    val state by viewModel.collectAsState()
    SearchResultScreen(state, viewModel::perform)
    if (state.refineDialog) {
        RefineDialog(
            parts = QueryParts.parse(state.filter.query),
            onApply = { viewModel.perform(SearchResultAction.SetQueryParts(it)) },
            onDismiss = { viewModel.perform(SearchResultAction.RefineDismiss) },
        )
    }
    state.openedSection?.takeIf { state.updateSectionDialog }?.let { section ->
        UpdateSectionDialog(title = section.title, onAction = viewModel::perform)
    }
    if (state.saveSectionDialog) {
        SectionDialog(
            initialTitle = state.defaultSectionTitle,
            askLink = false,
            onSave = { title, _ -> viewModel.perform(SearchResultAction.SaveSection(title)) },
            onDismiss = { viewModel.perform(SearchResultAction.SaveSectionDismiss) },
        )
    }
}

@Composable
private fun SearchResultScreen(
    state: SearchPageState,
    onAction: (SearchResultAction) -> Unit,
) = Scaffold(
    topBar = { appBarState ->
        SearchAppBar(
            state = state,
            onAction = onAction,
            appBarState = appBarState,
        )
    },
    content = { padding ->
        SearchResultList(
            modifier = Modifier.padding(padding),
            state = state,
            onAction = onAction,
        )
    },
    floatingActionButton = { ScrollBackFloatingActionButton() },
)

@Composable
private fun SearchAppBar(
    state: SearchPageState,
    onAction: (SearchResultAction) -> Unit,
    appBarState: AppBarState,
) = ExpandableAppBar(
    navigationIcon = { BackButton { onAction(SearchResultAction.BackClick) } },
    title = {
        SearchTextItem(
            modifier = Modifier.fillMaxWidth(),
            filter = state.filter,
            onClick = { onAction(SearchResultAction.SearchClick) },
        )
    },
    actions = {
        TabHomeButton()
        // Filled when this exact search is a saved section: a second save would only copy it.
        val saved = state.savedSection != null
        IconButton(onClick = { onAction(SearchResultAction.SaveSectionClick) }) {
            Icon(
                icon = if (saved) FlowIcons.BookmarkChecked else FlowIcons.BookmarkUnchecked,
                contentDescription = stringResource(
                    if (saved) R.string.search_screen_section_saved_description else flow.ui.R.string.section_dialog_title_save,
                ),
            )
        }
        FilterButton(
            expanded = state.appBarExpanded,
            icon = state.filter.icon,
            onClick = { onAction(SearchResultAction.ExpandAppBarClick) },
        )
    },
    expanded = state.appBarExpanded,
    expandableContent = {
        FilterBar(
            filter = state.filter,
            categories = state.categories,
            onSelectSort = { onAction(SearchResultAction.SetSort(it)) },
            onSelectOrder = { onAction(SearchResultAction.SetOrder(it)) },
            onSelectPeriod = { onAction(SearchResultAction.SetPeriod(it)) },
            onSelectAuthor = { onAction(SearchResultAction.SetAuthor(it)) },
            onSelectCategories = { onAction(SearchResultAction.SetCategories(it)) },
        )
    },
    appBarState = appBarState,
)

@Composable
private fun FilterButton(
    expanded: Boolean,
    icon: Icon,
    onClick: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "FilterButton_Rotation",
    )
    IconButton(onClick = onClick) {
        Icon(
            modifier = Modifier.rotate(rotation),
            icon = if (expanded) {
                FlowIcons.Expand
            } else {
                icon
            },
            contentDescription = stringResource(R.string.search_screen_content_description_filter),
        )
    }
}

@Composable
private fun SearchTextItem(
    filter: Filter,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = InvertedSurface(
    modifier = modifier
        .fillMaxWidth()
        .height(AppTheme.sizes.default),
    onClick = onClick,
    shape = AppTheme.shapes.small,
    tonalElevation = AppTheme.elevations.medium,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterStart,
    ) {
        BodyLarge(
            modifier = Modifier
                .padding(horizontal = AppTheme.spaces.large)
                .alpha(if (filter.query.isNullOrBlank()) 0.7f else 1f),
            text = filter.readableQuery() ?: stringResource(DsR.string.designsystem_hint_search),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchResultList(
    modifier: Modifier,
    state: SearchPageState,
    onAction: (SearchResultAction) -> Unit,
) = LazyList(
    modifier = modifier,
    contentPadding = PaddingValues(
        top = AppTheme.spaces.medium,
        bottom = AppTheme.spaces.extraLargeBottom,
    ),
    onLastItemVisible = { onAction(SearchResultAction.ListBottomReached) },
) {
    item(key = "filters") {
        FilterChips(
            modifier = Modifier.padding(bottom = AppTheme.spaces.small),
            filter = state.filter,
            onSelectSort = { onAction(SearchResultAction.SetSort(it)) },
            onSelectOrder = { onAction(SearchResultAction.SetOrder(it)) },
            onSelectPeriod = { onAction(SearchResultAction.SetPeriod(it)) },
            onSelectAuthor = { onAction(SearchResultAction.SetAuthor(it)) },
            onCategoriesClick = { onAction(SearchResultAction.ExpandAppBarClick) },
            onRefineClick = { onAction(SearchResultAction.RefineClick) },
        )
    }
    when (val refresh = state.loadStates.refresh) {
        is LoadState.Error -> errorItem(
            // The tracker's own words say what to change in the query.
            subtitle = (refresh.error as? SearchRefusedException)?.message,
            onRetryClick = { onAction(SearchResultAction.RetryClick) },
        )
        is LoadState.Loading -> loadingItem()
        is LoadState.NotLoading -> when (state.searchContent) {
            is SearchResultContent.Content -> {
                items(items = state.searchContent.torrents) { model ->
                    TopicListItem(
                        modifier = Modifier.padding(
                            horizontal = AppTheme.spaces.mediumLarge,
                            vertical = AppTheme.spaces.mediumSmall,
                        ),
                        topicModel = model,
                        onClick = { onAction(SearchResultAction.TopicClick(model)) },
                        onFavoriteClick = { onAction(SearchResultAction.FavoriteClick(model)) },
                    )
                }
                appendItems(
                    state = state.loadStates.append,
                    onRetryClick = { onAction(SearchResultAction.RetryClick) },
                )
            }

            is SearchResultContent.Empty -> emptyItem(
                titleRes = R.string.search_screen_result_empty_title,
                subtitleRes = R.string.search_screen_result_empty_subtitle,
                imageRes = flow.ui.R.drawable.ill_empty,
            )

            is SearchResultContent.Initial -> loadingItem()
        }
    }
}

private val Filter.icon: Icon
    get() {
        var counter = 0
        if (period != Period.ALL_TIME) {
            counter++
        }
        if (author != null) {
            counter++
        }
        counter += categories.orEmpty().size
        return when (counter) {
            0 -> FlowIcons.Filters.NoFilters
            1 -> FlowIcons.Filters.Filters1
            2 -> FlowIcons.Filters.Filters2
            3 -> FlowIcons.Filters.Filters3
            4 -> FlowIcons.Filters.Filters4
            5 -> FlowIcons.Filters.Filters5
            6 -> FlowIcons.Filters.Filters6
            7 -> FlowIcons.Filters.Filters7
            8 -> FlowIcons.Filters.Filters8
            9 -> FlowIcons.Filters.Filters9
            else -> FlowIcons.Filters.Filters9Plus
        }
    }

/** A search from a user's section has changed: save it back to the section or as a new one. */
@Composable
private fun UpdateSectionDialog(
    title: String,
    onAction: (SearchResultAction) -> Unit,
) = Dialog(
    onDismissRequest = { onAction(SearchResultAction.UpdateSectionDismiss) },
    title = { Text(stringResource(R.string.search_screen_update_section_title)) },
    text = { Text(stringResource(R.string.search_screen_update_section_text, title)) },
    confirmButton = {
        TextButton(
            text = stringResource(R.string.search_screen_update_section_confirm),
            onClick = { onAction(SearchResultAction.UpdateSectionConfirm) },
        )
    },
    dismissButton = {
        TextButton(
            text = stringResource(R.string.search_screen_update_section_as_new),
            onClick = { onAction(SearchResultAction.SaveAsNewSectionClick) },
        )
    },
)
