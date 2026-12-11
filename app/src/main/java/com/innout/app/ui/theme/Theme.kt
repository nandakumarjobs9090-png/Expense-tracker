package com.innout.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.innout.app.data.AppTheme
import com.innout.app.data.Tone

// Island & Website design tokens
private val ForestDeep = Color(0xFF0A0D0C)
private val ForestHeroDark = Color(0xFF101513)
private val ForestTrack = Color(0xFF1C2320)
private val ForestBorder = Color(0xFF232B27)
private val ForestBorderDark = Color(0xFF28332D)
private val EmeraldPrimary = Color(0xFF0A6B43)
private val LimeAccent = Color(0xFFB8F27C)

private val LightBg = Color(0xFFF3F6F4)
private val LightPanel = Color(0xFFE7EDE9)
private val LightLine = Color(0xFFDCE4DF)
private val LightMuted = Color(0xFF5A6B62)
private val LightIncome = Color(0xFF12B76A)
private val LightExpense = Color(0xFFE8483C)

private val DarkBg = Color(0xFF060807)
private val DarkCard = Color(0xFF101412)
private val DarkPanel = Color(0xFF171D1A)
private val DarkLine = Color(0xFF212924)
private val DarkInk = Color(0xFFEFF4F0)
private val DarkMuted = Color(0xFF919D96)
private val DarkIncome = Color(0xFF3DDC84)
private val DarkExpense = Color(0xFFFF6B5E)
private val CreditSky = Color(0xFF60A5FA)

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F3BC),
    onPrimaryContainer = ForestDeep,
    secondary = ForestDeep,
    onSecondary = DarkInk,
    secondaryContainer = Color(0xFFE2F5CE),
    onSecondaryContainer = ForestDeep,
    tertiary = LimeAccent,
    onTertiary = ForestDeep,
    background = LightBg,
    onBackground = ForestDeep,
    surface = LightBg,
    onSurface = ForestDeep,
    surfaceVariant = LightPanel,
    onSurfaceVariant = LightMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = LightPanel,
    outline = Color(0xFFC5D2C8),
    outlineVariant = LightLine,
    error = LightExpense,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = LimeAccent,
    onPrimary = ForestDeep,
    primaryContainer = ForestBorder,
    onPrimaryContainer = LimeAccent,
    secondary = DarkIncome,
    onSecondary = Color(0xFF07140D),
    secondaryContainer = ForestTrack,
    onSecondaryContainer = LimeAccent,
    tertiary = DarkIncome,
    onTertiary = ForestDeep,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkBg,
    onSurface = DarkInk,
    surfaceVariant = DarkPanel,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = Color(0xFF07140D),
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = ForestHeroDark,
    outline = ForestBorderDark,
    outlineVariant = DarkLine,
    error = DarkExpense,
    onError = Color(0xFF2A0905),
)

private val InNOutTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum",
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
)

/** Semantic colours and hero tokens aligned with the IN N OUT web palette. */
@Immutable
data class InNOutColors(
    val isDark: Boolean,
    val income: Color,
    val expense: Color,
    val green: Color,
    val blue: Color,
    val orange: Color,
    val red: Color,
    val purple: Color,
    val heroCard: Color,
    val heroInk: Color,
    val heroMuted: Color,
    val heroAccent: Color,
    val heroTrack: Color,
    val heroBorder: Color,
    val debitCoral: Color = DarkExpense,
    val creditBlue: Color = CreditSky,
    val islandBg: Color = Color(0xFF0A0C0E),
    val islandSurface: Color = Color(0xFF15181C),
    val islandBorder: Color = Color(0xFF252A30),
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
    isDark = false,
    income = LightIncome,
    expense = ForestDeep,
    green = LightIncome,
    blue = EmeraldPrimary,
    orange = Color(0xFFD97706),
    red = LightExpense,
    purple = ForestBorderDark,
    heroCard = ForestDeep,
    heroInk = DarkInk,
    heroMuted = DarkMuted,
    heroAccent = LimeAccent,
    heroTrack = ForestTrack,
    heroBorder = ForestBorder,
)

private val DarkSemantic = InNOutColors(
    isDark = true,
    income = DarkIncome,
    expense = DarkInk,
    green = DarkIncome,
    blue = LimeAccent,
    orange = Color(0xFFF59E0B),
    red = DarkExpense,
    purple = Color(0xFF7DD3A7),
    heroCard = ForestHeroDark,
    heroInk = DarkInk,
    heroMuted = DarkMuted,
    heroAccent = LimeAccent,
    heroTrack = ForestTrack,
    heroBorder = ForestBorderDark,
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
            typography = InNOutTypography,
            content = content,
        )
    }
}

fun parseHexColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF5A6B62))
