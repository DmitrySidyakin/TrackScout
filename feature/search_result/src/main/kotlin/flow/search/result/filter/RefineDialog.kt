package flow.search.result.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import flow.designsystem.component.Dialog
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.component.rememberFocusRequester
import flow.designsystem.theme.AppTheme
import flow.designsystem.utils.RunOnFirstComposition
import flow.models.search.QueryParts
import flow.search.result.R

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
    var yearFrom by rememberSaveable { mutableStateOf(parts.yearFrom?.toString().orEmpty()) }
    var yearTo by rememberSaveable { mutableStateOf(parts.yearTo?.toString().orEmpty()) }
    var countries by rememberSaveable { mutableStateOf(parts.countries.joinToString(", ")) }
    var genres by rememberSaveable { mutableStateOf(parts.genres.joinToString(", ")) }
    val refined = parts.copy(
        yearFrom = yearFrom.toYearOrNull(),
        yearTo = yearTo.toYearOrNull(),
        countries = countries.toList(),
        genres = genres.toList(),
    )
    val yearError = (yearFrom.isNotBlank() && refined.yearFrom == null) ||
        (yearTo.isNotBlank() && refined.yearTo == null)
    val tooLong = !refined.fitsTrackerLimit
    val canApply = !yearError && !tooLong
    val apply = { if (canApply) onApply(refined) }
    // A TV remote cannot leave a text field for the buttons, so Done applies.
    val applyOnDone = KeyboardActions(onDone = { apply() })
    Dialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.search_screen_refine_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium)) {
                val focusRequester = rememberFocusRequester()
                RunOnFirstComposition { focusRequester.requestFocus() }
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium)) {
                    OutlinedTextField(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        value = yearFrom,
                        onValueChange = { yearFrom = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.search_screen_refine_year_from)) },
                        isError = yearFrom.isNotBlank() && refined.yearFrom == null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        modifier = Modifier.weight(1f),
                        value = yearTo,
                        onValueChange = { yearTo = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.search_screen_refine_year_to)) },
                        isError = yearTo.isNotBlank() && refined.yearTo == null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    )
                }
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = countries,
                    onValueChange = { countries = it },
                    label = { Text(stringResource(R.string.search_screen_refine_countries)) },
                    placeholder = { Text(stringResource(R.string.search_screen_refine_countries_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = genres,
                    onValueChange = { genres = it },
                    label = { Text(stringResource(R.string.search_screen_refine_genres)) },
                    placeholder = { Text(stringResource(R.string.search_screen_refine_genres_hint)) },
                    supportingText = {
                        Text(
                            stringResource(
                                when {
                                    tooLong -> R.string.search_screen_refine_too_long
                                    yearError -> R.string.search_screen_refine_year_error
                                    else -> R.string.search_screen_refine_hint
                                },
                            ),
                        )
                    },
                    isError = tooLong,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = applyOnDone,
                )
            }
        },
        confirmButton = {
            TextButton(
                text = stringResource(R.string.search_screen_refine_apply),
                enabled = canApply,
                onClick = apply,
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

private fun String.toYearOrNull(): Int? = trim().toIntOrNull()?.takeIf { it in 1880..2100 }

private fun String.toList(): List<String> =
    split(',', '|').map(String::trim).filter(String::isNotEmpty)
