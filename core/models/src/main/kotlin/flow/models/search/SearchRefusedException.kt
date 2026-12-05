package flow.models.search

import java.io.IOException

/** The tracker refused the search and said why in [message], in its own words. */
class SearchRefusedException(override val message: String) : IOException(message)
