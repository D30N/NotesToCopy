package com.deon.notestocopy.data

/**
 * Backup export/import as JSON.
 *
 * A small self-contained JSON reader/writer is used instead of org.json so
 * the exact same code runs in JVM unit tests and on device, and so emoji,
 * line breaks and quotes round-trip losslessly.
 *
 * Format:
 * {
 *   "app": "Notes to Copy", "version": 1, "exportedAt": 123456789,
 *   "categories": [{"name": "...", "color": -123, "emoji": "⚡"}],
 *   "notes": [{"title": "...", "content": "...", "category": "Name"|null,
 *              "favorite": true, "pinned": false,
 *              "createdAt": 1, "modifiedAt": 2}]
 * }
 */
object Backup {

    const val FORMAT_VERSION = 1

    data class BackupCategory(val name: String, val colorArgb: Int, val emoji: String)
    data class BackupNote(
        val title: String,
        val content: String,
        val categoryName: String?,
        val isFavorite: Boolean,
        val isPinned: Boolean,
        val createdAt: Long,
        val modifiedAt: Long,
        /** Manual drag-reorder position; 0 in backups from version 1.0. */
        val sortOrder: Long = 0
    )

    data class BackupData(
        val categories: List<BackupCategory>,
        val notes: List<BackupNote>,
        /** Entries that were present but invalid and therefore skipped. */
        val skippedEntries: Int
    )

    class BackupFormatException(message: String) : Exception(message)

    fun export(
        notes: List<Note>,
        categories: List<Category>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val categoryNames = categories.associate { it.id to it.name }
        val root = linkedMapOf<String, Any?>(
            "app" to "Notes to Copy",
            "version" to FORMAT_VERSION,
            "exportedAt" to exportedAt,
            "categories" to categories.map { cat ->
                linkedMapOf<String, Any?>(
                    "name" to cat.name,
                    "color" to cat.colorArgb,
                    "emoji" to cat.emoji
                )
            },
            "notes" to notes.map { note ->
                linkedMapOf<String, Any?>(
                    "title" to note.title,
                    "content" to note.content,
                    "category" to note.categoryId?.let { categoryNames[it] },
                    "favorite" to note.isFavorite,
                    "pinned" to note.isPinned,
                    "createdAt" to note.createdAt,
                    "modifiedAt" to note.modifiedAt,
                    "sortOrder" to note.sortOrder
                )
            }
        )
        return Json.write(root)
    }

    /**
     * Parse and validate a backup file. Throws [BackupFormatException] with a
     * user-readable message when the file is not a valid backup. Individual
     * malformed entries are skipped and counted, not fatal.
     */
    fun parse(json: String): BackupData {
        val root = try {
            Json.parse(json)
        } catch (e: Exception) {
            throw BackupFormatException("This file is not valid JSON.")
        }
        val obj = root as? Map<*, *>
            ?: throw BackupFormatException("This file is not a Notes to Copy backup.")
        val notesRaw = obj["notes"] as? List<*>
            ?: throw BackupFormatException("This backup has no notes list.")
        val categoriesRaw = obj["categories"] as? List<*> ?: emptyList<Any?>()

        var skipped = 0
        val categories = mutableListOf<BackupCategory>()
        for (entry in categoriesRaw) {
            val map = entry as? Map<*, *>
            val name = (map?.get("name") as? String)?.trim().orEmpty()
            if (map == null || name.isEmpty()) {
                skipped++
                continue
            }
            categories += BackupCategory(
                name = name,
                colorArgb = (map["color"] as? Number)?.toInt()
                    ?: CategoryPalette.colors.first(),
                emoji = (map["emoji"] as? String).orEmpty()
            )
        }

        val notes = mutableListOf<BackupNote>()
        for (entry in notesRaw) {
            val map = entry as? Map<*, *>
            val content = map?.get("content") as? String
            val title = map?.get("title") as? String
            if (map == null || (content == null && title == null)) {
                skipped++
                continue
            }
            val now = System.currentTimeMillis()
            notes += BackupNote(
                title = title?.ifBlank { "Untitled" } ?: "Untitled",
                content = content.orEmpty(),
                categoryName = (map["category"] as? String)?.trim()?.ifEmpty { null },
                isFavorite = map["favorite"] as? Boolean ?: false,
                isPinned = map["pinned"] as? Boolean ?: false,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: now,
                modifiedAt = (map["modifiedAt"] as? Number)?.toLong() ?: now,
                sortOrder = (map["sortOrder"] as? Number)?.toLong() ?: 0L
            )
        }
        return BackupData(categories, notes, skipped)
    }
}

