package flow.search.result

import flow.domain.model.LoadStates
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.topic.TopicModel
import flow.models.topic.Torrent

internal data class SearchPageState(
    val filter: Filter,
    val appBarExpanded: Boolean = false,
    val saveSectionDialog: Boolean = false,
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

/** A name to offer for the search saved as a section: its text, else its forum sections. */
internal val SearchPageState.defaultSectionTitle: String
    get() = filter.query?.takeIf(String::isNotBlank)
        ?: filter.categories?.map(Category::name)?.filter(String::isNotBlank)?.joinToString(", ")
        ?: ""
