package com.deon.notestocopy.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * SQL for the 1 -> 2 migration, kept as a list so unit tests can sanity
 * check it (real migration, no destructive fallback, no DROP).
 *
 * Adds the manual drag-reorder column and backfills it so the initial
 * custom order matches "recently modified first" (0 = top).
 */
internal val MIGRATION_1_2_SQL: List<String> = listOf(
    "ALTER TABLE notes ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0",
    """
    UPDATE notes SET sortOrder = (
        SELECT COUNT(*) FROM notes AS other
        WHERE other.modifiedAt > notes.modifiedAt
           OR (other.modifiedAt = notes.modifiedAt AND other.id > notes.id)
    )
    """.trimIndent()
)

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_1_2_SQL.forEach { db.execSQL(it) }
    }
}

@Database(
    entities = [Note::class, Category::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notes-to-copy.db"
                )
                    // Real migration only: upgrading must never wipe the
                    // user's notes. No fallbackToDestructiveMigration.
                    .addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
