package flow.topic

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import flow.models.search.Filter
import flow.navigation.viewModel
import kotlinx.serialization.Serializable

/** The topic [id] opened at the comments [page], scrolled to the post [postId] if given. */
@Serializable
data class TopicRoute(
    val id: String,
    val page: Int? = null,
    val postId: String? = null,
) : NavKey

/** A link to the post [postId]; replaced by the [TopicRoute] of its topic once it's found. */
@Serializable
data class PostRoute(val postId: String) : NavKey

fun EntryProviderScope<NavKey>.addTopic(
    back: () -> Unit,
    openCategory: (id: String) -> Unit,
    openLogin: () -> Unit,
    openSearch: (filter: Filter) -> Unit,
    replaceWithTopic: (route: TopicRoute) -> Unit,
) {
    entry<TopicRoute> { key ->
        TopicScreen(
            viewModel = viewModel<TopicViewModel, TopicViewModel.Factory> { factory ->
                factory.create(key.id, key.page)
            },
            postId = key.postId,
            back = back,
            openCategory = openCategory,
            openLogin = openLogin,
            openSearch = openSearch,
        )
    }
    entry<PostRoute> { key ->
        PostLinkScreen(
            viewModel = viewModel<PostLinkViewModel, PostLinkViewModel.Factory> { factory ->
                factory.create(key.postId)
            },
            back = back,
            openTopic = { location ->
                replaceWithTopic(TopicRoute(location.topicId, location.page, key.postId))
            },
        )
    }
}
