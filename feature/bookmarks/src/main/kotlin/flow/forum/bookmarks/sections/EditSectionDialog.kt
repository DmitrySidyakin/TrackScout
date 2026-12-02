package flow.forum.bookmarks.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import flow.designsystem.component.Body
import flow.designsystem.component.Dialog
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.component.rememberFocusRequester
import flow.designsystem.theme.AppTheme
import flow.designsystem.utils.RunOnFirstComposition
import flow.forum.bookmarks.R
import flow.models.forum.Category
import flow.models.search.QueryParts
import flow.models.search.Section
import flow.ui.component.QueryPartsEditor
import flow.ui.component.rememberQueryPartsEditorState

/**
 * A section's name and what it searches for: words, years, countries and
 * genres. Its forum sections and sort are shown but kept as they are.
 */
@Composable
internal fun EditSectionDialog(
    section: Section,
    onSave: (title: String, parts: QueryParts) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(section) { mutableStateOf(section.title) }
    val editor = rememberQueryPartsEditorState(QueryParts.parse(section.filter.query))
    val canSave = title.isNotBlank() && editor.isValid
    Dialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sections_edit_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium),
            ) {
                val focusRequester = rememberFocusRequester()
                RunOnFirstComposition { focusRequester.requestFocus() }
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(flow.ui.R.string.section_dialog_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                section.filter.categories
                    ?.map(Category::name)
                    ?.filter(String::isNotBlank)
                    ?.takeIf(List<String>::isNotEmpty)
                    ?.let { names ->
                        Body(
                            text = stringResource(R.string.sections_edit_forums, names.joinToString(", ")),
                            color = AppTheme.colors.outline,
                        )
                    }
                QueryPartsEditor(state = editor, showWords = true)
            }
        },
        confirmButton = {
            TextButton(
                text = stringResource(flow.ui.R.string.section_dialog_save),
                enabled = canSave,
                onClick = { onSave(title, editor.parts) },
            )
        },
        dismissButton = {
            TextButton(
                text = stringResource(flow.ui.R.string.section_dialog_cancel),
                onClick = onDismiss,
            )
        },
    )
}
