package flow.search.result.domain

import flow.models.forum.ForumCategory
import flow.models.forum.isServiceForum
import flow.search.result.domain.models.SelectState

/*
 * Picking on the forum map. The tree has three levels: roots (the map's headings,
 * not forums of their own), groups and the groups' subforums. Picking a root or a
 * group means its releases, so request, chat and rules sections stay out unless
 * picked one by one. A group's own id is picked exactly when all its release
 * subforums are, so a group with one of them taken out shows as picked in part.
 */

private fun ForumCategory.releaseChildren(): List<ForumCategory> = children.filterNot { isServiceForum(it.name) }

/** What picking [group] adds: the group and its release subforums. */
internal fun groupPickIds(group: ForumCategory): Set<String> =
    buildSet {
        add(group.id)
        group.releaseChildren().forEach { add(it.id) }
    }

/**
 * What picking [root] adds: its release groups with their release subforums.
 * A heading of the site's own talk, e.g. "Вопросы по форуму и трекеру", has none.
 */
internal fun rootPickIds(root: ForumCategory): Set<String> =
    if (isServiceForum(root.name)) emptySet() else root.releaseChildren().flatMapTo(mutableSetOf(), ::groupPickIds)

private fun ForumCategory.allIds(): Set<String> = buildSet {
    add(id)
    children.forEach { addAll(it.allIds()) }
}

private fun ForumCategory.hasPicked(selected: Set<String>): Boolean =
    selected.contains(id) || children.any { it.hasPicked(selected) }

internal fun groupSelectState(group: ForumCategory, selected: Set<String>): SelectState = when {
    selected.containsAll(groupPickIds(group)) -> SelectState.Selected
    group.hasPicked(selected) -> SelectState.PartSelected
    else -> SelectState.Unselected
}

internal fun rootSelectState(root: ForumCategory, selected: Set<String>): SelectState {
    val pick = rootPickIds(root)
    return when {
        pick.isNotEmpty() && selected.containsAll(pick) -> SelectState.Selected
        root.children.any { it.hasPicked(selected) } -> SelectState.PartSelected
        else -> SelectState.Unselected
    }
}

/**
 * [selected] after a press on the checkbox of the forum [id]: a fully picked root
 * or group is cleared, anything else is picked whole; a subforum is toggled.
 */
internal fun toggleForum(roots: List<ForumCategory>, selected: Set<String>, id: String): Set<String> {
    val result = selected.toMutableSet()
    for (root in roots) {
        if (root.id == id) {
            if (rootSelectState(root, selected) == SelectState.Selected) {
                result.removeAll(root.allIds())
            } else {
                result.addAll(rootPickIds(root))
            }
            return result
        }
        for (group in root.children) {
            if (group.id == id) {
                if (groupSelectState(group, selected) == SelectState.Selected) {
                    result.removeAll(group.allIds())
                } else {
                    result.addAll(groupPickIds(group))
                }
                return result
            }
            if (group.children.any { it.id == id }) {
                if (!result.remove(id)) result.add(id)
                val releases = group.releaseChildren().map(ForumCategory::id)
                if (releases.isNotEmpty() && result.containsAll(releases)) {
                    result.add(group.id)
                } else {
                    result.remove(group.id)
                }
                return result
            }
        }
    }
    // Not on the map, e.g. a section taken from search results since removed.
    if (!result.remove(id)) result.add(id)
    return result
}

/** Ids of roots and groups to open so that every pick in [selected] shows. */
internal fun expandedForPicks(roots: List<ForumCategory>, selected: Set<String>): Set<String> = buildSet {
    roots.forEach { root ->
        if (root.hasPicked(selected)) add(root.id)
        root.children.forEach { group ->
            // A group picked whole needs no opening: its checkbox says it all.
            if (groupSelectState(group, selected) == SelectState.PartSelected && group.children.isNotEmpty()) {
                add(group.id)
            }
        }
    }
}

/** A chip for picked forums: a whole root or group in one, or a single forum. */
internal data class PickedForums(
    val name: String,
    val whole: Boolean,
    val ids: Set<String>,
)

/**
 * [selected] put together for showing: a root or group picked whole is one chip,
 * so picking a large group does not bury the form under its subforums. Forums
 * not on the map keep [names] given with the picks.
 */
internal fun pickedForums(
    roots: List<ForumCategory>,
    selected: List<String>,
    names: Map<String, String>,
): List<PickedForums> {
    val left = selected.toMutableSet()
    val wholes = mutableListOf<PickedForums>()
    roots.forEach { root ->
        if (rootSelectState(root, left) == SelectState.Selected) {
            val ids = root.allIds().intersect(left)
            wholes += PickedForums(root.name, whole = true, ids = ids)
            left.removeAll(ids)
        }
    }
    roots.forEach { root ->
        root.children.forEach { group ->
            if (group.children.isNotEmpty() && groupSelectState(group, left) == SelectState.Selected) {
                val ids = group.allIds().intersect(left)
                wholes += PickedForums(group.name, whole = true, ids = ids)
                left.removeAll(ids)
            }
        }
    }
    // In the order they were picked, a whole one where its first forum was.
    val firstIndex = selected.withIndex().associate { (index, id) -> id to index }
    val mapNames = buildMap { roots.forEach { root -> root.forEachForum { put(it.id, it.name) } } }
    val singles = left.map { id ->
        val name = names[id].orEmpty().ifBlank { mapNames[id].orEmpty() }.ifBlank { id }
        PickedForums(name, whole = false, ids = setOf(id))
    }
    return (wholes + singles).sortedBy { chip -> chip.ids.minOf { firstIndex[it] ?: Int.MAX_VALUE } }
}

private fun ForumCategory.forEachForum(action: (ForumCategory) -> Unit) {
    action(this)
    children.forEach { it.forEachForum(action) }
}
