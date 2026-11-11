package flow.network.domain

import flow.network.api.RuTrackerInnerApi
import flow.network.dto.topic.TopicPageDto
import flow.network.model.Forbidden
import flow.network.model.NotFound

internal class GetTopicPageUseCase(
    private val api: RuTrackerInnerApi,
    private val parseTopicPageUseCase: ParseTopicPageUseCase,
) {
    suspend operator fun invoke(
        token: String,
        id: String,
        page: Int?,
    ): TopicPageDto = parse(api.topic(token, id, page))

    /** The topic page with the post [postId]. */
    suspend fun byPost(
        token: String,
        postId: String,
    ): TopicPageDto = parse(api.post(token, postId))

    private fun parse(html: String): TopicPageDto {
        return when {
            !isTopicExists(html) -> throw NotFound
            isTopicModerated(html) -> throw Forbidden
            isBlockedForRegion(html) -> throw Forbidden
            else -> parseTopicPageUseCase(html)
        }
    }
}
