package com.innout.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.innout.app.data.AppTheme
import com.innout.app.data.Tone

private val Blue = Color(0xFF0A84FF)

private val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E8FF),
    onPrimaryContainer = Color(0xFF001B3E),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF636366),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEFEFF4),
    outlineVariant = Color(0xFFD1D1D6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DA3FF),
    onPrimary = Color(0xFF00305F),
    primaryContainer = Color(0xFF0B3B6E),
    onPrimaryContainer = Color(0xFFD6E8FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    outlineVariant = Color(0xFF3A3A3C),
)

/** Semantic colours that Material's scheme has no slot for (income/expense, budget states, insight tones). */
@Immutable
data class InNOutColors(
    val income: Color,
    val expense: Color,
    val green: Color,
    val blue: Color,
    val orange: Color,
    val red: Color,
    val purple: Color,
) {
    fun tone(tone: Tone): Color = when (tone) {
        Tone.GREEN -> green
        Tone.BLUE -> blue
        Tone.ORANGE -> orange
        Tone.RED -> red
        Tone.PURPLE -> purple
    }
}

private val LightSemantic = InNOutColors(
    income = Color(0xFF248A3D),
    expense = Color(0xFF1C1C1E),
    green = Color(0xFF248A3D),
    blue = Color(0xFF0A84FF),
    orange = Color(0xFFC93400),
    red = Color(0xFFD70015),
    purple = Color(0xFF8944AB),
)

private val DarkSemantic = InNOutColors(
    income = Color(0xFF30D158),
    expense = Color(0xFFF2F2F7),
    green = Color(0xFF30D158),
    blue = Color(0xFF64B5FF),
    orange = Color(0xFFFF9F0A),
    red = Color(0xFFFF6961),
    purple = Color(0xFFBF5AF2),
)

val LocalInNOutColors = staticCompositionLocalOf { LightSemantic }

object InNOutTheme {
    val colors: InNOutColors
        @Composable get() = LocalInNOutColors.current
}

@Composable
fun InNOutTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val dark = when (theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalInNOutColors provides if (dark) DarkSemantic else LightSemantic,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            content = content,
        )
    }
}

fun parseHexColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF8E8E93))
