package flow.network.api

import java.io.IOException

/** rutracker.org answered with its "Информация" box instead of the page, e.g. a refused search query. */
class SiteMessageException(message: String) : IOException(message)
