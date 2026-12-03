package flow.domain.usecase

import flow.common.runSuspendCatching
import flow.dispatchers.api.Dispatchers
import flow.models.search.Filter
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Fills in the names of a filter's forum sections, which links and routes
 * carry as bare ids. A section missing from the forum map, e.g. from an old
 * link, or a map that cannot be loaded keeps its id without a name instead of
 * failing the search or the save it is part of.
 */
class EnrichFilterUseCase @Inject constructor(
    private val getCategoryUseCase: GetCategoryUseCase,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke(filter: Filter): Filter {
        return withContext(dispatchers.default) {
            filter.copy(
                categories = filter.categories?.map { category ->
                    if (category.name.isNotBlank()) {
                        category
                    } else {
                        runSuspendCatching { getCategoryUseCase(category.id) }.getOrDefault(category)
                    }
                },
            )
        }
    }
}
