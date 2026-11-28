package flow.forum

import flow.models.forum.ForumCategory

internal sealed interface ForumAction {
    data class CategoryClick(val category: ForumCategory) : ForumAction
    data class ExpandClick(val expandable: Expandable<ForumCategory>) : ForumAction
    data object RetryClick : ForumAction

    /** A long press picked up a root category to drag it. */
    data object DragStarted : ForumAction

    /** The dragged root category [fromId] passed over the one with [toId]. */
    data class Move(val fromId: String, val toId: String) : ForumAction

    /** The dragged root category was dropped. */
    data object DragStopped : ForumAction
}
