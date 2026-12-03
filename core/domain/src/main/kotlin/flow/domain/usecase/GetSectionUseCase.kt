package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import flow.models.search.Section
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** A user's section by its id, or null when it has been removed. */
class GetSectionUseCase @Inject constructor(
    private val repository: SectionsRepository,
) {
    suspend operator fun invoke(id: Long): Section? = repository.observeAll().first().find { it.id == id }
}
