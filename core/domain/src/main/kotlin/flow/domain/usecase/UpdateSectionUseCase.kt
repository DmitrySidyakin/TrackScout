package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import flow.dispatchers.api.Dispatchers
import flow.models.search.Filter
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Renames a user's section and changes what it searches for; its place in the list stays. */
class UpdateSectionUseCase @Inject constructor(
    private val enrichFilterUseCase: EnrichFilterUseCase,
    private val repository: SectionsRepository,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke(id: Long, title: String, filter: Filter) {
        withContext(dispatchers.default) {
            val enriched = enrichFilterUseCase(filter)
            repository.update(id, title.trim(), enriched.copy(query = enriched.query?.takeIf(String::isNotBlank)))
        }
    }
}
