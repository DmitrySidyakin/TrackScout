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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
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
            Column {
                Text(
                    modifier = Modifier.padding(
                        horizontal = AppTheme.spaces.extraLarge,
                        vertical = AppTheme.spaces.large,
                    ),
                    text = stringResource(R.string.new_section_forums),
                    style = AppTheme.typography.titleMedium,
                )
                Box(modifier = Modifier.weight(1f)) {
                    CategorySelectionScreen(
                        selectedCategories = selectedState,
                        onCategoriesSelected = selectedState::addAll,
                        onCategoriesRemoved = selectedState::removeAll,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppTheme.spaces.large, vertical = AppTheme.spaces.small),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        text = stringResource(flow.designsystem.R.string.designsystem_action_cancel),
                        onClick = onDismiss,
                    )
                    TextButton(
                        text = stringResource(flow.designsystem.R.string.designsystem_action_apply),
                        // Picking a group adds its sections, some of which may be picked already.
                        onClick = { onSubmit(selectedState.distinctBy(Category::id)) },
                    )
                }
            }
        }
    }
}
