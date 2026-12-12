package com.deon.notestocopy

import com.deon.notestocopy.data.Category
import com.deon.notestocopy.data.CategoryFilter
import com.deon.notestocopy.data.Note
import com.deon.notestocopy.data.SortOrder
import com.deon.notestocopy.data.DEFAULT_CATEGORIES
import com.deon.notestocopy.data.applyReorder
import com.deon.notestocopy.data.canAddSampleNotes
import com.deon.notestocopy.data.filterNotes
import com.deon.notestocopy.data.orderCategoriesEmptyLast
import com.deon.notestocopy.data.planCategoryUpgrade
import com.deon.notestocopy.data.sortNotes
import org.junit.Assert.assertEquals
import org.junit.Test

class LogicTest {

    private fun note(
        id: Long,
        title: String,
        content: String = "",
        categoryId: Long? = null,
        favorite: Boolean = false,
        pinned: Boolean = false,
        createdAt: Long = id,
        modifiedAt: Long = id,
        sortOrder: Long = 0
    ) = Note(id, title, content, categoryId, favorite, pinned, createdAt, modifiedAt, sortOrder)

    @Test
    fun pinnedNotesStayOnTopForEverySortOrder() {
        val notes = listOf(
            note(1, "Alpha", createdAt = 100, modifiedAt = 100),
            note(2, "Zulu", pinned = true, createdAt = 1, modifiedAt = 1),
            note(3, "Middle", createdAt = 50, modifiedAt = 50)
        )
        for (order in SortOrder.values()) {
            assertEquals(
                "pinned first for $order",
                2L,
                sortNotes(notes, order).first().id
            )
        }
    }

    @Test
    fun alphabeticalSortingIsCaseInsensitive() {
        val notes = listOf(note(1, "banana"), note(2, "Apple"), note(3, "cherry"))
        assertEquals(
            listOf("Apple", "banana", "cherry"),
            sortNotes(notes, SortOrder.TITLE_AZ).map { it.title }
        )
        assertEquals(
            listOf("cherry", "banana", "Apple"),
            sortNotes(notes, SortOrder.TITLE_ZA).map { it.title }
        )
    }

    @Test
    fun recentSortingUsesTimestamps() {
        val notes = listOf(
            note(1, "Old", createdAt = 1, modifiedAt = 90),
            note(2, "New", createdAt = 90, modifiedAt = 1)
        )
        assertEquals(2L, sortNotes(notes, SortOrder.RECENT_CREATED).first().id)
        assertEquals(1L, sortNotes(notes, SortOrder.RECENT_MODIFIED).first().id)
    }

    @Test
    fun searchMatchesTitleContentAndCategory() {
        val categories = listOf(Category(id = 7, name = "Work", colorArgb = 0))
        val notes = listOf(
            note(1, "Thanks", "hello there"),
            note(2, "Reply", "thanks a lot"),
            note(3, "Busy", "in a meeting", categoryId = 7)
        )
        assertEquals(
            setOf(1L, 2L),
            filterNotes(notes, categories, CategoryFilter.All, "THANKS").map { it.id }.toSet()
        )
        assertEquals(
            listOf(3L),
            filterNotes(notes, categories, CategoryFilter.All, "work").map { it.id }
        )
        assertEquals(
            listOf(3L),
            filterNotes(notes, categories, CategoryFilter.Of(7), "").map { it.id }
        )
        assertEquals(
            setOf(1L, 2L),
            filterNotes(notes, categories, CategoryFilter.Uncategorized, "")
                .map { it.id }.toSet()
        )
    }

    @Test
    fun favoritesFilterOnlyKeepsFavorites() {
        val notes = listOf(
            note(1, "A", favorite = true),
            note(2, "B", favorite = false)
        )
        assertEquals(
            listOf(1L),
            filterNotes(notes, emptyList(), CategoryFilter.All, "", favoritesOnly = true)
                .map { it.id }
        )
    }

    @Test
    fun customOrderSortsBySortOrderWithPinnedOnTop() {
        val notes = listOf(
            note(1, "First", sortOrder = 2),
            note(2, "Pinned", pinned = true, sortOrder = 5),
            note(3, "Second", sortOrder = 0),
            note(4, "Pinned first", pinned = true, sortOrder = 1)
        )
        assertEquals(
            listOf(4L, 2L, 3L, 1L),
            sortNotes(notes, SortOrder.CUSTOM).map { it.id }
        )
    }

