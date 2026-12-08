package de.jonas.termlauncher.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.jonas.termlauncher.AppEntry
import de.jonas.termlauncher.Commands
import de.jonas.termlauncher.LauncherViewModel
import de.jonas.termlauncher.Palette
import de.jonas.termlauncher.Palettes
import de.jonas.termlauncher.Search
import de.jonas.termlauncher.SystemActions
import de.jonas.termlauncher.mono
import de.jonas.termlauncher.serif
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MAX_RESULTS = 6
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dateFmt = DateTimeFormatter.ofPattern("EEEE · dd MMM", Locale.GERMAN)

@Composable
fun LauncherScreen(vm: LauncherViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val p = Palettes.byId(settings.theme)

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var scrub by remember { mutableStateOf<ScrubState?>(null) }
    var pinned by remember { mutableStateOf<ScrubState?>(null) }

    LaunchedEffect(vm.resetTick) {
        focusManager.clearFocus()
        keyboard?.hide()
        pinned = null
    }

    BackHandler {
        when {
            pinned != null -> pinned = null
            vm.expandedKey != null -> vm.expandedKey = null
            vm.input.text.isNotEmpty() -> vm.reset()
            else -> { focusManager.clearFocus(); keyboard?.hide() }
        }
    }

    val query = vm.input.text
    val favorites = remember(apps, settings.favorites) {
        settings.favorites.mapNotNull { key -> apps.firstOrNull { it.key == key } }
    }
    val results = remember(apps, query) { Search.apps(apps, query) }
    val ghost = Search.ghost(query, results.firstOrNull())

    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 22.dp, end = if (settings.strip) 60.dp else 22.dp, top = 28.dp, bottom = 4.dp)
        ) {
            ClockBlock(p, vm.output, vm.isDefaultLauncher)
            if (settings.marble) DitherMarble(p, Modifier.padding(top = 20.dp))

            // Freie Fläche: hoch = Suche, runter = Benachrichtigungen, tippen = Tastatur zu
            GestureArea(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onSwipeUp = { focusRequester.requestFocus(); keyboard?.show() },
                onSwipeDown = { SystemActions.expandNotifications(context) },
                onTap = { focusManager.clearFocus(); vm.expandedKey = null },
            )

            val label = when {
                query.startsWith(":") -> "01 // befehle"
                query.isNotBlank() -> "01 // treffer"
                else -> "01 // favoriten"
            }
            T(label.uppercase(Locale.GERMAN), p.muted, mono(10.sp, letterSpacing = 1.sp), Modifier.padding(start = 2.dp, bottom = 6.dp))

            when {
                query.startsWith(":") -> CommandList(query, p) { vm.pickCommand(it) }
                query.isNotBlank() -> AppList(
                    list = results.take(MAX_RESULTS),
                    favorites = settings.favorites,
                    highlightFirst = true,
                    vm = vm,
                    p = p,
                    empty = "keine treffer",
                )
                else -> AppList(
                    list = favorites,
                    favorites = settings.favorites,
                    highlightFirst = false,
                    vm = vm,
                    p = p,
                    empty = "lange drücken → [+fav] · oder :fav <app>",
                )
            }

            Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(p.sel))
            Prompt(
                value = vm.input,
                onValueChange = { vm.input = it; vm.expandedKey = null },
                ghost = ghost,
                p = p,
                focusRequester = focusRequester,
                onSubmit = { vm.submit() },
            )
        }

        val liveScrub = scrub
        val pinnedScrub = pinned
        when {
            liveScrub != null -> ScrubOverlay(liveScrub, p)
            pinnedScrub != null -> ScrubOverlay(
                pinnedScrub, p,
                pinned = true,
                onSelect = { pinned = null; vm.launch(it) },
                onDismiss = { pinned = null },
            )
        }

        if (settings.strip) {
            AlphabetStrip(
                apps = apps,
                p = p,
                activeLetter = (scrub ?: pinned)?.letter,
                onScrub = { scrub = it; if (it != null) pinned = null },
                onLaunch = { vm.launch(it) },
                onPin = { pinned = it },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    // Abstand zur Zurück-Geste am rechten Rand
                    .windowInsetsPadding(WindowInsets.systemGestures.only(WindowInsetsSides.End))
                    .padding(end = 2.dp),
            )
        }
    }
}

