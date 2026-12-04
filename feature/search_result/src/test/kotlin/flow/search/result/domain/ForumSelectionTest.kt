package flow.search.result.domain

import flow.models.forum.ForumCategory
import flow.search.result.domain.models.SelectState
import org.junit.Assert.assertEquals
import org.junit.Test

class ForumSelectionTest {
    private val films = ForumCategory(
        id = "g1",
        name = "Зарубежное кино",
        children = listOf(
            ForumCategory("s1", "Фильмы 2020"),
            ForumCategory("s2", "Фильмы 2010"),
            ForumCategory("s3", "Обсуждение фильмов"),
        ),
    )
    private val series = ForumCategory("g2", "Сериалы", listOf(ForumCategory("s4", "Сериалы США")))
    private val chat = ForumCategory("g3", "Флудилка")
    private val root = ForumCategory("r1", "Кино, Видео и ТВ", listOf(films, series, chat))
    private val roots = listOf(root)

    @Test
    fun `picking a group takes it and its release subforums`() {
        assertEquals(setOf("g1", "s1", "s2"), toggleForum(roots, emptySet(), "g1"))
    }

    @Test
    fun `taking a subforum out of a picked group shows the group picked in part`() {
        val picked = toggleForum(roots, setOf("g1", "s1", "s2"), "s2")
        assertEquals(setOf("s1"), picked)
        assertEquals(SelectState.PartSelected, groupSelectState(films, picked))
    }

    @Test
    fun `picking every release subforum picks the group`() {
        val picked = toggleForum(roots, setOf("s1"), "s2")
        assertEquals(setOf("s1", "s2", "g1"), picked)
        assertEquals(SelectState.Selected, groupSelectState(films, picked))
    }

    @Test
    fun `a picked group is cleared with its service subforums`() {
        assertEquals(emptySet<String>(), toggleForum(roots, setOf("g1", "s1", "s2", "s3"), "g1"))
    }

    @Test
    fun `picking a root skips service groups and subforums`() {
        val picked = toggleForum(roots, emptySet(), "r1")
        assertEquals(setOf("g1", "s1", "s2", "g2", "s4"), picked)
        assertEquals(SelectState.Selected, rootSelectState(root, picked))
        assertEquals(emptySet<String>(), toggleForum(roots, picked, "r1"))
    }

    @Test
    fun `opens the root and the group picked in part`() {
        assertEquals(setOf("r1", "g1"), expandedForPicks(roots, setOf("s1", "g2", "s4")))
    }

    @Test
    fun `a group picked whole is one chip, the rest one by one`() {
        val chips = pickedForums(roots, listOf("x9", "g2", "s4", "s1"), mapOf("x9" to "Старый раздел"))
        assertEquals(
            listOf(
                PickedForums("Старый раздел", whole = false, ids = setOf("x9")),
                PickedForums("Сериалы", whole = true, ids = setOf("g2", "s4")),
                PickedForums("Фильмы 2020", whole = false, ids = setOf("s1")),
            ),
            chips,
        )
    }

    @Test
    fun `a root picked whole is one chip`() {
        val chips = pickedForums(roots, listOf("g1", "s1", "s2", "g2", "s4"), emptyMap())
        assertEquals(listOf(PickedForums("Кино, Видео и ТВ", whole = true, ids = setOf("g1", "s1", "s2", "g2", "s4"))), chips)
    }
}
