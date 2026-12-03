package flow.search.result.filter

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import flow.designsystem.component.Dialog
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.component.rememberFocusRequester
import flow.designsystem.theme.AppTheme
import flow.designsystem.utils.RunOnFirstComposition
import flow.models.search.QueryParts
import flow.search.result.R
import flow.ui.component.QueryPartsEditor
import flow.ui.component.rememberQueryPartsEditorState

/**
 * Years, countries and genres of a search, as release titles state them.
 * They go into the query's text; the words already there are kept.
 */
@Composable
internal fun RefineDialog(
    parts: QueryParts,
    onApply: (QueryParts) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberQueryPartsEditorState(parts)
    Dialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.search_screen_refine_title)) },
        text = {
            val focusRequester = rememberFocusRequester()
            RunOnFirstComposition { focusRequester.requestFocus() }
            // Clearing ends the form rather than joining the buttons: three of them do
            // not fit in a row, and away from "Cancel" it is not pressed by mistake.
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                QueryPartsEditor(
                    state = state,
                    firstFieldModifier = Modifier.focusRequester(focusRequester),
                )
                if (parts.hasRefinements) {
                    TextButton(
                        modifier = Modifier.padding(top = AppTheme.spaces.medium),
                        text = stringResource(R.string.search_screen_refine_clear),
                        color = AppTheme.colors.error,
                        onClick = { onApply(QueryParts(words = parts.words)) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                text = stringResource(R.string.search_screen_refine_apply),
                enabled = state.isValid,
                onClick = { onApply(state.parts) },
            )
        },
        dismissButton = {
            TextButton(
                text = stringResource(flow.designsystem.R.string.designsystem_action_cancel),
                onClick = onDismiss,
            )
        },
    )
}
