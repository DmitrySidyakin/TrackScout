package flow.ui.platform

import androidx.compose.runtime.staticCompositionLocalOf

interface OpenFileHandler {
    /** [title] and [posterUrl] describe a torrent for apps that show them, like TorrServe. */
    fun openFile(uri: String, title: String? = null, posterUrl: String? = null)
}

val LocalOpenFileHandler = staticCompositionLocalOf<OpenFileHandler> {
    error("no OpenFileHandler provided")
}
