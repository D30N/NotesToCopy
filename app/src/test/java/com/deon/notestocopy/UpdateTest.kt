package com.deon.notestocopy

import com.deon.notestocopy.data.MIGRATION_1_2_SQL
import com.deon.notestocopy.data.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class UpdateTest {

    private val sha = "a".repeat(64)

    @Test
    fun parsesLatestJson() {
        val info = UpdateChecker.parse(
            """
            {
              "versionName": "1.1.0",
              "versionCode": 2,
              "apkUrl": "https://deepakdeon.in/notestocopy/NotesToCopy-1.1.0.apk",
              "sha256": "$sha",
              "changelog": "Drag to rearrange, short categories."
            }
            """.trimIndent()
        )
        assertEquals("1.1.0", info.versionName)
        assertEquals(2, info.versionCode)
        assertEquals(sha, info.sha256)
        assertTrue(UpdateChecker.isNewer(info, installedVersionCode = 1))
        assertFalse(UpdateChecker.isNewer(info, installedVersionCode = 2))
        assertFalse(UpdateChecker.isNewer(info, installedVersionCode = 3))
    }

    @Test
    fun rejectsInvalidUpdateJson() {
        val invalid = listOf(
            "not json",
            """{"versionName": "1.1.0"}""",
            """{"versionName": "1.1.0", "versionCode": 0, "apkUrl": "https://x/y.apk", "sha256": "$sha"}""",
            """{"versionName": "1.1.0", "versionCode": 2, "apkUrl": "http://x/y.apk", "sha256": "$sha"}""",
            """{"versionName": "1.1.0", "versionCode": 2, "apkUrl": "https://x/y.apk", "sha256": "xyz"}"""
        )
        for (json in invalid) {
            try {
                UpdateChecker.parse(json)
                fail("expected rejection: $json")
            } catch (e: IllegalArgumentException) {
                // expected
            }
        }
    }

    @Test
    fun migrationIsAdditiveAndBackfillsSortOrder() {
        val sql = MIGRATION_1_2_SQL.joinToString("\n").uppercase()
        assertTrue(sql.contains("ALTER TABLE NOTES ADD COLUMN SORTORDER"))
        assertTrue(sql.contains("UPDATE NOTES SET SORTORDER"))
        // A migration must never destroy the user's data.
        assertFalse(sql.contains("DROP"))
        assertFalse(sql.contains("DELETE"))
    }
}
