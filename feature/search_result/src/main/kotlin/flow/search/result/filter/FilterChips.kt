package flow.search.result.filter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import flow.designsystem.component.DropdownMenu
import flow.designsystem.component.DropdownMenuItem
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.rememberExpandState
import flow.designsystem.theme.AppTheme
import flow.models.search.Filter
import flow.models.search.Order
import flow.models.search.Period
import flow.models.search.QueryParts
import flow.models.search.Sort
import flow.models.topic.Author
import flow.search.result.R
import flow.ui.component.resId

/**
 * The search's filters at a glance, above the results: sort and order, period, forum and author.
 * Each opens its choices in place; the forum opens the full filter panel.
 */
@Composable
internal fun FilterChips(
    filter: Filter,
    onSelectSort: (Sort) -> Unit,
    onSelectOrder: (Order) -> Unit,
    onSelectPeriod: (Period) -> Unit,
    onSelectAuthor: (Author?) -> Unit,
    onCategoriesClick: () -> Unit,
    onRefineClick: () -> Unit,
    modifier: Modifier = Modifier,
) = LazyRow(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = AppTheme.spaces.mediumLarge),
    horizontalArrangement = Arrangement.spacedBy(AppTheme.spaces.small),
) {
    item {
        DropdownChip(
            // The sort names complete "Sort by …"; a chip on its own reads "By date".
            label = stringResource(R.string.search_screen_chip_sort, stringResource(filter.sort.resId).lowercase()),
            items = Sort.entries,
            itemLabel = { stringResource(it.resId) },
            onSelect = onSelectSort,
            highlighted = true,
        )
    }
    item {
        Chip(
            label = when (filter.order) {
                Order.DESCENDING -> stringResource(R.string.search_screen_chip_descending)
                Order.ASCENDING -> stringResource(R.string.search_screen_chip_ascending)
            },
            onClick = {
                onSelectOrder(if (filter.order == Order.DESCENDING) Order.ASCENDING else Order.DESCENDING)
            },
        )
    }
    item {
        DropdownChip(
            label = stringResource(filter.period.resId).replaceFirstChar(Char::uppercaseChar),
            items = Period.entries,
            itemLabel = { stringResource(it.resId).replaceFirstChar(Char::uppercaseChar) },
            onSelect = onSelectPeriod,
            highlighted = filter.period != Period.ALL_TIME,
        )
    }
    item {
        val categories = filter.categories.orEmpty()
        Chip(
            label = when (categories.size) {
                0 -> stringResource(R.string.search_screen_filter_category_label) + ": " +
                    stringResource(R.string.search_screen_filter_categories_all)
                1 -> categories.single().name
                else -> stringResource(R.string.search_screen_filter_category_label) + ": " +
                    stringResource(R.string.search_screen_filter_category_counter, categories.size)
            },
            highlighted = categories.isNotEmpty(),
            onClick = onCategoriesClick,
        )
    }
    item {
        val parts = QueryParts.parse(filter.query)
        Chip(
            label = parts.summary() ?: stringResource(R.string.search_screen_refine_chip),
            highlighted = parts.hasRefinements,
            onClick = onRefineClick,
        )
    }
    filter.author?.let { author ->
        item {
            Chip(
                label = author.name + "  ✕",
                highlighted = true,
                onClick = { onSelectAuthor(null) },
            )
        }
    }
}

@Composable
private fun <T> DropdownChip(
    label: String,
    items: List<T>,
    itemLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    highlighted: Boolean = false,
) {
    val dropdownState = rememberExpandState()
    Box {
        Chip(label = "$label  ▾", highlighted = highlighted, onClick = dropdownState::expand)
        DropdownMenu(
            expanded = dropdownState.expanded,
            onDismissRequest = dropdownState::collapse,
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    modifier = Modifier
                        .padding(horizontal = AppTheme.spaces.large)
                        .height(AppTheme.sizes.default),
                    item = item,
                    itemLabel = itemLabel,
                    onClick = {
                        onSelect(item)
                        dropdownState.collapse()
                    },
                )
            }
        }
    }
}

@Composable
private fun Chip(
    label: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) = Surface(
    modifier = Modifier.height(36.dp),
    onClick = onClick,
    shape = AppTheme.shapes.circle,
    color = if (highlighted) AppTheme.colors.primaryContainer else AppTheme.colors.surface,
    border = if (highlighted) null else BorderStroke(1.dp, AppTheme.colors.outlineVariant),
) {
    Box(
        modifier = Modifier.padding(horizontal = AppTheme.spaces.large),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = AppTheme.typography.labelLarge,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** "1960–1969 · Франция, Италия · драма", or null when the query has none of these. */
private fun QueryParts.summary(): String? = listOfNotNull(
    when {
        yearFrom == null && yearTo == null -> null
        yearFrom == yearTo || yearTo == null -> "$yearFrom"
        yearFrom == null -> "$yearTo"
        else -> "$yearFrom–$yearTo"
    },
    countries.takeIf(List<String>::isNotEmpty)?.joinToString(", "),
    genres.takeIf(List<String>::isNotEmpty)?.joinToString(", "),
).takeIf(List<String>::isNotEmpty)?.joinToString(" · ")
