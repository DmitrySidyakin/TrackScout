package flow.network.impl

import flow.dispatchers.api.Dispatchers
import flow.network.api.ImageUrlResolver
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject

/**
 * Takes the full-size image from the page's `og:image`. Some hosts (e.g. imageban) have none,
 * so otherwise the page's image with the thumbnail's file name is taken, e.g.
 * `.../out/2026/09/03/<hash>.png` for the thumbnail `.../thumbs/2026.09.03/<hash>.png`.
 */
internal class ImageUrlResolverImpl @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val dispatchers: Dispatchers,
) : ImageUrlResolver {

    override suspend fun resolve(
        pageUrl: String,
        thumbnailUrl: String,
    ): String? = withContext(dispatchers.io) {
        runCatching {
            val request = Request.Builder().url(pageUrl).build()
            okHttpClient.newCall(request).execute().use { response ->
                when {
                    !response.isSuccessful -> null
                    response.header("Content-Type").orEmpty().startsWith("image/") -> pageUrl
                    else -> {
                        val html = response.peekBody(MaxPageBytes).string()
                        findFullImage(html, response.request.url, thumbnailUrl)
                    }
                }
            }
        }.getOrNull()
    }

    private fun findFullImage(html: String, pageUrl: HttpUrl, thumbnailUrl: String): String? {
        val metaImage = MetaImageRegexes
            .firstNotNullOfOrNull { regex -> regex.find(html)?.groupValues?.get(1) }
            ?.let { src -> pageUrl.resolve(src)?.toString() }
            ?.takeUnless { it == thumbnailUrl }
        val thumbnailName = thumbnailUrl.fileName() ?: return metaImage
        val namesakeImage = ImageUrlRegex.findAll(html)
            .map { it.value }
            .filter { url -> url != thumbnailUrl && url.fileName() == thumbnailName }
            .firstOrNull { url -> ThumbnailPathMarkers.none { url.contains(it, true) } }
        return metaImage ?: namesakeImage
    }

    // File name without the extension, which may differ between a thumbnail and its image.
    private fun String.fileName(): String? {
        return substringBefore('?').substringAfterLast('/').substringBeforeLast('.')
            .takeIf(String::isNotBlank)
    }

    private companion object {
        const val MaxPageBytes = 512L * 1024
        val MetaImageRegexes = listOf(
            """<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""",
            """<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']""",
            """<link[^>]+rel=["']image_src["'][^>]+href=["']([^"']+)["']""",
        ).map { Regex(it, RegexOption.IGNORE_CASE) }
        val ImageUrlRegex = Regex(
            """https?://[^\s"'<>()\[\]]+?\.(?:jpe?g|png|gif|webp|bmp)""",
            RegexOption.IGNORE_CASE,
        )
        val ThumbnailPathMarkers = listOf("/thumb", "/preview", "/small", "/mini")
    }
}
