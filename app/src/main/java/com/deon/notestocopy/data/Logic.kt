package com.deon.notestocopy.data

/**
 * Pure note-list logic (sorting, searching, filtering) kept free of Android
 * dependencies so it can be unit-tested on the JVM.
 */

/** Category filter selection on the Home screen. */
sealed interface CategoryFilter {
    data object All : CategoryFilter
    data object Uncategorized : CategoryFilter
    data class Of(val categoryId: Long) : CategoryFilter
}

/**
 * Sort [notes] by [order]. Pinned notes always stay on top, whatever the
 * order; within the pinned and unpinned groups the chosen order applies.
 */
fun sortNotes(notes: List<Note>, order: SortOrder): List<Note> {
    val comparator: Comparator<Note> = when (order) {
        SortOrder.RECENT_CREATED -> compareByDescending { it.createdAt }
        SortOrder.RECENT_MODIFIED -> compareByDescending { it.modifiedAt }
        SortOrder.TITLE_AZ -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        SortOrder.TITLE_ZA -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title }
        SortOrder.CUSTOM -> compareBy<Note> { it.sortOrder }
            .thenByDescending { it.modifiedAt }
    }
    return notes.sortedWith(
        compareByDescending<Note> { it.isPinned }.then(comparator)
    )
}

/**
 * Filter by category and search query. The query matches title, content and
 * category name (case-insensitive substring).
 */
fun filterNotes(
    notes: List<Note>,
    categories: List<Category>,
    filter: CategoryFilter,
    query: String,
    favoritesOnly: Boolean = false
): List<Note> {
    val categoryNames = categories.associate { it.id to it.name }
    val q = query.trim().lowercase()
    return notes.filter { note ->
        if (favoritesOnly && !note.isFavorite) return@filter false
        when (filter) {
            CategoryFilter.All -> Unit
            CategoryFilter.Uncategorized -> if (note.categoryId != null) return@filter false
            is CategoryFilter.Of -> if (note.categoryId != filter.categoryId) return@filter false
        }
        if (q.isEmpty()) return@filter true
        note.title.lowercase().contains(q) ||
            note.content.lowercase().contains(q) ||
            (note.categoryId?.let { categoryNames[it] }?.lowercase()?.contains(q) == true)
    }
}

/** Number of notes per category id, plus the uncategorized count under null. */
fun noteCountsByCategory(notes: List<Note>): Map<Long?, Int> =
    notes.groupingBy { it.categoryId }.eachCount()

/**
 * Categories with notes first, empty categories last. The relative order
 * inside each group is preserved (stable sort).
 */
fun orderCategoriesEmptyLast(
    categories: List<Category>,
    counts: Map<Long?, Int>
): List<Category> =
    categories.sortedBy { (counts[it.id] ?: 0) == 0 }

/** Sample notes may only be added when the user has no notes at all. */
fun canAddSampleNotes(noteCount: Int): Boolean = noteCount == 0

/**
 * Return [notes] with sortOrder reassigned to match [orderedIds]
 * (0, 1, 2, …). Notes not in [orderedIds] keep their current sortOrder.
 */
fun applyReorder(notes: List<Note>, orderedIds: List<Long>): List<Note> {
    val positions = orderedIds.withIndex().associate { (index, id) -> id to index.toLong() }
    return notes.map { note ->
        positions[note.id]?.let { note.copy(sortOrder = it) } ?: note
    }
}

/** What the 1.1 category upgrade should do to the existing categories. */
data class CategoryUpgradePlan(
    /** Existing category -> new short name (renamed in place, notes kept). */
    val renames: List<Pair<Category, String>>,
    /** Default categories to insert. */
    val additions: List<Category>
)

/**
 * Plan the default-category setup/upgrade without touching the database:
 * - Fresh install ([seeded] = false): seed all ten short-named defaults
 *   that are not already present.
 * - Upgrade from 1.0 ([seeded] = true, [v2Done] = false): rename the old
 *   long default names in place and add only the four defaults that are
 *   new in 1.1. Defaults the user deleted in 1.0 are NOT resurrected.
 * - Already done ([v2Done] = true): nothing, so categories the user
 *   deletes later never come back.
 * A rename is skipped when a category with the short name already exists,
 * and an addition is skipped when that name already exists, so user-created
 * categories are never duplicated or overwritten.
 */
fun planCategoryUpgrade(
    existing: List<Category>,
    seeded: Boolean,
    v2Done: Boolean
): CategoryUpgradePlan {
    if (v2Done) return CategoryUpgradePlan(emptyList(), emptyList())
    val existingNames = existing.map { it.name.lowercase() }.toSet()
    val renames = LEGACY_CATEGORY_RENAMES.mapNotNull { (legacy, short) ->
        val category = existing.firstOrNull { it.name.equals(legacy, ignoreCase = true) }
        if (category != null && short.lowercase() !in existingNames) {
            category to short
        } else {
            null
        }
    }
    val takenNames = existingNames + renames.map { it.second.lowercase() }
    val candidates = if (seeded) NEW_DEFAULT_CATEGORIES else DEFAULT_CATEGORIES
    val additions = candidates.filter { it.name.lowercase() !in takenNames }
    return CategoryUpgradePlan(renames, additions)
}
