package flow.domain.usecase

import flow.models.search.Filter
import flow.models.search.fromQueryParams
import java.net.URLDecoder
import javax.inject.Inject

/**
 * Turns a tracker search link into a [Filter]: a full link
 * (https://rutracker.org/forum/tracker.php?f=2199,313&nm=франция), a relative
 * one as other clients store it (/forum/tracker.php?f=...), or a bare query
 * string (f=...&nm=...). Returns null when the text has neither sections nor
 * a query to search for.
 */
class ParseSearchLinkUseCase @Inject constructor() {
    operator fun invoke(link: String): Filter? {
        val text = link.trim()
        val queryString = when {
            '?' in text -> text.substringAfter('?')
            '=' in text -> text
            else -> return null
        }.substringBefore('#')
        val params = queryString.split('&')
            .mapNotNull { pair ->
                val name = pair.substringBefore('=', missingDelimiterValue = "").trim()
                if (name.isEmpty()) return@mapNotNull null
                name to decode(pair.substringAfter('='))
            }
            .toMap()
        val filter = Filter.fromQueryParams(params)
        return filter.takeIf { it.query != null || !it.categories.isNullOrEmpty() }
    }

    private fun decode(value: String): String = runCatching {
        URLDecoder.decode(value, Charsets.UTF_8.name())
    }.getOrDefault(value)
}
