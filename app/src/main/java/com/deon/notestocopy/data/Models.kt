package com.deon.notestocopy.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A saved text snippet. [categoryId] is null for "Uncategorized".
 * Deleting a category sets its notes' categoryId to null (see CategoryDao),
 * so notes are never deleted together with a category.
 */
@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId")]
)
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val categoryId: Long? = null,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis(),
    /** Manual drag-reorder position (ascending). Added in DB version 2. */
    val sortOrder: Long = 0
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** ARGB color value, e.g. 0xFF4B42D6. */
    val colorArgb: Int,
    /** Optional emoji shown next to the category name. */
    val emoji: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class ViewStyle { LIST, GRID_2, GRID_3 }

enum class SortOrder { RECENT_CREATED, RECENT_MODIFIED, TITLE_AZ, TITLE_ZA, CUSTOM }

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** Pastel accent palette offered for categories. */
object CategoryPalette {
    val colors: List<Int> = listOf(
        0xFF4B42D6.toInt(), // brand indigo
        0xFFFFB3BA.toInt(), // pastel pink
        0xFFFFDFBA.toInt(), // pastel orange
        0xFFFFFFBA.toInt(), // pastel yellow
        0xFFBAFFC9.toInt(), // pastel green
        0xFFBAE1FF.toInt(), // pastel blue
        0xFFD5BAFF.toInt(), // pastel purple
        0xFFFFBAE1.toInt(), // pastel magenta
        0xFFB2DFDB.toInt(), // pastel teal
        0xFFD7CCC8.toInt(), // pastel brown/grey
        0xFFC5CAE9.toInt(), // pastel indigo
        0xFFF0F4C3.toInt()  // pastel lime
    )
}

/** Categories seeded once on first launch (guarded by a DataStore flag). */
val DEFAULT_CATEGORIES: List<Category> = listOf(
    Category(name = "Replies", colorArgb = 0xFF4B42D6.toInt(), emoji = "⚡"),
    Category(name = "Personal", colorArgb = 0xFFFFB3BA.toInt(), emoji = "🏠"),
    Category(name = "Work", colorArgb = 0xFFBAE1FF.toInt(), emoji = "💼"),
    Category(name = "Captions", colorArgb = 0xFFD5BAFF.toInt(), emoji = "📱"),
    Category(name = "Useful", colorArgb = 0xFFBAFFC9.toInt(), emoji = "📌"),
    Category(name = "Custom", colorArgb = 0xFFFFDFBA.toInt(), emoji = "✏️"),
    Category(name = "Links", colorArgb = 0xFFB2DFDB.toInt(), emoji = "🔗"),
    Category(name = "Wishes", colorArgb = 0xFFFFBAE1.toInt(), emoji = "🎉"),
    Category(name = "Address", colorArgb = 0xFFC5CAE9.toInt(), emoji = "📍"),
    Category(name = "Payment", colorArgb = 0xFFF0F4C3.toInt(), emoji = "💳")
)

/**
 * Version 1.0 default category names and their short 1.1 names. On upgrade,
 * existing categories with a legacy name are renamed in place so their
 * notes are preserved.
 */
val LEGACY_CATEGORY_RENAMES: Map<String, String> = mapOf(
    "Quick Replies" to "Replies",
    "Work Messages" to "Work",
    "Social Media Captions" to "Captions",
    "Useful Texts" to "Useful"
)

/** Defaults that first appeared in 1.1; added once on upgrade. */
val NEW_DEFAULT_CATEGORIES: List<Category> = DEFAULT_CATEGORIES.filter {
    it.name in setOf("Links", "Wishes", "Address", "Payment")
}

/** Optional demo notes, added only when the user asks for them. */
data class SampleNote(val title: String, val content: String, val categoryName: String)

val SAMPLE_NOTES: List<SampleNote> = listOf(
    SampleNote(
        "Thanks Message",
        "Thanks for your message. I'll get back to you shortly.",
        "Replies"
    ),
    SampleNote(
        "At Work",
        "I'm currently at work. I'll reply once I'm free.",
        "Work"
    ),
    SampleNote(
        "Meeting",
        "I'm in a meeting right now. I'll get back to you later.",
        "Work"
    ),
    SampleNote(
        "Out of Town",
        "I'm out of town at the moment. Will reply soon.",
        "Replies"
    )
)
