package flow.forum.bookmarks.sections

import flow.models.search.QueryParts
import flow.models.search.Section

internal sealed interface SectionsAction {
    data class SectionClick(val section: Section) : SectionsAction
    data class RemoveClick(val section: Section) : SectionsAction
    data class EditClick(val section: Section) : SectionsAction
    data class SaveEdit(val title: String, val parts: QueryParts) : SectionsAction
    data class AddByLink(val title: String, val link: String) : SectionsAction
    data object NewClick : SectionsAction
    data object AddClick : SectionsAction
    data object DismissDialog : SectionsAction
    data object ConfirmRemove : SectionsAction
}
