package flow.domain.usecase

import flow.data.api.repository.SettingsRepository
import javax.inject.Inject

/** Remembers the order of the forum's root categories the user arranged by dragging them. */
class SetForumOrderUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(ids: List<String>) {
        settingsRepository.setForumOrder(ids)
    }
}
