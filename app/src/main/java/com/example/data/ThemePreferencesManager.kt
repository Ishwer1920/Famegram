package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.fameGramThemeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "famegram_theme_preferences"
)

/**
 * Persists and observes the user's selected [ThemeMode] across app launches via Jetpack DataStore.
 * Default theme is [ThemeMode.OBSIDIAN_BLACK] (Dark Liquid Glass).
 */
class ThemePreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("selected_theme_mode")
    }

    val themeModeFlow: Flow<ThemeMode> = context.fameGramThemeDataStore.data
        .map { prefs ->
            ThemeMode.fromId(prefs[Keys.THEME_MODE])
        }
        .catch {
            emit(ThemeMode.OBSIDIAN_BLACK)
        }

    suspend fun getThemeMode(): ThemeMode = themeModeFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.fameGramThemeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    suspend fun setThemeModeById(id: String?) {
        setThemeMode(ThemeMode.fromId(id))
    }
}
