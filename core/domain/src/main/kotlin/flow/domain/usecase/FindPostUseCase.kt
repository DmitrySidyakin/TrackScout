package flow.domain.usecase

import flow.data.api.service.TopicService
import flow.dispatchers.api.Dispatchers
import flow.models.topic.PostLocation
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Finds the topic and the page of a post, e.g. for links like `viewtopic.php?p=<postId>`. */
class FindPostUseCase @Inject constructor(
    private val topicService: TopicService,
    private val dispatchers: Dispatchers,
) {
    suspend operator fun invoke(postId: String): PostLocation {
        return withContext(dispatchers.default) {
            val topicPage = topicService.getPostTopicPage(postId)
            PostLocation(
                topicId = topicPage.id,
                page = topicPage.commentsPage.page,
            )
        }
    }
}
