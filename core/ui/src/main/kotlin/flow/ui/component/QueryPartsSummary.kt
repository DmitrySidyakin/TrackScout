package flow.ui.component

import flow.models.search.QueryParts

/**
 * "«Делон» · 1960–1969 · Франция, Италия · драма": what a search looks for,
 * or null when it looks for nothing in particular.
 */
fun QueryParts.summary(withWords: Boolean = true): String? = listOfNotNull(
    words.takeIf { withWords && it.isNotBlank() }?.let { "«$it»" },
    when {
        yearFrom == null && yearTo == null -> null
        yearFrom == null -> "$yearTo"
        yearTo == null || yearFrom == yearTo -> "$yearFrom"
        else -> "$yearFrom–$yearTo"
    },
    countries.takeIf(List<String>::isNotEmpty)?.joinToString(", "),
    genres.takeIf(List<String>::isNotEmpty)?.joinToString(", "),
).takeIf(List<String>::isNotEmpty)?.joinToString(" · ")
