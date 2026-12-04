package flow.search.result.section

import flow.models.forum.Category
import flow.models.forum.ForumCategory
import flow.search.result.domain.PickedForums
import flow.search.result.domain.pickedForums

internal data class SectionEditorState(
    /** Set when an existing section is edited rather than a new one made. */
    val sectionId: Long? = null,
    val loading: Boolean = false,
    val categories: List<Category> = emptyList(),
    val forumPicker: Boolean = false,
    val exitDialog: Boolean = false,
    /** The forum map's roots, to show a root or group picked whole as one chip. */
    val forumMap: List<ForumCategory> = emptyList(),
)

internal val SectionEditorState.isEditing: Boolean get() = sectionId != null

internal val SectionEditorState.pickedForums: List<PickedForums>
    get() = pickedForums(
        roots = forumMap,
        selected = categories.map(Category::id),
        names = categories.associate { it.id to it.name },
    )
