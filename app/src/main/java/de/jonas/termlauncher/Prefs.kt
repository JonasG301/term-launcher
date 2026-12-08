package de.jonas.termlauncher

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "launcher")

data class Settings(
    val theme: String = "patina",
    val favorites: List<String> = emptyList(),
    val strip: Boolean = true,
    val marble: Boolean = true,
    /** Hintergrundbild automatisch an das Theme anpassen */
    val wallSync: Boolean = true,
    /** Theme, für das das Hintergrundbild zuletzt gesetzt wurde */
    val wallTheme: String? = null,
    /** true, solange noch nie Favoriten gespeichert wurden */
    val firstRun: Boolean = false,
)

class Prefs(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val favorites = stringPreferencesKey("favorites")
        val strip = booleanPreferencesKey("strip")
        val marble = booleanPreferencesKey("marble")
        val wallSync = booleanPreferencesKey("wall_sync")
        val wallTheme = stringPreferencesKey("wall_theme")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            theme = p[Keys.theme] ?: "patina",
            favorites = p.favorites(),
            strip = p[Keys.strip] ?: true,
            marble = p[Keys.marble] ?: true,
            wallSync = p[Keys.wallSync] ?: true,
            wallTheme = p[Keys.wallTheme],
            firstRun = p[Keys.favorites] == null,
        )
    }

    suspend fun setTheme(id: String) = context.dataStore.edit { it[Keys.theme] = id }
    suspend fun setStrip(on: Boolean) = context.dataStore.edit { it[Keys.strip] = on }
    suspend fun setMarble(on: Boolean) = context.dataStore.edit { it[Keys.marble] = on }
    suspend fun setWallSync(on: Boolean) = context.dataStore.edit {
        it[Keys.wallSync] = on
        if (on) it.remove(Keys.wallTheme) // erzwingt neues Setzen
    }
    suspend fun setWallTheme(id: String) = context.dataStore.edit { it[Keys.wallTheme] = id }

    suspend fun updateFavorites(transform: (List<String>) -> List<String>) =
        context.dataStore.edit { p -> p[Keys.favorites] = transform(p.favorites()).joinToString(SEP) }

    private fun Preferences.favorites(): List<String> =
        this[Keys.favorites]?.split(SEP)?.filter { it.isNotBlank() } ?: emptyList()

    private companion object {
        const val SEP = "\n"
    }
}
