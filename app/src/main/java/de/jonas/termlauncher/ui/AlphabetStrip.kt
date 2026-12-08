package de.jonas.termlauncher.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.jonas.termlauncher.AppEntry
import de.jonas.termlauncher.Palette
import de.jonas.termlauncher.mono
import kotlin.math.max
import kotlin.math.roundToInt

private val RowHeight = 52.dp
private const val MAX_ITEMS = 9

/**
 * Zustand während der Daumen auf der Leiste liegt.
 * [listMode]: Daumen wurde nach links in die Liste gezogen, Buchstabe ist fest.
 */
data class ScrubState(
    val letter: Char,
    val apps: List<AppEntry>,
    val listMode: Boolean,
    val selected: Int,
    val anchorY: Float,
)

/** Oberkante der Liste (in Pixeln, Root-Koordinaten). Leiste und Overlay rechnen identisch. */
private fun listTop(anchorY: Float, count: Int, rowH: Float, rootH: Float): Float {
    val minTop = rowH * 4.5f
    val maxTop = rootH - (count + 2) * rowH
    return (anchorY - count * rowH / 2f).coerceIn(minTop, max(minTop, maxTop))
}

@Composable
fun AlphabetStrip(
    apps: List<AppEntry>,
    p: Palette,
    activeLetter: Char?,
    onScrub: (ScrubState?) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    /** Mehrere Apps unter dem Buchstaben: Liste nach dem Loslassen offen halten. */
    onPin: (ScrubState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groups = remember(apps) { apps.groupBy { it.letter }.mapValues { it.value.take(MAX_ITEMS) }.toSortedMap() }
    val letters = remember(groups) { groups.keys.toList() }
    val view = LocalView.current
    val density = LocalDensity.current
    val rowH = with(density) { RowHeight.toPx() }
    val listThreshold = with(density) { 20.dp.toPx() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val scrub by rememberUpdatedState(onScrub)
    val launch by rememberUpdatedState(onLaunch)
    val pin by rememberUpdatedState(onPin)

    fun tick() = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

    Column(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight(0.72f)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(groups) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var state: ScrubState? = null

                    fun update(pos: Offset) {
                        if (letters.isEmpty()) return
                        val prev = state
                        val wantsList = pos.x < -listThreshold
                        state = if (wantsList && prev != null) {
                            val top = listTop(prev.anchorY, prev.apps.size, rowH, view.height.toFloat())
                            // Außerhalb der Einträge = keine Auswahl (Loslassen bricht ab)
                            val rel = origin.y + pos.y - top
                            val sel = if (rel < 0) -1 else (rel / rowH).toInt().let { if (it > prev.apps.lastIndex) -1 else it }
                            if (sel != prev.selected) tick()
                            prev.copy(listMode = true, selected = sel)
                        } else {
                            val i = (pos.y / size.height * letters.size).toInt().coerceIn(0, letters.lastIndex)
                            val l = letters[i]
                            if (prev?.letter != l) tick()
                            ScrubState(l, groups.getValue(l), false, -1, origin.y + pos.y)
                        }
                        scrub(state)
                    }

                    update(down.position)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        update(change.position)
                        change.consume()
                    }
                    // Starten nur, wenn der Finger auf einer App losgelassen wird.
                    // Auf der Leiste losgelassen: Liste bleibt offen zum Antippen.
                    state?.let { s ->
                        if (s.listMode) s.apps.getOrNull(s.selected)?.let(launch)
                        else pin(s.copy(selected = -1))
                    }
                    scrub(null)
                }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { l ->
            val on = l == activeLetter
            T(
                l.toString(),
                if (on) p.accent else p.muted,
                mono(if (on) 14.sp else 11.sp, if (on) FontWeight.Medium else FontWeight.Normal),
            )
        }
    }
}

/**
 * [pinned] = Liste bleibt nach dem Loslassen offen: Apps antippen, daneben tippen schließt.
 */
@Composable
fun ScrubOverlay(
    s: ScrubState,
    p: Palette,
    pinned: Boolean = false,
    onSelect: (AppEntry) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val rowH = with(density) { RowHeight.toPx() }
    val top = listTop(s.anchorY, s.apps.size, rowH, view.height.toFloat())

    val base = Modifier.fillMaxSize().background(p.bg.copy(alpha = 0.95f))
    Box(if (pinned) base.tap(onDismiss) else base) {
        T(
            s.letter.toString(),
            p.accent,
            mono(96.sp, FontWeight.Light),
            Modifier.statusBarsPadding().padding(start = 22.dp, top = 32.dp),
        )
        Column(
            Modifier
                .offset { IntOffset(0, top.roundToInt()) }
                .padding(start = 22.dp, end = 64.dp)
                .fillMaxWidth()
        ) {
            s.apps.forEachIndexed { i, app ->
                val sel = i == s.selected
                val row = Modifier
                    .height(RowHeight)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (sel) p.sel else Color.Transparent)
                Row(
                    (if (pinned) row.tap { onSelect(app) } else row).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    T(if (sel) "❯ " else "  ", p.accent, mono(18.sp))
                    T(app.label, if (sel || pinned) p.fg else p.muted, mono(18.sp))
                }
            }
            val hint = when {
                pinned -> "// antippen zum starten · daneben tippen schließt"
                s.listMode && s.selected < 0 -> "// loslassen bricht ab"
                !s.listMode -> "// loslassen → auswählen"
                else -> null
            }
            if (hint != null) T(hint, p.muted, mono(12.sp), Modifier.padding(start = 10.dp, top = 8.dp))
        }
    }
}
