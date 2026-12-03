package flow.models.search

/**
 * A user's own tracker section: a named search, e.g. "French films of the 60s"
 * made of several forum sections and a query.
 */
data class Section(
    val id: Long,
    val title: String,
    val filter: Filter,
)

/**
 * Whether two filters search for the same thing: the same text, forum
 * sections, author, sort and period, however the sections are ordered or
 * named and whether a blank query is null or empty.
 */
fun Filter.isSameSearch(other: Filter): Boolean =
    query.orEmpty().trim() == other.query.orEmpty().trim() &&
        categories.orEmpty().map { it.id }.toSet() == other.categories.orEmpty().map { it.id }.toSet() &&
        author?.id == other.author?.id &&
        author?.name.orEmpty() == other.author?.name.orEmpty() &&
        sort == other.sort &&
        order == other.order &&
        period == other.period