@Composable
private fun ClockBlock(p: Palette, output: String?, isDefault: Boolean) {
    val context = LocalContext.current
    val now by rememberNow()
    val battery = rememberBattery()
    val zoned = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
    val alarm = remember(now) { SystemActions.nextAlarm(context) }
    val small = mono(12.sp)
    val info = mono(11.sp, letterSpacing = 1.sp)

    // Uhr in Serifenschrift, Doppelpunkt in Akzentfarbe
    val time = zoned.format(timeFmt)
    BasicText(
        buildAnnotatedString {
            append(time.substring(0, 2))
            withStyle(SpanStyle(color = p.accent)) { append(":") }
            append(time.substring(3))
        },
        style = serif(76.sp, letterSpacing = (-2).sp).copy(color = p.fg),
        modifier = Modifier.tap { SystemActions.openAlarms(context) },
    )
    Spacer(Modifier.height(10.dp))

    // Infozeile: DIENSTAG · 08 DEZ · WECKER 06:30 · 87%
    Row {
        val date = zoned.format(dateFmt).uppercase(Locale.GERMAN).removeSuffix(".")
        T(date, p.muted, info, Modifier.tap { SystemActions.openCalendar(context) })
        if (alarm != null) {
            T(" · " + alarm.uppercase(Locale.GERMAN), p.muted, info, Modifier.tap { SystemActions.openAlarms(context) })
        }
        if (battery.percent >= 0) {
            val color = if (battery.percent <= 15 && !battery.charging) p.warn else p.accent2
            T(" · ", p.muted, info)
            T((if (battery.charging) "↑" else "") + "${battery.percent}%", color, info)
        }
    }
    if (!isDefault) {
        T("// :launcher → als standard festlegen", p.warn, small, Modifier.padding(top = 3.dp).tap { SystemActions.chooseLauncher(context) })
    }
    if (output != null) {
        T("// $output", p.accent, small, Modifier.padding(top = 3.dp), maxLines = 2)
    }
}

@Composable
private fun GestureArea(
    modifier: Modifier,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onTap: () -> Unit,
) {
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    Box(
        modifier
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -threshold) onSwipeUp()
                        else if (total > threshold) onSwipeDown()
                    },
                    onVerticalDrag = { change, amount -> total += amount; change.consume() },
                )
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }
    )
}

@Composable
private fun AppList(
    list: List<AppEntry>,
    favorites: List<String>,
    highlightFirst: Boolean,
    vm: LauncherViewModel,
    p: Palette,
    empty: String,
) {
    if (list.isEmpty()) {
        T("// $empty", p.muted, mono(12.sp), Modifier.padding(horizontal = 10.dp, vertical = 9.dp))
        return
    }
    Column {
        list.forEachIndexed { i, app ->
            AppRow(
                index = i + 1,
                label = app.label,
                p = p,
                highlighted = highlightFirst && i == 0,
                onClick = { vm.launch(app) },
                onLongClick = { vm.expandedKey = if (vm.expandedKey == app.key) null else app.key },
            )
            if (vm.expandedKey == app.key) {
                val favIndex = favorites.indexOf(app.key)
                Row(
                    Modifier.padding(start = 48.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ActionText(if (favIndex >= 0) "[-fav]" else "[+fav]", p.accent) { vm.toggleFavorite(app) }
                    if (favIndex > 0) ActionText("[↑]", p.accent) { vm.moveFavoriteUp(app) }
                    if (favIndex in 0 until favorites.lastIndex) ActionText("[↓]", p.accent) { vm.moveFavoriteDown(app) }
                    ActionText("[info]", p.fg) { vm.openInfo(app); vm.expandedKey = null }
                    ActionText("[löschen]", p.warn) { vm.uninstall(app); vm.expandedKey = null }
                }
            }
        }
    }
}

@Composable
private fun CommandList(query: String, p: Palette, onPick: (de.jonas.termlauncher.Command) -> Unit) {
    val matches = remember(query) { Commands.matching(query) }
    if (matches.isEmpty()) {
        T("// unbekannter befehl", p.muted, mono(12.sp), Modifier.padding(horizontal = 10.dp, vertical = 9.dp))
        return
    }
    Column {
        matches.forEachIndexed { i, cmd ->
            AppRow(
                index = i + 1,
                label = cmd.usage,
                sublabel = cmd.help,
                p = p,
                highlighted = i == 0 && query.length > 1,
                onClick = { onPick(cmd) },
                onLongClick = { onPick(cmd) },
            )
        }
    }
}
