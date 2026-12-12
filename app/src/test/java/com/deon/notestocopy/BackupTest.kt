package com.deon.notestocopy

import com.deon.notestocopy.data.Backup
import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupTest {

    @Test
    fun exportParseRoundTripPreservesEverything() {
        val categories = listOf(
            Category(id = 1, name = "Quick Replies", colorArgb = 0xFFFFD21F.toInt(), emoji = "⚡"),
            Category(id = 2, name = "Personal", colorArgb = 0xFFFFB3BA.toInt(), emoji = "🏠")
        )
        val trickyContent = "Line one 😀\nLine \"two\" with \\ backslash\tand tab\n\nമലയാളം"
        val notes = listOf(
            Note(
                id = 10, title = "Thanks", content = trickyContent, categoryId = 1,
                isFavorite = true, isPinned = true, createdAt = 111, modifiedAt = 222
            ),
            Note(
                id = 11, title = "Loose", content = "no category", categoryId = null,
                isFavorite = false, isPinned = false, createdAt = 333, modifiedAt = 444
            )
        )

        val json = Backup.export(notes, categories, exportedAt = 999)
        val parsed = Backup.parse(json)

        assertEquals(0, parsed.skippedEntries)
        assertEquals(2, parsed.categories.size)
        assertEquals("Quick Replies", parsed.categories[0].name)
        assertEquals(0xFFFFD21F.toInt(), parsed.categories[0].colorArgb)
        assertEquals("⚡", parsed.categories[0].emoji)

        assertEquals(2, parsed.notes.size)
        val first = parsed.notes[0]
        assertEquals("Thanks", first.title)
        assertEquals(trickyContent, first.content)
        assertEquals("Quick Replies", first.categoryName)
        assertTrue(first.isFavorite)
        assertTrue(first.isPinned)
        assertEquals(111L, first.createdAt)
        assertEquals(222L, first.modifiedAt)
        assertNull(parsed.notes[1].categoryName)
    }

    @Test
    fun invalidJsonThrowsReadableError() {
        try {
            Backup.parse("this is not json")
            fail("expected BackupFormatException")
        } catch (e: Backup.BackupFormatException) {
            assertTrue(e.message!!.contains("not valid JSON"))
        }
    }

    @Test
    fun jsonWithoutNotesThrows() {
        try {
            Backup.parse("""{"hello": "world"}""")
            fail("expected BackupFormatException")
        } catch (e: Backup.BackupFormatException) {
            assertTrue(e.message!!.contains("no notes"))
        }
    }

    @Test
    fun malformedEntriesAreSkippedNotFatal() {
        val json = """
            {"app":"Notes to Copy","version":1,
             "categories":[{"name":""},{"name":"Good","color":123,"emoji":""}],
             "notes":[{"title":"Ok","content":"hi","category":"Good"},
                      {"nope":true},
                      42]}
        """.trimIndent()
        val parsed = Backup.parse(json)
        assertEquals(1, parsed.categories.size)
        assertEquals(1, parsed.notes.size)
        assertEquals("Ok", parsed.notes[0].title)
        assertEquals(3, parsed.skippedEntries)
    }
}
