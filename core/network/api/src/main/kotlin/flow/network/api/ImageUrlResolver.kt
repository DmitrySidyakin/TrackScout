package flow.network.api

/** Finds the full-size image behind a link to an image hosting page (fastpic, imgbox, ...). */
interface ImageUrlResolver {
    /**
     * @param thumbnailUrl the thumbnail linking to [pageUrl], used to recognize its full-size
     * version on pages without an `og:image`
     * @return the URL of the full-size image shown on [pageUrl], [pageUrl] itself when it already
     * is an image, or null when no image is found
     */
    suspend fun resolve(pageUrl: String, thumbnailUrl: String): String?
}
