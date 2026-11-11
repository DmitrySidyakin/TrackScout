package flow.topic

import androidx.compose.runtime.staticCompositionLocalOf
import flow.models.topic.Content
import flow.models.topic.ContentColumn
import flow.models.topic.ContentRow
import flow.models.topic.PostContent

/** An image of a post: [src] as shown in the post, [link] to its full-size version if any. */
internal data class PostImage(val src: String, val link: String?)

/** Opens a post image in the in-app viewer. */
internal val LocalOpenPostImage = staticCompositionLocalOf<(PostImage) -> Unit> { {} }

/** The images of a post that open in the viewer, in the order they are shown. */
internal fun Content.viewableImages(): List<PostImage> = when (this) {
    is ContentColumn -> children.flatMap(Content::viewableImages)
    is ContentRow -> children.flatMap(Content::viewableImages)
    is PostContent.Image -> listOf(PostImage(src, link = null))
    is PostContent.Link -> listOfNotNull(viewableImage())
    is PostContent.Align -> content.viewableImages()
    is PostContent.Bold -> content.viewableImages()
    is PostContent.Box -> content.viewableImages()
    is PostContent.Code -> content.viewableImages()
    is PostContent.Color -> content.viewableImages()
    is PostContent.Crossed -> content.viewableImages()
    is PostContent.Italic -> content.viewableImages()
    is PostContent.PostList -> content.viewableImages()
    is PostContent.Quote -> content.viewableImages()
    is PostContent.Size -> content.viewableImages()
    is PostContent.Spoiler -> content.viewableImages()
    is PostContent.Underscore -> content.viewableImages()
    else -> emptyList()
}

/**
 * The image of a link that is just an image linking to its full-size version on an image host,
 * e.g. a screenshot thumbnail. Other image links, like banners of other sites, stay links.
 */
internal fun PostContent.Link.viewableImage(): PostImage? {
    val image = content.singleImage() ?: return null
    return PostImage(image.src, src).takeIf { isImageLink(src) }
}

private fun Content.singleImage(): PostContent.Image? = when (this) {
    is PostContent.Image -> this
    is ContentColumn -> children.singleOrNull()?.singleImage()
    is ContentRow -> children.singleOrNull()?.singleImage()
    else -> null
}

private fun isImageLink(url: String): Boolean {
    val host = url.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
    val path = url.substringAfter("://").substringAfter('/', "").substringBefore('?').lowercase()
    return ImageExtensions.any { path.endsWith(".$it") } ||
        ImageHosts.any { host == it || host.endsWith(".$it") }
}

private val ImageExtensions = listOf("jpg", "jpeg", "png", "gif", "webp", "bmp")

private val ImageHosts = listOf(
    "fastpic.org",
    "fastpic.ru",
    "imgbox.com",
    "imageban.ru",
    "pixhost.to",
    "radikal.ru",
    "radikal.cloud",
    "lostpic.net",
    "imagebam.com",
    "postimg.cc",
    "postimages.org",
    "ibb.co",
    "imgur.com",
    "youpic.su",
    "picshick.com",
    "funkyimg.com",
)
