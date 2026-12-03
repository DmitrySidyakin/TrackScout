package flow.search.result.section

import flow.models.forum.Category

internal data class NewSectionState(
    val categories: List<Category> = emptyList(),
    val forumPicker: Boolean = false,
    val exitDialog: Boolean = false,
)
