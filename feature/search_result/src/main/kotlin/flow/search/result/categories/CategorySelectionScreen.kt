package flow.search.result.categories

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import flow.designsystem.component.Body
import flow.designsystem.component.Icon
import flow.designsystem.component.IconButton
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.Text
import flow.designsystem.component.rememberTvTextFieldState
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import flow.search.result.R
import flow.search.result.categories.CategorySelectionAction.QueryChange
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.state.ToggleableState
import flow.designsystem.component.LazyList
import flow.designsystem.theme.AppTheme
import flow.designsystem.utils.RunOnFirstComposition
import flow.models.forum.Category
import flow.navigation.viewModel
import flow.search.result.categories.CategorySelectionAction.ExpandClick
import flow.search.result.categories.CategorySelectionAction.RetryClick
import flow.search.result.categories.CategorySelectionAction.SelectClick
import flow.search.result.domain.models.ForumTreeItem
import flow.search.result.domain.models.SelectState
import flow.ui.component.errorItem
import flow.ui.component.loadingItem
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
internal fun CategorySelectionScreen(
    selectedCategories: List<Category>,
    onCategoriesSelected: (List<Category>) -> Unit,
    onCategoriesRemoved: (List<Category>) -> Unit,
) {
    CategorySelectionScreen(
        viewModel = viewModel(),
        selectedCategories = selectedCategories,
        onCategoriesSelected = onCategoriesSelected,
        onCategoriesRemoved = onCategoriesRemoved,
    )
}

@Composable
private fun CategorySelectionScreen(
    viewModel: CategorySelectionViewModel,
    selectedCategories: List<Category>,
    onCategoriesSelected: (List<Category>) -> Unit,
    onCategoriesRemoved: (List<Category>) -> Unit,
) {
    RunOnFirstComposition { viewModel.setSelectedCategories(selectedCategories) }
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is CategorySelectionSideEffect.OnSelect -> onCategoriesSelected(sideEffect.items)
            is CategorySelectionSideEffect.OnRemove -> onCategoriesRemoved(sideEffect.items)
        }
    }
    val state by viewModel.collectAsState()
    Column(modifier = Modifier.fillMaxSize()) {
        ForumSearchField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spaces.large, vertical = AppTheme.spaces.small),
            query = viewModel.query,
            onQueryChange = { viewModel.perform(QueryChange(it)) },
        )
        CategorySelectionScreen(
            state = state,
            searching = viewModel.query.isNotBlank(),
            onAction = viewModel::perform,
        )
    }
}

@Composable
private fun CategorySelectionScreen(
    state: CategorySelectionState,
    searching: Boolean,
    onAction: (CategorySelectionAction) -> Unit,
) = LazyList(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(vertical = AppTheme.spaces.medium),
) {
    when (state) {
        is CategorySelectionState.Loading -> loadingItem()
        is CategorySelectionState.Error -> errorItem(onRetryClick = { onAction(RetryClick) })
        is CategorySelectionState.Success -> if (state.items.isEmpty() && searching) {
            item(key = "nothing") {
                Body(
                    modifier = Modifier.padding(AppTheme.spaces.extraLarge),
                    text = stringResource(R.string.forum_search_nothing),
                    color = AppTheme.colors.outline,
                )
            }
        } else {
            dividedItems(
                items = state.items,
                key = ForumTreeItem::id,
                contentType = { it::class },
            ) { item ->
                ForumTreeItem(
                    item = item,
                    onExpandClick = { onAction(ExpandClick(item)) },
                    onSelectClick = { onAction(SelectClick(item)) },
                )
            }
        }
    }
}

/** Narrows the forum map down to names with the typed words. */
@Composable
private fun ForumSearchField(
    modifier: Modifier,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val isTv = LocalPlatformType.current == PlatformType.TV
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val tv = rememberTvTextFieldState()
    OutlinedTextField(
        modifier = modifier.then(tv.modifier),
        value = query,
        onValueChange = onQueryChange,
        readOnly = tv.readOnly,
        placeholder = { Text(stringResource(R.string.forum_search_hint)) },
        leadingIcon = { Icon(icon = FlowIcons.Search, contentDescription = null) },
        // A remote cannot reach an icon inside the field, so on TV the text is
        // cleared with the keyboard.
        trailingIcon = if (query.isNotEmpty() && !isTv) {
            {
                IconButton(
                    icon = FlowIcons.Clear,
                    contentDescription = stringResource(flow.designsystem.R.string.designsystem_action_clear),
                    onClick = { onQueryChange("") },
                )
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(
            onDone = {
                keyboardController?.hide()
                focusManager.moveFocus(FocusDirection.Down)
            },
        ),
    )
}

@Composable
private fun ForumTreeItem(
    modifier: Modifier = Modifier,
    item: ForumTreeItem,
    onExpandClick: () -> Unit,
    onSelectClick: () -> Unit,
) {
    when (item) {
        is ForumTreeItem.Root -> when {
            !item.expandable -> Unit
            item.selectable -> ExpandableSelectableCategoryListItem(
                modifier = modifier,
                text = item.name,
                expanded = item.expanded,
                selected = item.selectState.toUiState(),
                onExpand = onExpandClick,
                onSelect = onSelectClick,
            )
            else -> ExpandableCategoryListItem(
                modifier = modifier,
                text = item.name,
                expanded = item.expanded,
                highlighted = item.hasSelected,
                onExpand = onExpandClick,
            )
        }

        is ForumTreeItem.Group -> {
            if (item.expandable) {
                ExpandableSelectableCategoryListItem(
                    modifier = modifier,
                    text = item.name,
                    contentPadding = PaddingValues(
                        start = AppTheme.spaces.extraExtraLarge,
                        end = AppTheme.spaces.small,
                    ),
                    expanded = item.expanded,
                    selected = item.selectState.toUiState(),
                    onExpand = onExpandClick,
                    onSelect = onSelectClick,
                )
            } else {
                SelectableCategoryListItem(
                    modifier = modifier,
                    text = item.name,
                    contentPadding = PaddingValues(
                        start = AppTheme.spaces.extraExtraLarge,
                        end = AppTheme.spaces.small,
                    ),
                    selected = item.selectState.toUiState(),
                    onSelect = onSelectClick,
                )
            }
        }

        is ForumTreeItem.Category -> {
            SelectableCategoryListItem(
                modifier = modifier,
                text = item.name,
                contentPadding = PaddingValues(
                    start = AppTheme.spaces.extraExtraLarge,
                    end = AppTheme.spaces.small,
                ),
                selected = item.selectState.toUiState(),
                onSelect = onSelectClick,
            )
        }
    }
}

private fun SelectState.toUiState(): ToggleableState = when (this) {
    SelectState.PartSelected -> ToggleableState.Indeterminate
    SelectState.Selected -> ToggleableState.On
    SelectState.Unselected -> ToggleableState.Off
}
