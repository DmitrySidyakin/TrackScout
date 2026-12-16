package flow.domain.usecase

import flow.models.search.QueryParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryPartsTest {
    @Test
    fun `builds AND-ed groups of alternatives`() {
        val parts = QueryParts(
            words = "\"Ален Делон\"",
            yearFrom = 1962,
            yearTo = 1964,
            countries = listOf("Франция", "Италия"),
            genres = listOf("драма"),
        )
        assertEquals("\"Ален Делон\" Франция|Италия драма 1962|1963|1964", parts.toQuery())
    }

    @Test
    fun `folds whole decades into masks`() {
        assertEquals("196*", QueryParts(yearFrom = 1960, yearTo = 1969).toQuery())
        assertEquals("1958|1959|196*|197*|1980", QueryParts(yearFrom = 1958, yearTo = 1980).toQuery())
        assertEquals("1975", QueryParts(yearFrom = 1975).toQuery())
        assertEquals("1975|1976", QueryParts(yearFrom = 1976, yearTo = 1975).toQuery())
    }

    @Test
    fun `takes apart what it built`() {
        val parts = QueryParts(
            words = "-сериал",
            yearFrom = 1958,
            yearTo = 1980,
            countries = listOf("Франция", "Италия"),
            genres = listOf("драма", "комедия"),
        )
        assertEquals(parts, QueryParts.parse(parts.toQuery()))
    }

    @Test
    fun `reads the query as the site shows it`() {
        val parts = QueryParts.parse("франция 196* | 197*")
        assertEquals(1960, parts.yearFrom)
        assertEquals(1979, parts.yearTo)
        assertEquals(listOf("франция"), parts.countries)
        assertEquals("", parts.words)
    }

    @Test
    fun `leaves unknown words and second groups in the words`() {
        val parts = QueryParts.parse("Бонд 1962 1963 Франция|Атлантида")
        assertEquals(1962, parts.yearFrom)
        assertEquals(1962, parts.yearTo)
        assertEquals("Бонд 1963 Франция|Атлантида", parts.words)
        assertFalse(parts.hasRefinements && parts.countries.isNotEmpty())
    }

    @Test
    fun `knows when the tracker would cut the query off`() {
        assertTrue(QueryParts(countries = listOf("франция"), yearFrom = 1960, yearTo = 1989).fitsTrackerLimit)
        assertFalse(QueryParts(countries = listOf("франция"), yearFrom = 1960, yearTo = 1999).fitsTrackerLimit)
        assertFalse(QueryParts(countries = listOf("франция"), yearFrom = 1961, yearTo = 1988).fitsTrackerLimit)
    }

    @Test
    fun `masks no more than two decades`() {
        assertEquals(
            "франция 196*|197*|1980|1981|1982|1983|1984|1985|1986|1987|1988|1989",
            QueryParts(countries = listOf("франция"), yearFrom = 1960, yearTo = 1989).toQuery(),
        )
        assertEquals(
            "франц* 196*|1970|1971|1972|1973|1974|1975|1976|1977|1978|1979",
            QueryParts(words = "франц*", yearFrom = 1960, yearTo = 1979).toQuery(),
        )
    }

    @Test
    fun `spells out decade masks the tracker would refuse`() {
        assertEquals("196*|197*", QueryParts.limitWildcards("196*|197*"))
        assertEquals(
            "196*|197*|1980|1981|1982|1983|1984|1985|1986|1987|1988|1989, франция",
            QueryParts.limitWildcards("196*|197*|198*, франция"),
        )
        assertEquals(
            "кот* пёс* 1990|1991|1992|1993|1994|1995|1996|1997|1998|1999",
            QueryParts.limitWildcards("кот* пёс* 199*"),
        )
        // Not a decade mask: left for the tracker to refuse.
        assertEquals("а* б* в*", QueryParts.limitWildcards("а* б* в*"))
        assertFalse(QueryParts(words = "а* б* в*").fitsWildcardLimit)
    }

    @Test
    fun `leaves excluded countries out word by word`() {
        val parts = QueryParts(
            countries = listOf("Франция", "Италия"),
            excludedCountries = listOf("США", "Индия"),
        )
        assertEquals("Франция|Италия -США -Индия", parts.toQuery())
        assertEquals(parts, QueryParts.parse(parts.toQuery()))
        assertTrue(QueryParts(excludedCountries = listOf("США")).hasRefinements)
    }

    @Test
    fun `keeps other excluded words in the words`() {
        val parts = QueryParts.parse("-сериал франция -сша")
        assertEquals("-сериал", parts.words)
        assertEquals(listOf("франция"), parts.countries)
        assertEquals(listOf("сша"), parts.excludedCountries)
    }
}
