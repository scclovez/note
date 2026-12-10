package com.scclovez.note.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scclovez.note.data.model.LayoutMode
import com.scclovez.note.data.model.NoteSortOrder
import com.scclovez.note.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sparknote_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val layoutMode: LayoutMode = LayoutMode.STAGGERED_GRID,
    val sortOrder: NoteSortOrder = NoteSortOrder.UPDATED_DESC,
    val sinkCompletedChecklist: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val SINK_COMPLETED = booleanPreferencesKey("sink_completed_checklist")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            layoutMode = LayoutMode.fromName(prefs[Keys.LAYOUT_MODE]),
            sortOrder = NoteSortOrder.fromName(prefs[Keys.SORT_ORDER]),
            sinkCompletedChecklist = prefs[Keys.SINK_COMPLETED] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setLayoutMode(mode: LayoutMode) {
        context.dataStore.edit { it[Keys.LAYOUT_MODE] = mode.name }
    }

    suspend fun setSortOrder(order: NoteSortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setSinkCompletedChecklist(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SINK_COMPLETED] = enabled }
    }
}
