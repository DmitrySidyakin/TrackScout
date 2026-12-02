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
