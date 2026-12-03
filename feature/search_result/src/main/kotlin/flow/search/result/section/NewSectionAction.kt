package flow.search.result.section

import flow.models.forum.Category

internal sealed interface NewSectionAction {
    data object BackClick : NewSectionAction
    data object ExitConfirm : NewSectionAction
    data object ExitDismiss : NewSectionAction
    data object ForumsClick : NewSectionAction
    data object ForumsDismiss : NewSectionAction
    data class ForumsPicked(val categories: List<Category>) : NewSectionAction
    data class RemoveForum(val category: Category) : NewSectionAction
    data object SaveClick : NewSectionAction
    data object ShowResultsClick : NewSectionAction
}
