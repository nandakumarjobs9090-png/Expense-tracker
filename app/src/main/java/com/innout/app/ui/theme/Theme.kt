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

// Obsidian & Sapphire Island design tokens (no green UI chrome)
private val ObsidianDeep = Color(0xFF0A0C0E)
private val ObsidianCard = Color(0xFF0F1217)
private val ObsidianPanel = Color(0xFF171B23)
private val ObsidianTrack = Color(0xFF1D222B)
private val ObsidianBorder = Color(0xFF242A34)

private val SapphireBlue = Color(0xFF2B6CF6)
private val SapphireBright = Color(0xFF4B85FF)
private val CreditSky = Color(0xFF60A5FA)

private val LightBg = Color(0xFFEDF1F7)
private val LightPanel = Color(0xFFE3E9F2)
private val LightLine = Color(0xFFD8E0EB)
private val LightInk = Color(0xFF0E131B)
private val LightMuted = Color(0xFF5D687A)
private val LightIncome = Color(0xFF16A34A)
private val LightExpense = Color(0xFFE5484D)

private val DarkBg = Color(0xFF050709)
private val DarkInk = Color(0xFFF2F5F9)
private val DarkMuted = Color(0xFF8E98A8)
private val DarkIncome = Color(0xFF3DDC84)
private val DarkExpense = Color(0xFFFF6B5E)

private val LightColors = lightColorScheme(
    primary = SapphireBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FE),
    onPrimaryContainer = Color(0xFF0E1B38),
    secondary = ObsidianDeep,
    onSecondary = DarkInk,
    secondaryContainer = Color(0xFFE2E9F7),
    onSecondaryContainer = Color(0xFF0E1B38),
    tertiary = CreditSky,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightInk,
    surface = LightBg,
    onSurface = LightInk,
    surfaceVariant = LightPanel,
    onSurfaceVariant = LightMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = LightPanel,
    outline = Color(0xFFC2CDDD),
    outlineVariant = LightLine,
    error = LightExpense,
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = SapphireBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF192B4D),
    onPrimaryContainer = Color(0xFFDCE7FE),
    secondary = SapphireBright,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1A2438),
    onSecondaryContainer = Color(0xFFDCE7FE),
    tertiary = CreditSky,
    onTertiary = Color.White,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkBg,
    onSurface = DarkInk,
    surfaceVariant = ObsidianPanel,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianCard,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianPanel,
    outline = Color(0xFF313949),
    outlineVariant = ObsidianBorder,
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

/** Semantic colours and Obsidian Island tokens shared across the app. */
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
    val islandBg: Color = ObsidianDeep,
    val islandSurface: Color = ObsidianPanel,
    val islandBorder: Color = ObsidianBorder,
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
    expense = LightInk,
    green = LightIncome,
    blue = SapphireBlue,
    orange = Color(0xFFD97706),
    red = LightExpense,
    purple = Color(0xFF6366F1),
    heroCard = ObsidianDeep,
    heroInk = DarkInk,
    heroMuted = DarkMuted,
    heroAccent = SapphireBright,
    heroTrack = ObsidianTrack,
    heroBorder = ObsidianBorder,
)

private val DarkSemantic = InNOutColors(
    isDark = true,
    income = DarkIncome,
    expense = DarkInk,
    green = DarkIncome,
    blue = SapphireBright,
    orange = Color(0xFFF59E0B),
    red = DarkExpense,
    purple = Color(0xFF818CF8),
    heroCard = ObsidianDeep,
    heroInk = DarkInk,
    heroMuted = DarkMuted,
    heroAccent = SapphireBright,
    heroTrack = ObsidianTrack,
    heroBorder = ObsidianBorder,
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
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF5D687A))
