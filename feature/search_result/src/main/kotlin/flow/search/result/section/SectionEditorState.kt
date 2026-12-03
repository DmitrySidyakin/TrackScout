package flow.search.result.section

import flow.models.forum.Category

internal data class SectionEditorState(
    /** Set when an existing section is edited rather than a new one made. */
    val sectionId: Long? = null,
    val loading: Boolean = false,
    val categories: List<Category> = emptyList(),
    val forumPicker: Boolean = false,
    val exitDialog: Boolean = false,
)

internal val SectionEditorState.isEditing: Boolean get() = sectionId != null
