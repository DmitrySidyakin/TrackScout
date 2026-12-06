package flow.search.result.section

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import flow.designsystem.component.AppBar
import flow.designsystem.component.BackButton
import flow.designsystem.component.Body
import flow.designsystem.component.BodyLarge
import flow.designsystem.component.Button
import flow.designsystem.component.Dialog
import flow.designsystem.component.Icon
import flow.designsystem.component.LazyList
import flow.designsystem.component.LocalSnackbarHostState
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.Scaffold
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.component.rememberTvTextFieldState
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.theme.AppTheme
import flow.models.search.Filter
import flow.search.result.R
import flow.search.result.categories.ForumPickerDialog
import flow.search.result.domain.PickedForums
import flow.ui.component.QueryPartsEditor
import flow.ui.component.loadingItem
import flow.ui.component.sectionTitle
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/**
 * A user's section put together on its own screen rather than saved from a
 * search: a name, forum sections picked from the whole forum map, and words,
 * years, countries and genres. The results can be looked at before saving.
 *
 * The buttons sit below the form, not in the app bar: a TV remote reaches them
 * from the last field with one press down.
 */
@Composable
internal fun SectionEditorScreen(
    viewModel: SectionEditorViewModel,
    back: () -> Unit,
    openSearchResult: (Filter) -> Unit,
) {
    val snackbarHost = LocalSnackbarHostState.current
    val saveError = stringResource(flow.ui.R.string.error_something_goes_wrong)
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is SectionEditorSideEffect.Back -> back()
            is SectionEditorSideEffect.OpenSearchResult -> openSearchResult(sideEffect.filter)
            is SectionEditorSideEffect.ShowSaveError -> snackbarHost.showSnackbar(saveError)
        }
    }
    val state by viewModel.collectAsState()
    // The system back, a gesture included, asks first like the app bar arrow
    // does once something has been put in.
    BackHandler(enabled = viewModel.isDirty(state)) { viewModel.perform(SectionEditorAction.BackClick) }
    SectionEditorScreen(state, viewModel, viewModel::perform)
    if (state.exitDialog) {
        ExitDialog(
            canSave = state.canSearch(viewModel.editor),
            onAction = viewModel::perform,
        )
    }
    if (state.forumPicker) {
        ForumPickerDialog(
            selected = state.categories,
            onSubmit = { viewModel.perform(SectionEditorAction.ForumsPicked(it)) },
            onDismiss = { viewModel.perform(SectionEditorAction.ForumsDismiss) },
        )
    }
}

@Composable
private fun SectionEditorScreen(
    state: SectionEditorState,
    viewModel: SectionEditorViewModel,
    onAction: (SectionEditorAction) -> Unit,
) = Scaffold(
    topBar = { appBarState ->
        AppBar(
            navigationIcon = { BackButton { onAction(SectionEditorAction.BackClick) } },
            title = {
                Text(
                    stringResource(if (state.isEditing) R.string.edit_section_title else R.string.new_section_title),
                )
            },
            appBarState = appBarState,
        )
    },
    content = { padding ->
        val canSearch = state.canSearch(viewModel.editor)
        // The app's scaffold takes the navigation bar's insets and pads only for its
        // own bottom bar, which this screen does not show: without this the last
        // button stays under the on-screen navigation buttons.
        val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyList(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(
                start = AppTheme.spaces.large,
                end = AppTheme.spaces.large,
                top = AppTheme.spaces.large,
                bottom = AppTheme.spaces.large + navigationBar,
            ),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.large),
        ) {
            if (state.loading) {
                loadingItem()
                return@LazyList
            }
            // No field takes the focus on opening: the name may stay blank, and a
            // keyboard over half the form would hide the forum sections.
            item(key = "title") {
                val suggestion = viewModel.filter(state.categories).sectionTitle()
                val tvTitle = rememberTvTextFieldState()
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(tvTitle.modifier),
                    readOnly = tvTitle.readOnly,
                    value = viewModel.title,
                    onValueChange = { viewModel.title = it },
                    label = { Text(stringResource(flow.ui.R.string.section_dialog_name)) },
                    placeholder = {
                        Text(
                            text = suggestion.ifBlank { stringResource(R.string.new_section_name_example) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    // The placeholder shows only while the field has the focus, so the
                    // name to be used is spelled out below it as well.
                    supportingText = {
                        Text(
                            text = if (viewModel.title.isBlank() && suggestion.isNotBlank()) {
                                stringResource(R.string.new_section_name_auto, suggestion)
                            } else {
                                stringResource(R.string.new_section_name_hint)
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            item(key = "forums") {
                ForumsBlock(
                    picked = state.pickedForums,
                    onPickClick = { onAction(SectionEditorAction.ForumsClick) },
                    onRemoveClick = { onAction(SectionEditorAction.RemoveForums(it.ids)) },
                )
            }
            item(key = "query") {
                QueryPartsEditor(state = viewModel.editor, showWords = true)
            }
            item(key = "buttons") {
                Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.small)) {
                    if (!canSearch && viewModel.editor.isValid) {
                        Body(
                            text = stringResource(R.string.new_section_empty_hint),
                            color = AppTheme.colors.outline,
                        )
                    }
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.new_section_save),
                        enabled = canSearch,
                        onClick = { onAction(SectionEditorAction.SaveClick) },
                    )
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.new_section_show_results),
                        enabled = canSearch,
                        onClick = { onAction(SectionEditorAction.ShowResultsClick) },
                    )
                }
            }
        }
    },
)

