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
    val theme: String = "tokyo",
    val user: String = "jonas",
    val favorites: List<String> = emptyList(),
    val strip: Boolean = true,
    /** true, solange noch nie Favoriten gespeichert wurden */
    val firstRun: Boolean = false,
)

class Prefs(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val user = stringPreferencesKey("user")
        val favorites = stringPreferencesKey("favorites")
        val strip = booleanPreferencesKey("strip")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        Settings(
            theme = p[Keys.theme] ?: "tokyo",
            user = p[Keys.user] ?: "jonas",
            favorites = p.favorites(),
            strip = p[Keys.strip] ?: true,
            firstRun = p[Keys.favorites] == null,
        )
    }

    suspend fun setTheme(id: String) = context.dataStore.edit { it[Keys.theme] = id }
    suspend fun setUser(name: String) = context.dataStore.edit { it[Keys.user] = name }
    suspend fun setStrip(on: Boolean) = context.dataStore.edit { it[Keys.strip] = on }

    suspend fun updateFavorites(transform: (List<String>) -> List<String>) =
        context.dataStore.edit { p -> p[Keys.favorites] = transform(p.favorites()).joinToString(SEP) }

    private fun Preferences.favorites(): List<String> =
        this[Keys.favorites]?.split(SEP)?.filter { it.isNotBlank() } ?: emptyList()

    private companion object {
        const val SEP = "\n"
    }
}
