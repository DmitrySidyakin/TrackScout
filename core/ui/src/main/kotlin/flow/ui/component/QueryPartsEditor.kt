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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import flow.designsystem.component.IconButton
import flow.designsystem.component.OutlinedTextField
import flow.designsystem.component.rememberTvTextFieldState
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.theme.AppTheme
import flow.models.search.QueryParts
import flow.ui.R

/** What [QueryPartsEditor] edits: the fields as typed. */
@Stable
class QueryPartsEditorState(private val initial: QueryParts) {
    var words by mutableStateOf(initial.words)
    var yearFrom by mutableStateOf(initial.yearFrom?.toString().orEmpty())
    var yearTo by mutableStateOf(initial.yearTo?.toString().orEmpty())
    var countries by mutableStateOf(initial.countries.joinToString(", "))
    var genres by mutableStateOf(initial.genres.joinToString(", "))
    var excludedCountries by mutableStateOf(initial.excludedCountries.joinToString(", "))

    val parts: QueryParts
        get() = initial.copy(
            words = words.trim(),
            yearFrom = yearFrom.toYearOrNull(),
            yearTo = yearTo.toYearOrNull(),
            countries = countries.items(),
            // The listed genres in the list's order, so that ticking them in another
            // order makes the same query; typed ones after them.
            genres = genres.items().let { typed ->
                QueryParts.GENRES.filter { genre -> typed.any { it.equals(genre, ignoreCase = true) } } +
                    typed.filter { it.lowercase() !in QueryParts.GENRES }
            },
            excludedCountries = excludedCountries.items(),
        )

    val yearFromError: Boolean get() = yearFrom.isNotBlank() && yearFrom.toYearOrNull() == null
    val yearToError: Boolean get() = yearTo.isNotBlank() && yearTo.toYearOrNull() == null
    val tooLong: Boolean get() = !parts.fitsTrackerLimit
    val tooManyWildcards: Boolean get() = !parts.fitsWildcardLimit
    val isValid: Boolean get() = !yearFromError && !yearToError && !tooLong && !tooManyWildcards

    val countryList: List<String> get() = countries.items()
    val genreList: List<String> get() = genres.items()
    val excludedCountryList: List<String> get() = excludedCountries.items()

    // A country is either wanted or left out: ticking it in one list takes it out of the other.
    fun toggleCountry(country: String) {
        countries = countries.toggled(country)
        excludedCountries = excludedCountries.without(country)
    }

    fun toggleExcludedCountry(country: String) {
        excludedCountries = excludedCountries.toggled(country)
        countries = countries.without(country)
    }

    fun toggleGenre(genre: String) {
        genres = genres.toggled(genre)
    }

    fun clearRefinements() {
        yearFrom = ""
        yearTo = ""
        countries = ""
        genres = ""
        excludedCountries = ""
    }
}

@Composable
fun rememberQueryPartsEditorState(parts: QueryParts): QueryPartsEditorState =
    remember(parts) { QueryPartsEditorState(parts) }

/**
 * Words, years, countries (wanted and left out) and genres of a tracker
 * search. Countries and genres are typed, or picked from lists that open under their fields: on a TV
 * a remote reaches the chips one press at a time.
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
    PresetField(
        value = state.countries,
        onValueChange = { state.countries = it },
        label = stringResource(R.string.query_parts_countries),
        placeholder = stringResource(R.string.query_parts_countries_hint),
        presets = QueryParts.COUNTRY_NAMES,
        picked = state.countryList,
        onToggle = state::toggleCountry,
    )
    PresetField(
        value = state.excludedCountries,
        onValueChange = { state.excludedCountries = it },
        label = stringResource(R.string.query_parts_excluded_countries),
        placeholder = stringResource(R.string.query_parts_excluded_countries_hint),
        presets = QueryParts.COUNTRY_NAMES,
        picked = state.excludedCountryList,
        onToggle = state::toggleExcludedCountry,
    )
    PresetField(
        value = state.genres,
        onValueChange = { state.genres = it },
        label = stringResource(R.string.query_parts_genres),
        placeholder = stringResource(R.string.query_parts_genres_hint),
        presets = QueryParts.GENRES,
        picked = state.genreList,
        onToggle = state::toggleGenre,
    )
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

/**
 * A comma-separated field with its usual values as chips under it, opened and
 * closed by the arrow at the field's end and closed at first so that the form
 * stays short. A chip adds its value to the field or takes it out; the field's
 * text stays the one source. A TV remote cannot reach a button inside a field,
 * so there Right on the field (not being edited) opens and closes the list.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    presets: List<String>,
    picked: List<String>,
    onToggle: (String) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.small)) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val tvField = rememberTvTextFieldState()
    OutlinedTextField(
        modifier = Modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (tvField.readOnly && event.key == Key.DirectionRight) {
                    if (event.type == KeyEventType.KeyDown) expanded = !expanded
                    true
                } else {
                    false
                }
            }
            .then(tvField.modifier),
        readOnly = tvField.readOnly,
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        trailingIcon = {
            IconButton(
                modifier = Modifier.rotate(if (expanded) 180f else 0f),
                icon = FlowIcons.Expand,
                contentDescription = stringResource(
                    if (expanded) R.string.query_parts_list_hide else R.string.query_parts_list_show,
                ),
                tint = AppTheme.colors.primary,
                onClick = { expanded = !expanded },
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )
    if (expanded) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
        ) {
            presets.forEach { preset ->
                ToggleChip(
                    label = preset.replaceFirstChar(Char::uppercaseChar),
                    selected = picked.any { it.equals(preset, ignoreCase = true) },
                    onClick = { onToggle(preset) },
                )
            }
        }
    }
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

private fun String.items(): List<String> = split(',', '|').map(String::trim).filter(String::isNotEmpty)

/** The list in this text with [item] added, or taken out if it is there in any case. */
private fun String.toggled(item: String): String {
    val items = items()
    val next = if (items.any { it.equals(item, ignoreCase = true) }) {
        items.filterNot { it.equals(item, ignoreCase = true) }
    } else {
        items + item
    }
    return next.joinToString(", ")
}

/** The list in this text without [item] in any case, or the text as it is if [item] is not there. */
private fun String.without(item: String): String {
    val items = items()
    return if (items.any { it.equals(item, ignoreCase = true) }) {
        items.filterNot { it.equals(item, ignoreCase = true) }.joinToString(", ")
    } else {
        this
    }
}

private fun String.toYearOrNull(): Int? = trim().toIntOrNull()?.takeIf { it in 1880..2100 }
