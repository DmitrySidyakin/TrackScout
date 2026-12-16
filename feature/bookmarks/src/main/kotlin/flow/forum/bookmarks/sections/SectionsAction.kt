package flow.forum.bookmarks.sections

import flow.models.search.Section

internal sealed interface SectionsAction {
    data class SectionClick(val section: Section) : SectionsAction
    data class RemoveClick(val section: Section) : SectionsAction
    data class EditClick(val section: Section) : SectionsAction
    /** Puts the section [fromId] where [toId] is, while it is being dragged. */
    data class Move(val fromId: Long, val toId: Long) : SectionsAction
    /** Saves the order the sections were moved into. */
    data object MoveFinished : SectionsAction
    data class AddByLink(val title: String, val link: String) : SectionsAction
    data object NewClick : SectionsAction
    data object AddClick : SectionsAction
    data object DismissDialog : SectionsAction
    data object ConfirmRemove : SectionsAction
}
