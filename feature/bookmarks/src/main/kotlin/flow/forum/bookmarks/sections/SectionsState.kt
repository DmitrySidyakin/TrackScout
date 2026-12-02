package flow.forum.bookmarks.sections

import flow.models.search.Section

internal data class SectionsState(
    val sections: List<Section>? = null,
    val addDialog: Boolean = false,
    val removeConfirmation: Section? = null,
    val editing: Section? = null,
)
