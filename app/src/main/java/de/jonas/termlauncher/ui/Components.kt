package de.jonas.termlauncher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import de.jonas.termlauncher.Palette
import de.jonas.termlauncher.mono
import kotlinx.coroutines.delay

/** Text in Monospace mit Farbe; dünne Hülle um BasicText. */
@Composable
fun T(
    text: String,
    color: Color,
    style: TextStyle = mono(15.sp),
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    BasicText(
        text = text,
        style = style.copy(color = color),
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Klickbar ohne Ripple. */
fun Modifier.tap(onClick: () -> Unit): Modifier = this.then(
    Modifier.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)
)

@Composable
fun BlinkCursor(color: Color) {
    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 1000
                1f at 0
                1f at 500
                0f at 501
                0f at 1000
            }
        ),
        label = "alpha",
    )
    Box(
        Modifier
            .padding(start = 1.dp)
            .size(width = 9.dp, height = 18.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(color)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    index: Int,
    label: String,
    p: Palette,
    highlighted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    sublabel: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (highlighted) p.sel else Color.Transparent)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(index.toString().padStart(2, '0'), if (highlighted) p.accent else p.faint)
        Spacer(Modifier.width(12.dp))
        Column {
            T(label, p.fg)
            if (sublabel != null) T(sublabel, p.muted, mono(12.sp), Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
fun ActionText(text: String, color: Color, onClick: () -> Unit) {
    T(text, color, mono(13.sp), Modifier.tap(onClick).padding(vertical = 6.dp))
}

data class Battery(val percent: Int, val charging: Boolean)

@Composable
fun rememberBattery(): Battery {
    val context = LocalContext.current
    var battery by remember { mutableStateOf(Battery(-1, false)) }
    DisposableEffect(context) {
        fun parse(i: Intent): Battery {
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            return Battery(level * 100 / scale, charging)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                battery = parse(intent)
            }
        }
        val sticky = ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        sticky?.let { battery = parse(it) }
        onDispose { context.unregisterReceiver(receiver) }
    }
    return battery
}

/** Aktuelle Zeit, aktualisiert sich zum Minutenwechsel. */
@Composable
fun rememberNow(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(60_000 - value % 60_000 + 50)
    }
}
