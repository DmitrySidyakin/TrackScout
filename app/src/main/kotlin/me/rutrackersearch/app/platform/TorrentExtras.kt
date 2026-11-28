package me.rutrackersearch.app.platform

import android.content.Intent

/**
 * Adds a torrent's title and poster to an intent that opens it. TorrServe shows them in its
 * torrent list (extras "title" and "poster", as NUM and Lampa send); other apps ignore them.
 */
internal fun Intent.putTorrentExtras(title: String?, posterUrl: String?): Intent = apply {
    title?.takeIf(String::isNotBlank)?.let { putExtra("title", it) }
    posterUrl?.takeIf(String::isNotBlank)?.let { putExtra("poster", it) }
}
