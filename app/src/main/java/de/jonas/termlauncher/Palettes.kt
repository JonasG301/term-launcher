package de.jonas.termlauncher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

data class Palette(
    val id: String,
    val bg: Color,
    val fg: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val sel: Color,
    val warn: Color,
)

object Palettes {
    val tokyo = Palette(
        "tokyo", Color(0xFF1A1B26), Color(0xFFC0CAF5), Color(0xFF565F89),
        Color(0xFF7AA2F7), Color(0xFF9ECE6A), Color(0xFF283457), Color(0xFFF7768E),
    )
    val cat = Palette(
        "cat", Color(0xFF1E1E2E), Color(0xFFCDD6F4), Color(0xFF6C7086),
        Color(0xFFCBA6F7), Color(0xFFA6E3A1), Color(0xFF313244), Color(0xFFF38BA8),
    )
    val gruv = Palette(
        "gruv", Color(0xFF1D2021), Color(0xFFEBDBB2), Color(0xFF7C6F64),
        Color(0xFFFABD2F), Color(0xFFB8BB26), Color(0xFF3C3836), Color(0xFFFB4934),
    )
    val mono = Palette(
        "mono", Color(0xFF000000), Color(0xFFE6E6E6), Color(0xFF6B6B6B),
        Color(0xFFFFFFFF), Color(0xFFB0B0B0), Color(0xFF1C1C1C), Color(0xFFFF5F5F),
    )

    val all = listOf(tokyo, cat, gruv, mono)
    fun byId(id: String?): Palette = all.firstOrNull { it.id == id } ?: tokyo
}

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_light, FontWeight.Light),
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

fun mono(size: TextUnit, weight: FontWeight = FontWeight.Normal, letterSpacing: TextUnit = 0.sp) =
    TextStyle(fontFamily = JetBrainsMono, fontSize = size, fontWeight = weight, letterSpacing = letterSpacing)
