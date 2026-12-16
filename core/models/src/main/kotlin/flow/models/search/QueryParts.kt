package flow.models.search

/**
 * A tracker query taken apart into what a release title says about a film:
 * "Title / Original (Director) [1962, Франция, Италия, драма, BDRip 1080p]".
 *
 * The tracker has no year, country or genre filters, but its text search
 * covers the title, and understands: space - AND, `|` - OR (binding tighter
 * than AND, so `франция 1962|1963` is France in 1962 or 1963), `*` - a word's
 * ending, `-` - a word the title must not have. So each part becomes one
 * AND-ed group of alternatives, and each excluded country a `-` word. The
 * tracker refuses a query with more than [MAX_WILDCARDS] `*`, so decades
 * beyond those are spelled out year by year (see [limitWildcards]).
 */
data class QueryParts(
    val words: String = "",
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val countries: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    /** Countries a release must not name, e.g. to drop co-productions with them. */
    val excludedCountries: List<String> = emptyList(),
) {
    val hasRefinements: Boolean
        get() = yearFrom != null || yearTo != null || countries.isNotEmpty() || genres.isNotEmpty() ||
            excludedCountries.isNotEmpty()

    /** The query for the tracker, or null when there is nothing to search for. */
    fun toQuery(): String? = listOfNotNull(
        words.trim().takeIf(String::isNotEmpty),
        countries.alternatives(),
        genres.alternatives(),
        years()?.joinToString("|"),
        excludedCountries.exclusions(),
    ).takeIf(List<String>::isNotEmpty)?.joinToString(" ")?.let(::limitWildcards)

    /** Whether the query keeps to the tracker's [MAX_WILDCARDS] `*` (only [words] can break it). */
    val fitsWildcardLimit: Boolean
        get() = toQuery().orEmpty().count { it == '*' } <= MAX_WILDCARDS

    /**
     * The tracker cuts a longer query off, and with it the last group: it
     * keeps about 130 characters, counting the spaces it puts around `|`.
     */
    val fitsTrackerLimit: Boolean
        get() = toQuery().orEmpty().let { it.length + 2 * it.count { c -> c == '|' } } <= TRACKER_QUERY_LIMIT

    /** Years as few tokens as possible: whole decades as `197*`, the rest one by one. */
    private fun years(): List<String>? {
        val from = yearFrom ?: yearTo ?: return null
        val to = yearTo ?: yearFrom ?: return null
        val range = minOf(from, to)..maxOf(from, to)
        val tokens = mutableListOf<String>()
        var year = range.first
        while (year <= range.last) {
            if (year % 10 == 0 && year + 9 <= range.last) {
                tokens += "${year / 10}*"
                year += 10
            } else {
                tokens += year.toString()
                year++
            }
        }
        return tokens
    }

    companion object {
        const val TRACKER_QUERY_LIMIT = 130

        /** The tracker answers a query with more `*` with an error, not results. */
        const val MAX_WILDCARDS = 2

        /**
         * Keeps [query] to [MAX_WILDCARDS] `*` by spelling out decade masks
         * (`198*`) as their years (`1980|…|1989`), the last ones first. Each
         * mask is an alternative or a group of its own, so its years find the
         * same releases. Other masks stay; a query still over the limit gets
         * the tracker's own error.
         */
        fun limitWildcards(query: String): String {
            var excess = query.count { it == '*' } - MAX_WILDCARDS
            if (excess <= 0) return query
            val masks = DECADE_MASK.findAll(query).toList().reversed()
            var result = query
            for (mask in masks) {
                if (excess <= 0) break
                val decade = mask.groupValues[1].toInt() * 10
                val years = (decade..decade + 9).joinToString("|")
                result = result.replaceRange(mask.range, years)
                excess--
            }
            return result
        }

        /**
         * Takes a query apart: the first group of years, of known countries and
         * of known genres become those parts, every `-` known country an
         * excluded one; everything else stays in [words].
         */
        fun parse(query: String?): QueryParts {
            if (query.isNullOrBlank()) return QueryParts()
            // The site shows OR with spaces around it: "1962 | 1963".
            val groups = query.trim().replace(Regex("""\s*\|\s*"""), "|").split(Regex("""\s+"""))
            var parts = QueryParts()
            val words = mutableListOf<String>()
            val excluded = mutableListOf<String>()
            for (group in groups) {
                val exclusion = group.removePrefix("-").takeIf { group.startsWith('-') }
                if (exclusion != null && isCountry(exclusion)) {
                    excluded += exclusion
                    continue
                }
                val alternatives = group.split('|').filter(String::isNotEmpty)
                val years = alternatives.yearRange()
                parts = when {
                    alternatives.isEmpty() -> parts
                    years != null && parts.yearFrom == null ->
                        parts.copy(yearFrom = years.first, yearTo = years.last)
                    alternatives.all(::isCountry) && parts.countries.isEmpty() ->
                        parts.copy(countries = alternatives)
                    alternatives.all(::isGenre) && parts.genres.isEmpty() ->
                        parts.copy(genres = alternatives.map(String::lowercase))
                    else -> parts.also { words += group }
                }
            }
            return parts.copy(words = words.joinToString(" "), excludedCountries = excluded)
        }

        private fun List<String>.yearRange(): IntRange? {
            val ranges = map { token ->
                YEAR.matchEntire(token)?.let { it.value.toInt()..it.value.toInt() }
                    ?: DECADE.matchEntire(token)?.let { val d = it.groupValues[1].toInt() * 10; d..d + 9 }
                    ?: return null
            }
            if (ranges.isEmpty()) return null
            return ranges.minOf(IntRange::first)..ranges.maxOf(IntRange::last)
        }

        private fun isCountry(word: String) = word.lowercase() in COUNTRIES
        private fun isGenre(word: String) = word.lowercase() in GENRE_SET

        private val YEAR = Regex("""(1[89]\d\d|20\d\d)""")
        private val DECADE = Regex("""(18\d|19\d|20\d)\*""")

        /** A decade mask standing as a whole word: between spaces, `|` or commas. */
        private val DECADE_MASK = Regex("""(?<![^\s|,])(18\d|19\d|20\d)\*(?![^\s|,])""")

        /** Countries as release titles name them, the most common first. */
        val COUNTRY_NAMES: List<String> = listOf(
            "США", "Великобритания", "Франция", "Италия", "Германия", "ФРГ", "ГДР", "Испания",
            "Португалия", "СССР", "Россия", "Украина", "Беларусь", "Казахстан", "Грузия", "Армения",
            "Япония", "Китай", "Гонконг", "Тайвань", "Корея", "Индия", "Таиланд", "Иран", "Турция",
            "Израиль", "Египет", "Канада", "Мексика", "Бразилия", "Аргентина", "Австралия",
            "Швеция", "Дания", "Норвегия", "Финляндия", "Исландия", "Польша", "Чехословакия",
            "Чехия", "Словакия", "Венгрия", "Румыния", "Болгария", "Югославия", "Сербия", "Хорватия",
            "Греция", "Бельгия", "Нидерланды", "Швейцария", "Австрия", "Ирландия", "Люксембург",
        )
        private val COUNTRIES = COUNTRY_NAMES.map(String::lowercase).toSet()

        /** Genres as release titles name them, the most common first. */
        val GENRES: List<String> = listOf(
            "драма", "комедия", "мелодрама", "триллер", "боевик", "детектив", "криминал",
            "ужасы", "фантастика", "фэнтези", "приключения", "мистика", "военный", "история",
            "биография", "вестерн", "семейный", "мюзикл", "музыка", "нуар", "трагикомедия",
            "экранизация", "сказка", "детский", "мультфильм", "анимация", "документальный",
            "спорт", "катастрофа", "пародия", "исторический", "эротика",
        )
        private val GENRE_SET = GENRES.toSet()

        private fun List<String>.alternatives(): String? =
            map(String::trim).filter(String::isNotEmpty).takeIf(List<String>::isNotEmpty)?.joinToString("|")

        // The tracker has no "none of": each country is a word of its own to leave out.
        private fun List<String>.exclusions(): String? =
            map(String::trim).filter(String::isNotEmpty).takeIf(List<String>::isNotEmpty)
                ?.joinToString(" ") { "-$it" }
    }
}
