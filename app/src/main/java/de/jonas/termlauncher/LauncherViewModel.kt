package de.jonas.termlauncher

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val ctx: Application get() = getApplication()
    private val repo = AppRepository(app)
    private val prefs = Prefs(app)

    val apps: StateFlow<List<AppEntry>> = repo.apps
    val settings: StateFlow<Settings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    var input by mutableStateOf(TextFieldValue(""))
    var expandedKey by mutableStateOf<String?>(null)
    var output by mutableStateOf<String?>(null)
        private set
    var isDefaultLauncher by mutableStateOf(true)
        private set
    /** Zählt hoch, wenn die UI Fokus und Tastatur zurücksetzen soll. */
    var resetTick by mutableIntStateOf(0)
        private set

    private var outputJob: Job? = null

    init {
        repo.start(viewModelScope)
        viewModelScope.launch {
            combine(repo.apps, prefs.settings) { a, s -> a to s }.collect { (apps, s) ->
                if (s.firstRun && apps.isNotEmpty()) {
                    val defaults = DEFAULT_FAVORITES.mapNotNull { pkg ->
                        apps.firstOrNull { it.component.packageName == pkg }?.key
                    }
                    prefs.updateFavorites { defaults }
                }
            }
        }
    }

    override fun onCleared() = repo.stop()

    fun onResume() {
        isDefaultLauncher = SystemActions.isDefaultLauncher(ctx)
    }

    fun reset() {
        input = TextFieldValue("")
        expandedKey = null
        resetTick++
    }

    fun launch(app: AppEntry) {
        if (!repo.launch(app)) say("start fehlgeschlagen: ${app.label}")
    }

    fun openInfo(app: AppEntry) = repo.openInfo(app)
    fun uninstall(app: AppEntry) = repo.uninstall(app)

    fun toggleFavorite(app: AppEntry) = viewModelScope.launch {
        prefs.updateFavorites { favs -> if (app.key in favs) favs - app.key else favs + app.key }
        expandedKey = null
    }

    fun moveFavoriteUp(app: AppEntry) = viewModelScope.launch {
        prefs.updateFavorites { favs ->
            val i = favs.indexOf(app.key)
            if (i <= 0) favs else favs.toMutableList().apply { add(i - 1, removeAt(i)) }
        }
    }

    /** Enter auf der Tastatur: Befehl ausführen oder besten Treffer starten. */
    fun submit() {
        val q = input.text.trim()
        when {
            q.isEmpty() -> Unit
            q.startsWith(":") -> {
                // ":th" ohne Argument → passenden Befehl vervollständigen
                val name = q.removePrefix(":").substringBefore(' ')
                val partial = Commands.all.none { it.name == name } && !q.contains(' ')
                val match = if (partial) Commands.matching(q).firstOrNull() else null
                if (match != null) pickCommand(match) else { say(run(q)); reset() }
            }
            else -> {
                val top = Search.apps(apps.value, q).firstOrNull()
                if (top != null) launch(top) else say("keine treffer: $q")
            }
        }
    }

    fun pickCommand(cmd: Command) {
        if (cmd.needsArg) {
            val text = ":${cmd.name} "
            input = TextFieldValue(text, androidx.compose.ui.text.TextRange(text.length))
        } else {
            say(run(cmd.usage)); reset()
        }
    }

    private fun run(raw: String): String {
        val parts = raw.removePrefix(":").trim().split(Regex("\\s+"))
        val cmd = parts.first().lowercase()
        val arg = parts.drop(1).joinToString(" ").trim()
        return when (cmd) {
            "theme" -> {
                val p = Palettes.all.firstOrNull { it.id == arg.lowercase() }
                if (p == null) "themes: ${Palettes.all.joinToString(" ") { it.id }}"
                else { viewModelScope.launch { prefs.setTheme(p.id) }; "theme → ${p.id}" }
            }
            "timer" -> {
                val min = arg.toIntOrNull()
                when {
                    min == null || min !in 1..1440 -> "nutzung: :timer <min>"
                    SystemActions.setTimer(ctx, min) -> "timer: $min min"
                    else -> "keine uhr-app gefunden"
                }
            }
            "wlan" -> { SystemActions.wifi(ctx); "wlan" }
            "bt" -> { SystemActions.bluetooth(ctx); "bluetooth" }
            "settings" -> { SystemActions.settings(ctx); "einstellungen" }
            "launcher" -> { SystemActions.chooseLauncher(ctx); "launcher wählen" }
            "name" -> if (arg.isBlank()) "nutzung: :name <name>"
                else { viewModelScope.launch { prefs.setUser(arg.lowercase()) }; "hallo ${arg.lowercase()}" }
            "strip" -> when (arg.lowercase()) {
                "on" -> { viewModelScope.launch { prefs.setStrip(true) }; "leiste an" }
                "off" -> { viewModelScope.launch { prefs.setStrip(false) }; "leiste aus" }
                else -> "nutzung: :strip <on|off>"
            }
            else -> "unbekannt: $cmd · tippe : für alle befehle"
        }
    }

    private fun say(text: String) {
        output = text
        outputJob?.cancel()
        outputJob = viewModelScope.launch { delay(4000); output = null }
    }

    private companion object {
        val DEFAULT_FAVORITES = listOf(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.google.android.GoogleCamera",
            "com.android.chrome",
            "com.google.android.apps.maps",
        )
    }
}
