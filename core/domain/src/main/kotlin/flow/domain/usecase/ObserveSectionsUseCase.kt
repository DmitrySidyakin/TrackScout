package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import flow.models.search.Section
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

class ObserveSectionsUseCase @Inject constructor(
    private val repository: SectionsRepository,
) {
    operator fun invoke(): Flow<List<Section>> = repository.observeAll().distinctUntilChanged()
}
