package flow.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.rememberTvTextFieldState
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.theme.AppTheme
import flow.models.search.QueryParts
import flow.ui.R

/** What [QueryPartsEditor] edits: the fields as typed, and the genres picked. */
@Stable
class QueryPartsEditorState(private val initial: QueryParts) {
    var words by mutableStateOf(initial.words)
    var yearFrom by mutableStateOf(initial.yearFrom?.toString().orEmpty())
    var yearTo by mutableStateOf(initial.yearTo?.toString().orEmpty())
    var countries by mutableStateOf(initial.countries.joinToString(", "))
    val genres = mutableStateListOf<String>().apply { addAll(initial.genres) }

    val parts: QueryParts
        get() = initial.copy(
            words = words.trim(),
            yearFrom = yearFrom.toYearOrNull(),
            yearTo = yearTo.toYearOrNull(),
            countries = countries.split(',', '|').map(String::trim).filter(String::isNotEmpty),
            genres = QueryParts.GENRES.filter { it in genres } + genres.filter { it !in QueryParts.GENRES },
        )

    val yearFromError: Boolean get() = yearFrom.isNotBlank() && yearFrom.toYearOrNull() == null
    val yearToError: Boolean get() = yearTo.isNotBlank() && yearTo.toYearOrNull() == null
    val tooLong: Boolean get() = !parts.fitsTrackerLimit
    val tooManyWildcards: Boolean get() = !parts.fitsWildcardLimit
    val isValid: Boolean get() = !yearFromError && !yearToError && !tooLong && !tooManyWildcards

    fun toggleGenre(genre: String) {
        if (!genres.remove(genre)) genres.add(genre)
    }

    fun clearRefinements() {
        yearFrom = ""
        yearTo = ""
        countries = ""
        genres.clear()
    }
}

@Composable
fun rememberQueryPartsEditorState(parts: QueryParts): QueryPartsEditorState =
    remember(parts) { QueryPartsEditorState(parts) }

/**
 * Words, years, countries and genres of a tracker search. Genres are picked
 * from the list rather than typed: on a TV a remote reaches them one press at
 * a time, and the text fields hand the focus on to them with the keyboard's
 * Next key.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QueryPartsEditor(
    state: QueryPartsEditorState,
    modifier: Modifier = Modifier,
    showWords: Boolean = false,
    firstFieldModifier: Modifier = Modifier,
) = Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium),
) {
    if (showWords) {
        val tvWords = rememberTvTextFieldState()
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .then(firstFieldModifier)
                .then(tvWords.modifier),
            readOnly = tvWords.readOnly,
            value = state.words,
            onValueChange = { state.words = it },
            label = { Text(stringResource(R.string.query_parts_words)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.medium)) {
        val tvYearFrom = rememberTvTextFieldState()
        val tvYearTo = rememberTvTextFieldState()
        OutlinedTextField(
            modifier = Modifier
                .weight(1f)
                .then(if (showWords) Modifier else firstFieldModifier)
                .then(tvYearFrom.modifier),
            readOnly = tvYearFrom.readOnly,
            value = state.yearFrom,
            onValueChange = { state.yearFrom = it.filter(Char::isDigit).take(4) },
            label = { Text(stringResource(R.string.query_parts_year_from)) },
            isError = state.yearFromError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            modifier = Modifier
                .weight(1f)
                .then(tvYearTo.modifier),
            readOnly = tvYearTo.readOnly,
            value = state.yearTo,
            onValueChange = { state.yearTo = it.filter(Char::isDigit).take(4) },
            label = { Text(stringResource(R.string.query_parts_year_to)) },
            isError = state.yearToError,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        )
    }
    val tvCountries = rememberTvTextFieldState()
    OutlinedTextField(
        modifier = Modifier
            .fillMaxWidth()
            .then(tvCountries.modifier),
        readOnly = tvCountries.readOnly,
        value = state.countries,
        onValueChange = { state.countries = it },
        label = { Text(stringResource(R.string.query_parts_countries)) },
        placeholder = { Text(stringResource(R.string.query_parts_countries_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )
    Text(
        text = stringResource(R.string.query_parts_genres),
        style = AppTheme.typography.labelLarge,
        color = AppTheme.colors.outline,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
    ) {
        (QueryParts.GENRES + state.genres.filter { it !in QueryParts.GENRES }).forEach { genre ->
            ToggleChip(
                label = genre.replaceFirstChar(Char::uppercaseChar),
                selected = genre in state.genres,
                onClick = { state.toggleGenre(genre) },
            )
        }
    }
    Text(
        text = stringResource(
            when {
                state.tooManyWildcards -> R.string.query_parts_too_many_wildcards
                state.tooLong -> R.string.query_parts_too_long
                state.yearFromError || state.yearToError -> R.string.query_parts_year_error
                else -> R.string.query_parts_hint
            },
        ),
        style = AppTheme.typography.bodySmall,
        color = if (state.isValid) AppTheme.colors.outline else AppTheme.colors.error,
    )
}

@Composable
private fun ToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.height(32.dp),
        onClick = onClick,
        shape = AppTheme.shapes.circle,
        color = if (selected) AppTheme.colors.primaryContainer else AppTheme.colors.surface,
        border = if (selected) null else BorderStroke(1.dp, AppTheme.colors.outlineVariant),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = AppTheme.spaces.mediumLarge),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (selected) "✓ $label" else label,
                style = AppTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

private fun String.toYearOrNull(): Int? = trim().toIntOrNull()?.takeIf { it in 1880..2100 }
