package flow.models.topic

/** Where a post is: the topic [topicId] and the [page] of its comments. */
data class PostLocation(
    val topicId: String,
    val page: Int,
)
