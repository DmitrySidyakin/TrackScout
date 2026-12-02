package flow.domain.usecase

import flow.models.forum.Category
import flow.models.search.Order
import flow.models.search.Period
import flow.models.search.Sort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseSearchLinkUseCaseTest {
    private val parse = ParseSearchLinkUseCase()

    @Test
    fun `reads a relative link as other clients store it`() {
        val filter = parse("/forum/tracker.php?f=2199,313,2339&nm=196*,франция")!!
        assertEquals("196*,франция", filter.query)
        assertEquals(listOf("2199", "313", "2339"), filter.categories?.map(Category::id))
    }

    @Test
    fun `reads a full link with encoded text, sort and period`() {
        val filter = parse(
            "https://rutracker.org/forum/tracker.php?f=313&nm=%D1%84%D1%80%D0%B0%D0%BD%D1%86%D0%B8%D1%8F&o=10&s=2&tm=7",
        )!!
        assertEquals("франция", filter.query)
        assertEquals(Sort.SEEDS, filter.sort)
        assertEquals(Order.DESCENDING, filter.order)
        assertEquals(Period.LAST_WEEK, filter.period)
    }

    @Test
    fun `reads a bare query string`() {
        assertEquals(listOf("2199"), parse("f=2199")!!.categories?.map(Category::id))
    }

    @Test
    fun `takes sections alone, without text`() {
        val filter = parse("tracker.php?f=2199,313")!!
        assertNull(filter.query)
        assertEquals(2, filter.categories?.size)
    }

    @Test
    fun `rejects text that is not a search link`() {
        assertNull(parse("Франция 60-х HD"))
        assertNull(parse("https://rutracker.org/forum/index.php"))
        assertNull(parse("/forum/tracker.php?o=10"))
    }
}
