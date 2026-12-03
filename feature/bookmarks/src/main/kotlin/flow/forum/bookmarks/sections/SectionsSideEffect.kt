package flow.forum.bookmarks.sections

import flow.models.search.Filter

internal sealed interface SectionsSideEffect {
    data class OpenSearch(val filter: Filter) : SectionsSideEffect
    data object OpenNewSection : SectionsSideEffect
}
