package flow.domain.usecase

import flow.data.api.repository.FavoriteSearchRepository
import flow.data.api.repository.SearchHistoryRepository
import flow.dispatchers.api.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Removes the recent searches; the pinned ones stay. */
class ClearSearchHistoryUseCase @Inject constructor(
    private val searchHistoryRepository: SearchHistoryRepository,
    private val favoriteSearchRepository: FavoriteSearchRepository,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke() {
        withContext(dispatchers.default) {
            val pinned = favoriteSearchRepository.observeAll().first().toSet()
            searchHistoryRepository.observeAll().first()
                .filterNot { it.id in pinned }
                .forEach { searchHistoryRepository.remove(it.id) }
        }
    }
}
