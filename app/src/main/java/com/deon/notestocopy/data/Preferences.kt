package com.deon.notestocopy.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val viewStyle: ViewStyle = ViewStyle.LIST,
    val sortOrder: SortOrder = SortOrder.RECENT_MODIFIED,
    val categoriesSeeded: Boolean = false,
    /** True once the 1.1 short-name category upgrade has run. */
    val categoriesV2Done: Boolean = false,
    /** Last automatic update-check attempt (epoch millis), 0 = never. */
    val lastUpdateCheckAt: Long = 0L
)

/** DataStore-backed user preferences (theme, layout, sorting, seed flag). */
class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val VIEW_STYLE = stringPreferencesKey("view_style")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val CATEGORIES_SEEDED = booleanPreferencesKey("categories_seeded")
        val CATEGORIES_V2_DONE = booleanPreferencesKey("categories_v2_done")
        val LAST_UPDATE_CHECK_AT = longPreferencesKey("last_update_check_at")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            viewStyle = prefs[Keys.VIEW_STYLE]
                ?.let { runCatching { ViewStyle.valueOf(it) }.getOrNull() }
                ?: ViewStyle.LIST,
            sortOrder = prefs[Keys.SORT_ORDER]
                ?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.RECENT_MODIFIED,
            categoriesSeeded = prefs[Keys.CATEGORIES_SEEDED] ?: false,
            categoriesV2Done = prefs[Keys.CATEGORIES_V2_DONE] ?: false,
            lastUpdateCheckAt = prefs[Keys.LAST_UPDATE_CHECK_AT] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setViewStyle(style: ViewStyle) {
        context.dataStore.edit { it[Keys.VIEW_STYLE] = style.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setCategoriesSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.CATEGORIES_SEEDED] = seeded }
    }

    suspend fun setCategoriesV2Done(done: Boolean) {
        context.dataStore.edit { it[Keys.CATEGORIES_V2_DONE] = done }
    }

    suspend fun setLastUpdateCheckAt(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK_AT] = millis }
    }
}
