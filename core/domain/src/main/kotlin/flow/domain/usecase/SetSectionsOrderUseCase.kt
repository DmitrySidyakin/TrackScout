package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import javax.inject.Inject

/** Remembers the order of the user's sections they arranged by dragging them. */
class SetSectionsOrderUseCase @Inject constructor(
    private val repository: SectionsRepository,
) {
    suspend operator fun invoke(ids: List<Long>) {
        repository.setOrder(ids)
    }
}
