package me.rutrackersearch.app.platform

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import flow.logger.api.LoggerFactory
import flow.ui.platform.OpenLinkHandler
import me.rutrackersearch.app.navigation.forumUri
import me.rutrackersearch.app.navigation.resolveDeepLink

class OpenLinkHandlerImpl(
    private val context: Context,
    loggerFactory: LoggerFactory,
) : OpenLinkHandler {
    private val logger = loggerFactory.get("OpenLinkHandlerImpl")

    override fun openLink(link: String, title: String?, posterUrl: String?) {
        runCatching {
            logger.d { "Open link=$link" }
            val forumUri = forumUri(link)
            if (forumUri != null && resolveDeepLink(forumUri) != null) {
                val intent = Intent(Intent.ACTION_VIEW, forumUri).apply {
                    setPackage(context.packageName)
                }
                context.startActivity(intent)
            } else {
                val uri = forumUri ?: link.toUri()
                val viewIntent = Intent(Intent.ACTION_VIEW, uri).putTorrentExtras(title, posterUrl)
                val intent = Intent.createChooser(viewIntent, null)
                context.startActivity(intent)
            }
        }.onFailure { error ->
            logger.e(error) { "Error open link=$link" }
        }
    }
}
