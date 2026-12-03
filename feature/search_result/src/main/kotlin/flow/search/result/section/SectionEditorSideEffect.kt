package flow.search.result.section

import flow.models.search.Filter

internal sealed interface SectionEditorSideEffect {
    data object Back : SectionEditorSideEffect
    data class OpenSearchResult(val filter: Filter) : SectionEditorSideEffect
    data object ShowSaveError : SectionEditorSideEffect
}
