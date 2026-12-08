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
    /** Punktfarbe des geditherten Marmors */
    val dither: Color,
    /** Linien und gedämpfte Nummern */
    val faint: Color,
)

object Palettes {
    val patina = Palette(
        "patina", Color(0xFF0E1311), Color(0xFFDFE6DC), Color(0xFF6B7A6E),
        Color(0xFF7FC4A8), Color(0xFFA3B886), Color(0xFF18211D), Color(0xFFD98C7A),
        Color(0xFF5F806E), Color(0xFF4D5A51),
    )
    val moos = Palette(
        "moos", Color(0xFF101410), Color(0xFFE2E6D8), Color(0xFF6E7863),
        Color(0xFFB5C98A), Color(0xFF8FB89A), Color(0xFF1C2219), Color(0xFFD99A7A),
        Color(0xFF6A7A55), Color(0xFF4F5847),
    )
    val tokyo = Palette(
        "tokyo", Color(0xFF1A1B26), Color(0xFFC0CAF5), Color(0xFF565F89),
        Color(0xFF7AA2F7), Color(0xFF9ECE6A), Color(0xFF283457), Color(0xFFF7768E),
        Color(0xFF3B4261), Color(0xFF414868),
    )
    val mono = Palette(
        "mono", Color(0xFF000000), Color(0xFFE6E6E6), Color(0xFF6B6B6B),
        Color(0xFFFFFFFF), Color(0xFFB0B0B0), Color(0xFF1C1C1C), Color(0xFFFF5F5F),
        Color(0xFF555555), Color(0xFF3A3A3A),
    )

    val all = listOf(patina, moos, tokyo, mono)
    fun byId(id: String?): Palette = all.firstOrNull { it.id == id } ?: patina
}

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_light, FontWeight.Light),
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

val Fraunces = FontFamily(Font(R.font.fraunces_light, FontWeight.Light))

fun mono(size: TextUnit, weight: FontWeight = FontWeight.Normal, letterSpacing: TextUnit = 0.sp) =
    TextStyle(fontFamily = JetBrainsMono, fontSize = size, fontWeight = weight, letterSpacing = letterSpacing)

fun serif(size: TextUnit, letterSpacing: TextUnit = 0.sp) =
    TextStyle(fontFamily = Fraunces, fontSize = size, fontWeight = FontWeight.Light, letterSpacing = letterSpacing)
