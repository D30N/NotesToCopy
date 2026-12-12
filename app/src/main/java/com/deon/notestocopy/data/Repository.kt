package com.deon.notestocopy.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Single entry point to the local database and preferences. Offline-first. */
class NotesRepository(context: Context) {

    private val db = AppDatabase.get(context)
    private val noteDao = db.noteDao()
    private val categoryDao = db.categoryDao()
    val preferences = PreferencesRepository(context)

    val notes: Flow<List<Note>> = noteDao.observeAll()
    val categories: Flow<List<Category>> = categoryDao.observeAll()

    fun noteById(id: Long): Flow<Note?> = noteDao.observeById(id)

    /**
     * Seed/upgrade the default categories exactly once.
     *
     * Fresh installs get all ten short-named defaults. Upgrades from 1.0
     * rename the old long default names in place (notes preserved) and add
     * only the four defaults that are new in 1.1. DataStore flags mean a
     * category the user deletes never comes back. See [planCategoryUpgrade].
     */
    suspend fun ensureDefaultCategories() {
        val prefs = preferences.preferences.first()
        if (prefs.categoriesV2Done) return
        val plan = planCategoryUpgrade(
            existing = categoryDao.getAll(),
            seeded = prefs.categoriesSeeded,
            v2Done = prefs.categoriesV2Done
        )
        db.withTransaction {
            plan.renames.forEach { (category, shortName) ->
                categoryDao.update(category.copy(name = shortName))
            }
            if (plan.additions.isNotEmpty()) {
                categoryDao.insertAll(plan.additions)
            }
        }
        preferences.setCategoriesSeeded(true)
        preferences.setCategoriesV2Done(true)
    }

    /**
     * Persist a manual drag-reorder: [orderedIds] is the full visible order
     * (pinned group first). Switches sorting to Custom order so the
     * arrangement sticks across restarts.
     */
    suspend fun reorderNotes(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                noteDao.updateSortOrder(id, index.toLong())
            }
        }
        preferences.setSortOrder(SortOrder.CUSTOM)
    }

    suspend fun saveNote(note: Note): Long =
        if (note.id == 0L) {
            // New notes go to the top of the custom order.
            val topOrder = (noteDao.minSortOrder() ?: 0L) - 1
            noteDao.insert(note.copy(sortOrder = topOrder))
        } else {
            noteDao.update(note)
            note.id
        }

    suspend fun deleteNote(note: Note) = noteDao.delete(note)

    /** Duplicate keeps content/category/flags but gets fresh timestamps. */
    suspend fun duplicateNote(note: Note): Long {
        val now = System.currentTimeMillis()
        return noteDao.insert(
            note.copy(
                id = 0,
                sortOrder = (noteDao.minSortOrder() ?: 0L) - 1,
                title = if (note.title.endsWith(" (copy)")) note.title else "${note.title} (copy)",
                createdAt = now,
                modifiedAt = now
            )
        )
    }

    suspend fun setFavorite(note: Note, favorite: Boolean) =
        noteDao.update(note.copy(isFavorite = favorite))

    suspend fun setPinned(note: Note, pinned: Boolean) =
        noteDao.update(note.copy(isPinned = pinned))

    suspend fun saveCategory(category: Category): Long =
        if (category.id == 0L) {
            categoryDao.insert(category)
        } else {
            categoryDao.update(category)
            category.id
        }

    /** Deleting a category moves its notes to Uncategorized; notes survive. */
    suspend fun deleteCategory(category: Category) {
        noteDao.clearCategory(category.id)
        categoryDao.delete(category)
    }

    /**
     * Add the optional sample notes. Only allowed when the user has no
     * notes at all — returns 0 and adds nothing otherwise.
     */
    suspend fun addSampleNotes(): Int {
        if (!canAddSampleNotes(noteDao.count())) return 0
        var categories = categoryDao.getAll()
        var added = 0
        val now = System.currentTimeMillis()
        for ((index, sample) in SAMPLE_NOTES.withIndex()) {
            var category = categories.firstOrNull {
                it.name.equals(sample.categoryName, ignoreCase = true)
            }
            if (category == null) {
                val template = DEFAULT_CATEGORIES.firstOrNull {
                    it.name.equals(sample.categoryName, ignoreCase = true)
                }
                val id = categoryDao.insert(
                    Category(
                        name = sample.categoryName,
                        colorArgb = template?.colorArgb ?: CategoryPalette.colors.first(),
                        emoji = template?.emoji.orEmpty()
                    )
                )
                category = Category(id = id, name = sample.categoryName, colorArgb = 0)
                categories = categoryDao.getAll()
            }
            noteDao.insert(
                Note(
                    title = sample.title,
                    content = sample.content,
                    categoryId = category.id,
                    createdAt = now + index,
                    modifiedAt = now + index,
                    sortOrder = index.toLong()
                )
            )
            added++
        }
        return added
    }

    suspend fun exportBackupJson(): String =
        Backup.export(notes.first(), categoryDao.getAll())

    data class ImportResult(
        val notesImported: Int,
        val notesSkipped: Int,
        val categoriesCreated: Int
    )

    /**
     * Merge a backup into the existing data. Existing notes are never
     * overwritten: imported notes always get new ids, categories are matched
     * by name (case-insensitive) or created, and exact duplicates
     * (same title + content) are skipped.
     */
    suspend fun importBackupJson(json: String): ImportResult {
        val data = Backup.parse(json)
        val existingCategories = categoryDao.getAll().toMutableList()
        var categoriesCreated = 0

        suspend fun categoryIdFor(name: String?): Long? {
            if (name.isNullOrBlank()) return null
            existingCategories.firstOrNull { it.name.equals(name, ignoreCase = true) }
                ?.let { return it.id }
            val fromBackup = data.categories.firstOrNull {
                it.name.equals(name, ignoreCase = true)
            }
            val id = categoryDao.insert(
                Category(
                    name = name,
                    colorArgb = fromBackup?.colorArgb ?: CategoryPalette.colors.first(),
                    emoji = fromBackup?.emoji.orEmpty()
                )
            )
            existingCategories += Category(
                id = id,
                name = name,
                colorArgb = fromBackup?.colorArgb ?: CategoryPalette.colors.first(),
                emoji = fromBackup?.emoji.orEmpty()
            )
            categoriesCreated++
            return id
        }

        // Create backup categories even if no note references them yet.
        for (cat in data.categories) categoryIdFor(cat.name)

        val existingKeys = notes.first()
            .map { it.title.lowercase() to it.content }
            .toMutableSet()
        var imported = 0
        var skipped = data.skippedEntries
        var nextSortOrder = (noteDao.maxSortOrder() ?: -1L) + 1
        for (backupNote in data.notes.sortedBy { it.sortOrder }) {
            val key = backupNote.title.lowercase() to backupNote.content
            if (key in existingKeys) {
                skipped++
                continue
            }
            noteDao.insert(
                Note(
                    title = backupNote.title,
                    content = backupNote.content,
                    categoryId = categoryIdFor(backupNote.categoryName),
                    isFavorite = backupNote.isFavorite,
                    isPinned = backupNote.isPinned,
                    createdAt = backupNote.createdAt,
                    modifiedAt = backupNote.modifiedAt,
                    sortOrder = nextSortOrder++
                )
            )
            existingKeys += key
            imported++
        }
        return ImportResult(imported, skipped, categoriesCreated)
    }
}
