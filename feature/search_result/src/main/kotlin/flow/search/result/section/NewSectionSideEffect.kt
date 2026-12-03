package flow.search.result.section

import flow.models.search.Filter

internal sealed interface NewSectionSideEffect {
    data object Back : NewSectionSideEffect
    data class OpenSearchResult(val filter: Filter) : NewSectionSideEffect
    data object ShowSaveError : NewSectionSideEffect
}
