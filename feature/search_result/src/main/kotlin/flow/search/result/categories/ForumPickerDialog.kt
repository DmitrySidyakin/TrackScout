package flow.search.result.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import flow.designsystem.theme.AppTheme
import flow.models.forum.Category
import flow.search.result.R

/**
 * The whole forum map with checkboxes, for picking the forum sections a user's
 * section searches in. Unlike the search filter it has no "current" page:
 * there are no results yet to take sections from.
 */
@Composable
internal fun ForumPickerDialog(
    selected: List<Category>,
    onSubmit: (List<Category>) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedState = remember { mutableStateListOf(*selected.toTypedArray()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxHeight(0.9f),
            shape = AppTheme.shapes.large,
            tonalElevation = AppTheme.elevations.medium,
        ) {
            // A remote reaches buttons under a long list only past its last row,
            // so on TV they sit beside the title, one step up from the search field.
            val isTv = LocalPlatformType.current == PlatformType.TV
            val buttons: @Composable () -> Unit = {
                TextButton(
                    text = stringResource(flow.designsystem.R.string.designsystem_action_cancel),
                    onClick = onDismiss,
                )
                TextButton(
                    text = stringResource(flow.designsystem.R.string.designsystem_action_apply),
                    onClick = { onSubmit(selectedState.toList()) },
                )
            }
            Column {
                Row(
                    modifier = Modifier.padding(
                        start = AppTheme.spaces.extraLarge,
                        end = AppTheme.spaces.large,
                        top = AppTheme.spaces.small,
                        bottom = AppTheme.spaces.small,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = AppTheme.spaces.medium),
                        text = stringResource(R.string.new_section_forums),
                        style = AppTheme.typography.titleMedium,
                    )
                    if (isTv) buttons()
                }
                Box(modifier = Modifier.weight(1f)) {
                    CategorySelectionScreen(
                        selectedCategories = selectedState,
                        onCategoriesSelected = selectedState::addNew,
                        onCategoriesRemoved = selectedState::removeById,
                    )
                }
                if (!isTv) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppTheme.spaces.large, vertical = AppTheme.spaces.small),
                        horizontalArrangement = Arrangement.End,
                    ) { buttons() }
                }
            }
        }
    }
}

/*
 * Picks are matched by id: a forum taken from search results may carry another
 * name than the forum map gives it.
 */
internal fun MutableList<Category>.addNew(items: List<Category>) {
    val ids = mapTo(mutableSetOf(), Category::id)
    addAll(items.filter { ids.add(it.id) })
}

internal fun MutableList<Category>.removeById(items: List<Category>) {
    val ids = items.mapTo(mutableSetOf(), Category::id)
    removeAll { it.id in ids }
}
