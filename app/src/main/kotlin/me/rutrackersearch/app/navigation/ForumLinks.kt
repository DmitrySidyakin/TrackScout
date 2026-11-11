package me.rutrackersearch.app.navigation

import android.net.Uri
import androidx.core.net.toUri

/**
 * Turns a link to a forum page into its canonical form `https://rutracker.org/forum/<page>`, or
 * returns null for links to other sites.
 *
 * Posts link to forum pages in many ways: relative (`viewtopic.php?t=1`, `./viewtopic.php?t=1`,
 * `/forum/viewtopic.php?t=1`), without a scheme (`rutracker.org/forum/viewtopic.php?t=1`), via
 * `www.` or a mirror domain (`rutracker.net`, `rutracker.nl`), or over plain http.
 */
internal fun forumUri(link: String): Uri? {
    val text = link.trim().let { text ->
        when {
            text.startsWith("//") -> "https:$text"
            SchemelessForumLink.containsMatchIn(text) -> "https://$text"
            else -> text
        }
    }
    val uri = text.toUri()
    val path = when (uri.scheme?.lowercase()) {
        null -> uri.path
        "http", "https" -> uri.path.takeIf { uri.host?.lowercase()?.removePrefix("www.") in ForumHosts }
        else -> null
    } ?: return null
    val page = path.removePrefix("./").removePrefix("/").removePrefix("forum/")
    if (page.isEmpty() || page.contains('/')) return null
    return Uri.Builder()
        .scheme("https")
        .authority(ForumHost)
        .path("/forum/$page")
        .encodedQuery(uri.encodedQuery)
        .encodedFragment(uri.encodedFragment)
        .build()
}

internal const val ForumHost = "rutracker.org"
private val ForumHosts = setOf(ForumHost, "rutracker.net", "rutracker.nl")
private val SchemelessForumLink = Regex("""^(www\.)?rutracker\.(org|net|nl)(/|$)""", RegexOption.IGNORE_CASE)
