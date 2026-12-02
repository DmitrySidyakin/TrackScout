package flow.domain.usecase

import flow.data.api.repository.SectionsRepository
import javax.inject.Inject

/** Renames a user's section and changes its query; its forum sections and sort stay. */
class UpdateSectionUseCase @Inject constructor(
    private val repository: SectionsRepository,
) {
    suspend operator fun invoke(id: Long, title: String, query: String?) =
        repository.update(id, title.trim(), query?.takeIf(String::isNotBlank))
}
