package com.learningtoolshed.admin

import org.junit.Assert.assertEquals
import org.junit.Test

/* The inbox filters, over InboxState.visible. */
class FiltersTest {

    private fun idea(id: Int, type: String, read: Boolean = false, text: String = "idea $id") =
        Idea(
            id = id, type = type, whenIso = "2026-11-0${id}T09:00:00Z", idea = text,
            name = "", tool = if (type == "Feature") "Math Playground" else "",
            read = read, status = "new", note = ""
        )

    private val ideas = listOf(
        idea(1, "Tool"),
        idea(2, "Feature"),
        idea(3, "Feature", read = true),
        idea(4, "Tool", read = true, text = "a fraction wall")
    )

    private fun shown(filters: Filters) =
        InboxState(ideas = ideas, filters = filters).visible.map { it.id }

    @Test
    fun `tools shows tool ideas only`() {
        assertEquals(listOf(1, 4), shown(Filters(onlyTool = true)))
    }

    @Test
    fun `features shows feature ideas only`() {
        assertEquals(listOf(2, 3), shown(Filters(onlyFeature = true)))
    }

    @Test
    fun `unread hides what has been read`() {
        assertEquals(listOf(1, 2), shown(Filters(onlyUnread = true)))
    }

    @Test
    fun `search matches the text and the tool`() {
        assertEquals(listOf(4), shown(Filters(query = "FRACTION")))
        assertEquals(listOf(2, 3), shown(Filters(query = "playground")))
    }
}
