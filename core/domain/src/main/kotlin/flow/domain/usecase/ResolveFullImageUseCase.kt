package flow.domain.usecase

import flow.network.api.ImageUrlResolver
import javax.inject.Inject

/**
 * Finds the full-size version of a post image.
 *
 * Screenshots are posted as thumbnails ([src]) linking to an image hosting page ([link]); the
 * full-size image is taken from that page. Falls back to [src] when it can't be found.
 */
class ResolveFullImageUseCase @Inject constructor(
    private val imageUrlResolver: ImageUrlResolver,
) {
    suspend operator fun invoke(src: String, link: String?): String {
        return link?.let { imageUrlResolver.resolve(pageUrl = it, thumbnailUrl = src) } ?: src
    }
}
