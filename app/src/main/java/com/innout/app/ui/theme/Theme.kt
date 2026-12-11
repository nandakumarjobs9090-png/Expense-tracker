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

// Tinted slate-obsidian & calmed cobalt palette (no pure white, black, or neon blue)
private val SlateObsidian = Color(0xFF11161F)
private val SlateCardDark = Color(0xFF161C26)
private val SlatePanelDark = Color(0xFF1D2532)
private val SlateTrackDark = Color(0xFF242E3E)
private val SlateBorderDark = Color(0xFF2B374A)

private val CobaltCalm = Color(0xFF3E68B8)
private val CobaltSoft = Color(0xFF688EDB)
private val CreditSteel = Color(0xFF6A97DF)

private val MistBg = Color(0xFFEDF1F6)
private val MistCard = Color(0xFFF9FAFD)
private val MistPanel = Color(0xFFE5EBF3)
private val MistLine = Color(0xFFD6DFEC)
private val InkSlate = Color(0xFF141C2B)
private val MutedSlate = Color(0xFF606D82)
private val CalmIncomeLight = Color(0xFF2A8C64)
private val CalmExpenseLight = Color(0xFFC95656)

private val ObsidianCanvas = Color(0xFF0D1117)
private val IceInk = Color(0xFFEAF0F7)
private val IceMuted = Color(0xFF8C99AE)
private val CalmIncomeDark = Color(0xFF4FB885)
private val CalmExpenseDark = Color(0xFFE0736B)
private val SoftShadowBlue = Color(0xFF1B2B4B)

private val LightColors = lightColorScheme(
    primary = CobaltCalm,
    onPrimary = MistCard,
    primaryContainer = Color(0xFFDDE6F5),
    onPrimaryContainer = InkSlate,
    secondary = SlateObsidian,
    onSecondary = IceInk,
    secondaryContainer = Color(0xFFE3EAF5),
    onSecondaryContainer = InkSlate,
    tertiary = CreditSteel,
    onTertiary = MistCard,
    background = MistBg,
    onBackground = InkSlate,
    surface = MistBg,
    onSurface = InkSlate,
    surfaceVariant = MistPanel,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = MistCard,
    surfaceContainerLow = MistCard,
    surfaceContainer = MistCard,
    surfaceContainerHigh = MistPanel,
    outline = Color(0xFFC4D0E2),
    outlineVariant = MistLine,
    error = CalmExpenseLight,
    onError = MistCard,
)

private val DarkColors = darkColorScheme(
    primary = CobaltSoft,
    onPrimary = MistCard,
    primaryContainer = Color(0xFF202D44),
    onPrimaryContainer = Color(0xFFDDE6F5),
    secondary = CobaltSoft,
    onSecondary = MistCard,
    secondaryContainer = Color(0xFF1E283A),
    onSecondaryContainer = Color(0xFFDDE6F5),
    tertiary = CreditSteel,
    onTertiary = MistCard,
    background = ObsidianCanvas,
    onBackground = IceInk,
    surface = ObsidianCanvas,
    onSurface = IceInk,
    surfaceVariant = SlatePanelDark,
    onSurfaceVariant = IceMuted,
    surfaceContainerLowest = SlateObsidian,
    surfaceContainerLow = SlateCardDark,
    surfaceContainer = SlateCardDark,
    surfaceContainerHigh = SlatePanelDark,
    outline = Color(0xFF344156),
    outlineVariant = SlateBorderDark,
    error = CalmExpenseDark,
    onError = Color(0xFF291416),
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

/** Semantic colours and tinted Obsidian Island tokens shared across the app. */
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
    val debitCoral: Color = CalmExpenseDark,
    val creditBlue: Color = CreditSteel,
    val islandBg: Color = SlateObsidian,
    val islandSurface: Color = SlatePanelDark,
    val islandBorder: Color = SlateBorderDark,
    val softShadow: Color = SoftShadowBlue,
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
    income = CalmIncomeLight,
    expense = InkSlate,
    green = CalmIncomeLight,
    blue = CobaltCalm,
    orange = Color(0xFFC48334),
    red = CalmExpenseLight,
    purple = Color(0xFF6B6CB8),
    heroCard = SlateObsidian,
    heroInk = IceInk,
    heroMuted = IceMuted,
    heroAccent = CobaltCalm,
    heroTrack = SlateTrackDark,
    heroBorder = SlateBorderDark,
    softShadow = SoftShadowBlue,
)

private val DarkSemantic = InNOutColors(
    isDark = true,
    income = CalmIncomeDark,
    expense = IceInk,
    green = CalmIncomeDark,
    blue = CobaltSoft,
    orange = Color(0xFFD69A4A),
    red = CalmExpenseDark,
    purple = Color(0xFF8889D4),
    heroCard = SlateObsidian,
    heroInk = IceInk,
    heroMuted = IceMuted,
    heroAccent = CobaltSoft,
    heroTrack = SlateTrackDark,
    heroBorder = SlateBorderDark,
    softShadow = SoftShadowBlue,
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
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF606D82))
