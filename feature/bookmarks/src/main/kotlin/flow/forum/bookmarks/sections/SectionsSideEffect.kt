package flow.forum.bookmarks.sections

import flow.models.search.Filter

internal sealed interface SectionsSideEffect {
    data class OpenSearch(val filter: Filter, val sectionId: Long) : SectionsSideEffect
    data class OpenEditor(val sectionId: Long) : SectionsSideEffect
    data object OpenNewSection : SectionsSideEffect
}
