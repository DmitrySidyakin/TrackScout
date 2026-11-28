package flow.ui.platform

import androidx.compose.runtime.staticCompositionLocalOf

interface OpenLinkHandler {
    /** [title] and [posterUrl] describe a magnet link's torrent for apps that show them, like TorrServe. */
    fun openLink(link: String, title: String? = null, posterUrl: String? = null)

    companion object {
        object Stub : OpenLinkHandler {
            override fun openLink(link: String, title: String?, posterUrl: String?) = Unit
        }
    }
}

val LocalOpenLinkHandler = staticCompositionLocalOf<OpenLinkHandler> {
    error("no OpenLinkHandler provided")
}
