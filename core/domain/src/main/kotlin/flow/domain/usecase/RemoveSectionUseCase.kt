package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import javax.inject.Inject

class RemoveSectionUseCase @Inject constructor(
    private val repository: SectionsRepository,
) {
    suspend operator fun invoke(id: Long) = repository.remove(id)
}
