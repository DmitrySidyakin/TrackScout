package flow.models.search

import flow.models.forum.Category
import flow.models.topic.Author

/*
 * The query parameters of the tracker search page, /forum/tracker.php:
 * nm - text, f - comma separated forum ids, pid / pn - author id / name,
 * o - sort, s - order, tm - period.
 */

fun Sort.toQueryParam(): String = when (this) {
    Sort.DATE -> "1"
    Sort.TITLE -> "2"
    Sort.DOWNLOADED -> "4"
    Sort.SEEDS -> "10"
    Sort.LEECHES -> "11"
    Sort.SIZE -> "7"
}

fun Sort.Companion.fromQueryParam(param: String?): Sort = when (param) {
    "1" -> Sort.DATE
    "2" -> Sort.TITLE
    "4" -> Sort.DOWNLOADED
    "10" -> Sort.SEEDS
    "11" -> Sort.LEECHES
    "7" -> Sort.SIZE
    else -> Sort.DATE
}

fun Order.toQueryParam(): String = when (this) {
    Order.ASCENDING -> "1"
    Order.DESCENDING -> "2"
}

fun Order.Companion.fromQueryParam(param: String?): Order = when (param) {
    "1" -> Order.ASCENDING
    "2" -> Order.DESCENDING
    else -> Order.ASCENDING
}

fun Period.toQueryParam(): String = when (this) {
    Period.ALL_TIME -> "-1"
    Period.TODAY -> "1"
    Period.LAST_THREE_DAYS -> "3"
    Period.LAST_WEEK -> "7"
    Period.LAST_TWO_WEEKS -> "14"
    Period.LAST_MONTH -> "32"
}

fun Period.Companion.fromQueryParam(param: String?): Period = when (param) {
    "-1" -> Period.ALL_TIME
    "1" -> Period.TODAY
    "3" -> Period.LAST_THREE_DAYS
    "7" -> Period.LAST_WEEK
    "14" -> Period.LAST_TWO_WEEKS
    "32" -> Period.LAST_MONTH
    else -> Period.ALL_TIME
}

/**
 * Builds a [Filter] from tracker search parameters. Category names are left
 * empty: they are filled in from the forum tree later.
 */
fun Filter.Companion.fromQueryParams(params: Map<String, String>): Filter = Filter(
    query = params["nm"]?.takeIf(String::isNotBlank),
    categories = params["f"]
        ?.split(",")
        ?.map(String::trim)
        ?.filter(String::isNotEmpty)
        ?.takeIf(List<String>::isNotEmpty)
        ?.map { Category(it, "") },
    author = if (params["pid"] != null || params["pn"] != null) {
        Author(id = params["pid"], name = params["pn"].orEmpty())
    } else {
        null
    },
    sort = Sort.fromQueryParam(params["o"]),
    order = Order.fromQueryParam(params["s"]),
    period = Period.fromQueryParam(params["tm"]),
)
