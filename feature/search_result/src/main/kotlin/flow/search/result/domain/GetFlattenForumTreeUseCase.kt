package flow.search.result.domain

import flow.dispatchers.api.Dispatchers
import flow.domain.usecase.GetForumUseCase
import flow.models.forum.ForumCategory
import flow.search.result.domain.models.ForumTreeItem
import flow.search.result.domain.models.SelectState
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal class GetFlattenForumTreeUseCase @Inject constructor(
    private val getForumUseCase: GetForumUseCase,
    private val dispatchers: Dispatchers,
) {
    /**
     * The forum map as rows, the [expanded] roots and groups opened. With a
     * [query] only forums whose names have it show, with their parents and,
     * for a root or group that matches, what is inside it.
     */
    suspend operator fun invoke(
        expanded: Set<String>,
        selected: Set<String>,
        query: String = "",
    ): List<ForumTreeItem> = withContext(dispatchers.default) {
        val roots = getForumUseCase().children
        val filter = query.trim()
        fun ForumCategory.matches() = filter.isEmpty() || name.contains(filter, ignoreCase = true)
        fun ForumCategory.matchesInside(): Boolean = children.any { it.matches() || it.matchesInside() }
        buildList {
            roots.forEach { root ->
                val rootMatches = root.matches()
                if (!rootMatches && !root.matchesInside()) return@forEach
                add(
                    ForumTreeItem.Root(
                        id = root.id,
                        name = root.name,
                        expandable = root.children.isNotEmpty(),
                        expanded = expanded.contains(root.id),
                        selectable = rootPickIds(root).isNotEmpty(),
                        selectState = rootSelectState(root, selected),
                        hasSelected = rootSelectState(root, selected) != SelectState.Unselected,
                    ),
                )
                if (!expanded.contains(root.id)) return@forEach
                root.children.forEach { group ->
                    val groupMatches = rootMatches || group.matches()
                    if (!groupMatches && !group.matchesInside()) return@forEach
                    add(
                        ForumTreeItem.Group(
                            id = group.id,
                            name = group.name,
                            expandable = group.children.isNotEmpty(),
                            expanded = expanded.contains(group.id),
                            selectState = groupSelectState(group, selected),
                        ),
                    )
                    if (!expanded.contains(group.id)) return@forEach
                    group.children.forEach { category ->
                        if (groupMatches || category.matches()) {
                            add(
                                ForumTreeItem.Category(
                                    id = category.id,
                                    name = category.name,
                                    selectState = if (selected.contains(category.id)) {
                                        SelectState.Selected
                                    } else {
                                        SelectState.Unselected
                                    },
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    /** Ids of roots and groups that hold a forum named with [query], to open them. */
    suspend fun expandedForQuery(query: String): Set<String> = withContext(dispatchers.default) {
        val filter = query.trim()
        if (filter.isEmpty()) return@withContext emptySet()
        fun ForumCategory.matchesInside(): Boolean =
            children.any { it.name.contains(filter, ignoreCase = true) || it.matchesInside() }
        buildSet {
            getForumUseCase().children.forEach { root ->
                if (root.matchesInside()) add(root.id)
                root.children.forEach { group -> if (group.matchesInside()) add(group.id) }
            }
        }
    }

    suspend fun roots(): List<ForumCategory> = getForumUseCase().children
}
