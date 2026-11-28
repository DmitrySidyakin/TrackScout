package flow.domain.usecase

import flow.data.api.repository.ForumRepository
import flow.data.api.repository.SettingsRepository
import flow.dispatchers.api.Dispatchers
import flow.models.forum.Forum
import flow.models.forum.ForumCategory
import kotlinx.coroutines.withContext
import javax.inject.Inject

class GetForumUseCase @Inject constructor(
    private val ensureForumLoadUseCase: EnsureForumLoadUseCase,
    private val forumRepository: ForumRepository,
    private val settingsRepository: SettingsRepository,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke(): Forum {
        return withContext(dispatchers.default) {
            ensureForumLoadUseCase()
            val forum = forumRepository.getForum()
            forum.copy(children = forum.children.inOrder(settingsRepository.getForumOrder()))
        }
    }
}

/**
 * Root categories in the order the user arranged them. Ones missing from [order], e.g. added
 * on the site since, keep their place relative to each other after the arranged ones.
 */
internal fun List<ForumCategory>.inOrder(order: List<String>): List<ForumCategory> {
    if (order.isEmpty()) return this
    val position = order.withIndex().associate { (index, id) -> id to index }
    return sortedBy { position[it.id] ?: Int.MAX_VALUE }
}
