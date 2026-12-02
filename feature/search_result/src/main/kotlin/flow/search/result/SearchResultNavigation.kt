package flow.search.result

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.Order
import flow.models.search.Period
import flow.models.search.Sort
import flow.models.search.fromQueryParam
import flow.models.search.toQueryParam
import flow.models.topic.Author
import flow.navigation.viewModel
import kotlinx.serialization.Serializable

@Serializable
data class SearchResultRoute(
    val query: String? = null,
    val categoryIds: String? = null,
    val authorId: String? = null,
    val authorName: String? = null,
    val sort: String? = null,
    val order: String? = null,
    val period: String? = null,
) : NavKey {
    constructor(filter: Filter) : this(
        query = filter.query?.takeIf(String::isNotBlank),
        categoryIds = filter.categories?.takeIf(List<Category>::isNotEmpty)
            ?.joinToString(separator = ",", transform = Category::id),
        authorId = filter.author?.id,
        authorName = filter.author?.name,
        sort = filter.sort.toQueryParam(),
        order = filter.order.toQueryParam(),
        period = filter.period.toQueryParam(),
    )

    internal fun toFilter(): Filter = Filter(
        query = query,
        categories = categoryIds?.split(",")?.map { Category(it, "") },
        author = if (authorId != null || authorName != null) {
            Author(id = authorId, name = authorName.orEmpty())
        } else {
            null
        },
        sort = Sort.fromQueryParam(sort),
        order = Order.fromQueryParam(order),
        period = Period.fromQueryParam(period),
    )
}

fun EntryProviderScope<NavKey>.addSearchResult(
    back: () -> Unit,
    openSearchInput: (filter: Filter) -> Unit,
    openSearchResult: (filter: Filter) -> Unit,
    openTopic: (id: String) -> Unit,
) {
    entry<SearchResultRoute> { key ->
        SearchResultScreen(
            viewModel = viewModel<SearchResultViewModel, SearchResultViewModel.Factory> { factory ->
                factory.create(key.toFilter())
            },
            back = back,
            openSearchInput = openSearchInput,
            openSearchResult = openSearchResult,
            openTopic = openTopic,
        )
    }
}
