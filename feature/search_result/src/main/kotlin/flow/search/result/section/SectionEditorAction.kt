package flow.search.result.section

import flow.models.forum.Category

internal sealed interface SectionEditorAction {
    data object BackClick : SectionEditorAction
    data object ExitConfirm : SectionEditorAction
    data object ExitDismiss : SectionEditorAction
    data object ForumsClick : SectionEditorAction
    data object ForumsDismiss : SectionEditorAction
    data class ForumsPicked(val categories: List<Category>) : SectionEditorAction
    data class RemoveForum(val category: Category) : SectionEditorAction
    data object SaveClick : SectionEditorAction
    data object ShowResultsClick : SectionEditorAction
}
