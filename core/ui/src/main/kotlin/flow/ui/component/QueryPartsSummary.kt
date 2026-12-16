package flow.ui.component

import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.QueryParts

/**
 * "«Делон» · 1960–1969 · Франция, Италия · драма · −США": what a search looks for,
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
    excludedCountries.takeIf(List<String>::isNotEmpty)?.joinToString(", ") { "−$it" },
).takeIf(List<String>::isNotEmpty)?.joinToString(" · ")

/**
 * A name to offer for a search kept as a user's section: what it looks for,
 * "«Делон» · 1960–1969 · драма", else its forum sections, else nothing.
 */
fun Filter.sectionTitle(): String = QueryParts.parse(query).summary() ?: forumsSummary().orEmpty()

/**
 * "Арт-хаус и авторское кино, Короткий метр +4": the first forum sections by
 * name and how many more, so a group picked whole stays one line long.
 */
fun Filter.forumsSummary(shown: Int = 2): String? {
    val names = categories?.map(Category::name)?.filter(String::isNotBlank)?.takeIf(List<String>::isNotEmpty)
        ?: return null
    val more = names.size - shown
    return names.take(shown).joinToString(", ") + if (more > 0) " +$more" else ""
}

/**
 * The query as a person reads it: "«Делон» · 1960–1969 · драма" rather than
 * the tracker's `Делон драма 196*`; a plain query as typed; null when blank.
 */
fun Filter.readableQuery(): String? {
    val query = query?.takeIf(String::isNotBlank) ?: return null
    val parts = QueryParts.parse(query)
    return if (parts.hasRefinements) parts.summary() ?: query else query
}
