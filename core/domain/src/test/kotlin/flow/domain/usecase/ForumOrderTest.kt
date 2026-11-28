package flow.domain.usecase

import flow.models.forum.ForumCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class ForumOrderTest {
    private val site = listOf("a", "b", "c", "d").map { ForumCategory(id = it, name = it) }

    @Test
    fun `keeps the site's order when nothing was arranged`() {
        assertEquals(listOf("a", "b", "c", "d"), site.inOrder(emptyList()).ids())
    }

    @Test
    fun `follows the arranged order`() {
        assertEquals(listOf("c", "a", "d", "b"), site.inOrder(listOf("c", "a", "d", "b")).ids())
    }

    @Test
    fun `puts categories new on the site last, in the site's order`() {
        assertEquals(listOf("d", "a", "b", "c"), site.inOrder(listOf("d", "a")).ids())
    }

    @Test
    fun `ignores arranged categories gone from the site`() {
        assertEquals(listOf("b", "a", "c", "d"), site.inOrder(listOf("x", "b", "a")).ids())
    }

    private fun List<ForumCategory>.ids() = map(ForumCategory::id)
}
