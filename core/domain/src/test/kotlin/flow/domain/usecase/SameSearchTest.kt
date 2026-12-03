package flow.domain.usecase

import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.Period
import flow.models.search.Sort
import flow.models.search.isSameSearch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SameSearchTest {
    private val section = Filter(
        query = "драма 196*",
        categories = listOf(Category("2093", "Арт-хаус"), Category("124", "Короткий метр")),
    )

    @Test
    fun `order and names of forum sections and a blank query do not matter`() {
        val fromRoute = Filter(query = " драма 196* ", categories = listOf(Category("124", ""), Category("2093", "")))
        assertTrue(section.isSameSearch(fromRoute))
        assertTrue(Filter(query = null).isSameSearch(Filter(query = "", categories = emptyList())))
    }

    @Test
    fun `a changed query, forum, sort or period is another search`() {
        assertFalse(section.isSameSearch(section.copy(query = "драма 197*")))
        assertFalse(section.isSameSearch(section.copy(categories = listOf(Category("2093", "Арт-хаус")))))
        assertFalse(section.isSameSearch(section.copy(sort = Sort.SEEDS)))
        assertFalse(section.isSameSearch(section.copy(period = Period.LAST_WEEK)))
    }
}
