package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import flow.dispatchers.api.Dispatchers
import flow.models.search.Filter
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AddSectionUseCase @Inject constructor(
    private val enrichFilterUseCase: EnrichFilterUseCase,
    private val repository: SectionsRepository,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke(title: String, filter: Filter) {
        withContext(dispatchers.default) {
            repository.add(title.trim(), enrichFilterUseCase(filter))
        }
    }
}
