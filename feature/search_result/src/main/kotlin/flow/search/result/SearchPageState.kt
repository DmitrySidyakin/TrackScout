package flow.search.result

import flow.domain.model.LoadStates
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.Section
import flow.models.search.isSameSearch
import flow.models.topic.TopicModel
import flow.models.topic.Torrent
import flow.ui.component.sectionTitle

internal data class SearchPageState(
    val filter: Filter,
    val appBarExpanded: Boolean = false,
    val saveSectionDialog: Boolean = false,
    val updateSectionDialog: Boolean = false,
    /** The user's section this search was opened from, if any. */
    val openedSectionId: Long? = null,
    val sections: List<Section> = emptyList(),
    val refineDialog: Boolean = false,
    val searchContent: SearchResultContent = SearchResultContent.Initial,
    val loadStates: LoadStates = LoadStates.Idle,
)

internal sealed interface SearchResultContent {
    data object Initial : SearchResultContent
    data object Empty : SearchResultContent
    data class Content(
        val torrents: List<TopicModel<Torrent>>,
        val categories: List<Category>,
    ) : SearchResultContent
}

internal val SearchPageState.categories
    get() = when (searchContent) {
        is SearchResultContent.Content -> searchContent.categories
        is SearchResultContent.Empty -> emptyList()
        is SearchResultContent.Initial -> emptyList()
    }

/** A saved section that searches for exactly this, so saving again would make a copy. */
internal val SearchPageState.savedSection: Section?
    get() = sections.firstOrNull { it.filter.isSameSearch(filter) }

/** The section the search was opened from, while it still exists; its filters may have changed since. */
internal val SearchPageState.openedSection: Section?
    get() = openedSectionId?.let { id -> sections.firstOrNull { it.id == id } }

/** A name to offer for the search saved as a section: what it looks for, else its forum sections. */
internal val SearchPageState.defaultSectionTitle: String
    get() = filter.sectionTitle()
