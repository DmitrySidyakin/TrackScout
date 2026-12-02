package flow.search.result.filter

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
            QueryPartsEditor(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                state = state,
                firstFieldModifier = Modifier.focusRequester(focusRequester),
            )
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
                text = stringResource(R.string.search_screen_refine_clear),
                onClick = { onApply(QueryParts(words = parts.words)) },
            )
        },
    )
}