/** Minimal JSON reader/writer: objects, arrays, strings, numbers, booleans, null. */
internal object Json {

    fun write(value: Any?): String {
        val sb = StringBuilder()
        writeValue(sb, value, indent = 0)
        return sb.toString()
    }

    private fun writeValue(sb: StringBuilder, value: Any?, indent: Int) {
        when (value) {
            null -> sb.append("null")
            is String -> writeString(sb, value)
            is Boolean -> sb.append(value.toString())
            is Number -> sb.append(value.toString())
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    sb.append("{}")
                    return
                }
                sb.append("{\n")
                val entries = value.entries.toList()
                entries.forEachIndexed { index, (k, v) ->
                    sb.append("  ".repeat(indent + 1))
                    writeString(sb, k.toString())
                    sb.append(": ")
                    writeValue(sb, v, indent + 1)
                    if (index < entries.lastIndex) sb.append(",")
                    sb.append("\n")
                }
                sb.append("  ".repeat(indent)).append("}")
            }
            is List<*> -> {
                if (value.isEmpty()) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                value.forEachIndexed { index, item ->
                    sb.append("  ".repeat(indent + 1))
                    writeValue(sb, item, indent + 1)
                    if (index < value.lastIndex) sb.append(",")
                    sb.append("\n")
                }
                sb.append("  ".repeat(indent)).append("]")
            }
            else -> writeString(sb, value.toString())
        }
    }

    private fun writeString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') {
                    sb.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
    }

    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.atEnd()) throw IllegalArgumentException("Trailing characters")
        return value
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= text.length

        fun skipWhitespace() {
            while (pos < text.length && text[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (atEnd()) throw IllegalArgumentException("Unexpected end of input")
            return when (text[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (!atEnd() && text[pos] == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                map[key] = parseValue()
                skipWhitespace()
                if (atEnd()) throw IllegalArgumentException("Unterminated object")
                when (text[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}'")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (!atEnd() && text[pos] == ']') {
                pos++
                return list
            }
            while (true) {
                list += parseValue()
                skipWhitespace()
                if (atEnd()) throw IllegalArgumentException("Unterminated array")
                when (text[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']'")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) throw IllegalArgumentException("Unterminated string")
                val c = text[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) throw IllegalArgumentException("Bad escape")
                        when (val e = text[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                if (pos + 4 > text.length) {
                                    throw IllegalArgumentException("Bad unicode escape")
                                }
                                val hex = text.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> throw IllegalArgumentException("Bad escape: $e")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun parseNumber(): Number {
            val start = pos
            if (!atEnd() && text[pos] == '-') pos++
            while (!atEnd() && (text[pos].isDigit() || text[pos] in ".eE+-")) pos++
            if (start == pos) throw IllegalArgumentException("Invalid value at $pos")
            val raw = text.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull()
                ?: throw IllegalArgumentException("Invalid number: $raw")
        }

        private fun parseLiteral(literal: String, value: Any?): Any? {
            if (!text.startsWith(literal, pos)) {
                throw IllegalArgumentException("Invalid literal at $pos")
            }
            pos += literal.length
            return value
        }

        private fun expect(c: Char) {
            skipWhitespace()
            if (atEnd() || text[pos] != c) throw IllegalArgumentException("Expected '$c'")
            pos++
        }
    }
}