/**
 * Leaving a filled-in form: keep the section, throw it away, or go on editing.
 * Saving is offered only when the form makes a section.
 */
@Composable
private fun ExitDialog(
    canSave: Boolean,
    onAction: (SectionEditorAction) -> Unit,
) = Dialog(
    onDismissRequest = { onAction(SectionEditorAction.ExitDismiss) },
    title = { Text(stringResource(R.string.new_section_exit_title)) },
    text = {
        Text(
            stringResource(
                if (canSave) R.string.new_section_exit_text else R.string.new_section_exit_text_incomplete,
            ),
        )
    },
    // Three answers do not fit in a row on a phone, so they are stacked, the main one first.
    confirmButton = {
        Column(horizontalAlignment = Alignment.End) {
            if (canSave) {
                TextButton(
                    text = stringResource(flow.ui.R.string.section_dialog_save),
                    onClick = { onAction(SectionEditorAction.SaveClick) },
                )
            }
            TextButton(
                text = stringResource(R.string.new_section_exit_discard),
                color = AppTheme.colors.error,
                onClick = { onAction(SectionEditorAction.ExitConfirm) },
            )
            TextButton(
                text = stringResource(R.string.new_section_exit_stay),
                onClick = { onAction(SectionEditorAction.ExitDismiss) },
            )
        }
    },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForumsBlock(
    picked: List<PickedForums>,
    onPickClick: () -> Unit,
    onRemoveClick: (PickedForums) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.small)) {
    Text(
        text = stringResource(R.string.new_section_forums),
        style = AppTheme.typography.labelLarge,
        color = AppTheme.colors.outline,
    )
    Surface(
        onClick = onPickClick,
        shape = AppTheme.shapes.large,
        tonalElevation = AppTheme.elevations.small,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spaces.large)
                .defaultMinSize(minHeight = AppTheme.sizes.default),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon = FlowIcons.Forum, tint = AppTheme.colors.primary, contentDescription = null)
            BodyLarge(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = AppTheme.spaces.medium, vertical = AppTheme.spaces.large),
                text = if (picked.isEmpty()) {
                    stringResource(R.string.new_section_forums_all)
                } else {
                    stringResource(R.string.new_section_forums_count, picked.size)
                },
            )
            Text(
                text = stringResource(R.string.new_section_forums_pick),
                style = AppTheme.typography.labelLarge,
                color = AppTheme.colors.primary,
            )
        }
    }
    if (picked.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
        ) {
            picked.forEach { forums ->
                val label = if (forums.whole) {
                    stringResource(R.string.new_section_forum_whole, forums.name)
                } else {
                    forums.name
                }
                RemovableChip(
                    label = label,
                    removeDescription = stringResource(R.string.new_section_forum_remove, label),
                    onClick = { onRemoveClick(forums) },
                )
            }
        }
    }
}

@Composable
private fun RemovableChip(
    label: String,
    removeDescription: String,
    onClick: () -> Unit,
) = Surface(
    modifier = Modifier.height(32.dp),
    onClick = onClick,
    shape = AppTheme.shapes.circle,
    color = AppTheme.colors.primaryContainer,
) {
    Box(
        modifier = Modifier.padding(horizontal = AppTheme.spaces.mediumLarge),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = label,
                style = AppTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                modifier = Modifier.padding(start = AppTheme.spaces.small),
                icon = FlowIcons.Clear,
                contentDescription = removeDescription,
            )
        }
    }
}