    @Test
    fun applyReorderAssignsPositionsInDraggedOrder() {
        val notes = listOf(note(1, "A"), note(2, "B"), note(3, "C"))
        val reordered = applyReorder(notes, listOf(3, 1, 2))
        assertEquals(
            listOf(3L, 1L, 2L),
            sortNotes(reordered, SortOrder.CUSTOM).map { it.id }
        )
        assertEquals(listOf(1L, 2L, 0L), reordered.map { it.sortOrder })
    }

    @Test
    fun emptyCategoriesComeLast() {
        val categories = listOf(
            Category(id = 1, name = "Empty A", colorArgb = 0),
            Category(id = 2, name = "Full", colorArgb = 0),
            Category(id = 3, name = "Empty B", colorArgb = 0),
            Category(id = 4, name = "Also full", colorArgb = 0)
        )
        val counts = mapOf<Long?, Int>(2L to 3, 4L to 1)
        assertEquals(
            listOf("Full", "Also full", "Empty A", "Empty B"),
            orderCategoriesEmptyLast(categories, counts).map { it.name }
        )
    }

    @Test
    fun sampleNotesOnlyWhenEmpty() {
        assertEquals(true, canAddSampleNotes(0))
        assertEquals(false, canAddSampleNotes(1))
        assertEquals(false, canAddSampleNotes(25))
    }

    @Test
    fun freshInstallSeedsAllTenShortCategories() {
        val plan = planCategoryUpgrade(emptyList(), seeded = false, v2Done = false)
        assertEquals(emptyList<Pair<Category, String>>(), plan.renames)
        assertEquals(
            listOf(
                "Replies", "Personal", "Work", "Captions", "Useful",
                "Custom", "Links", "Wishes", "Address", "Payment"
            ),
            plan.additions.map { it.name }
        )
        assertEquals(DEFAULT_CATEGORIES.size, plan.additions.size)
    }

    @Test
    fun upgradeRenamesLegacyDefaultsAndAddsNewOnes() {
        val existing = listOf(
            Category(id = 1, name = "Quick Replies", colorArgb = 0),
            Category(id = 2, name = "Personal", colorArgb = 0),
            Category(id = 3, name = "Work Messages", colorArgb = 0),
            Category(id = 4, name = "Social Media Captions", colorArgb = 0),
            Category(id = 5, name = "Useful Texts", colorArgb = 0),
            Category(id = 6, name = "Custom", colorArgb = 0),
            Category(id = 7, name = "My Own", colorArgb = 0)
        )
        val plan = planCategoryUpgrade(existing, seeded = true, v2Done = false)
        assertEquals(
            listOf(
                1L to "Replies", 3L to "Work", 4L to "Captions", 5L to "Useful"
            ),
            plan.renames.map { it.first.id to it.second }
        )
        assertEquals(
            listOf("Links", "Wishes", "Address", "Payment"),
            plan.additions.map { it.name }
        )
    }

    @Test
    fun upgradeDoesNotResurrectDeletedDefaults() {
        // User deleted Quick Replies and Useful Texts in 1.0.
        val existing = listOf(
            Category(id = 2, name = "Personal", colorArgb = 0),
            Category(id = 3, name = "Work Messages", colorArgb = 0)
        )
        val plan = planCategoryUpgrade(existing, seeded = true, v2Done = false)
        assertEquals(listOf(3L to "Work"), plan.renames.map { it.first.id to it.second })
        assertEquals(
            listOf("Links", "Wishes", "Address", "Payment"),
            plan.additions.map { it.name }
        )
    }

    @Test
    fun upgradeSkipsRenameWhenShortNameAlreadyExists() {
        val existing = listOf(
            Category(id = 1, name = "Quick Replies", colorArgb = 0),
            Category(id = 9, name = "Replies", colorArgb = 0),
            Category(id = 10, name = "Links", colorArgb = 0)
        )
        val plan = planCategoryUpgrade(existing, seeded = true, v2Done = false)
        assertEquals(emptyList<Pair<Category, String>>(), plan.renames)
        assertEquals(
            listOf("Wishes", "Address", "Payment"),
            plan.additions.map { it.name }
        )
    }

    @Test
    fun categoryUpgradeRunsOnlyOnce() {
        val plan = planCategoryUpgrade(emptyList(), seeded = true, v2Done = true)
        assertEquals(emptyList<Pair<Category, String>>(), plan.renames)
        assertEquals(emptyList<Category>(), plan.additions)
    }
}
