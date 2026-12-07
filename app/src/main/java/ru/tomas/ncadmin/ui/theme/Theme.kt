package ru.tomas.ncadmin.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Дизайн-токены Liquid Glass.
 *
 * Три слоя стекла: [l1] — фон-карточка, [l2] — панель, [strong] — плавающие элементы
 * (навигация, тосты). Настоящего размытия подложки в Compose нет, поэтому стекло
 * держится на полупрозрачности над размытыми световыми пятнами фона, светлой кромке
 * сверху ([borderTop]) и блике ([sheen]); у плавающих слоёв плотность 84–96 %,
 * чтобы текст под ними оставался читаемым.
 */
@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val bg: Color,
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
    val l1: Color,
    val l2: Color,
    val l2Pressed: Color,
    val strong: Color,
    val dialog: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val hair: Color,
    val sheen: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val accent: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val accentText: Color,
    val danger: Color,
    val dangerSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val track: Color,
    val shadow: Color,
    val scrim: Color,
    val lavender: Color,
)

val DarkGlass = GlassPalette(
    isDark = true,
    bg = Color(0xFF0F1218),
    blobA = Color(0x6B5AAAFF),
    blobB = Color(0x4D9C8CFF),
    blobC = Color(0x334FD1C5),
    l1 = Color(0x0FFFFFFF),
    l2 = Color(0x16FFFFFF),
    l2Pressed = Color(0x24FFFFFF),
    strong = Color(0xD9181E28),
    dialog = Color(0xF51A2029),
    borderTop = Color(0x33FFFFFF),
    borderBottom = Color(0x10FFFFFF),
    hair = Color(0x17FFFFFF),
    sheen = Color(0x12FFFFFF),
    text = Color(0xFFEEF2F7),
    text2 = Color(0xFFB4BCC9),
    text3 = Color(0xFF8E98A8),
    accent = Color(0xFF7CC4FF),
    accentInk = Color(0xFF07131F),
    accentSoft = Color(0x2E7CC4FF),
    accentText = Color(0xFFCFE8FF),
    danger = Color(0xFFFF8A93),
    dangerSoft = Color(0x24FF8A93),
    success = Color(0xFF63D6A5),
    successSoft = Color(0x2963D6A5),
    warning = Color(0xFFF4BE6A),
    warningSoft = Color(0x26F4BE6A),
    track = Color(0x2EFFFFFF),
    shadow = Color(0x80000000),
    scrim = Color(0x8005080C),
    lavender = Color(0xFF9C8CFF),
)

val LightGlass = GlassPalette(
    isDark = false,
    bg = Color(0xFFEDF1F6),
    blobA = Color(0x9E82C3FF),
    blobB = Color(0x8CBEB2FF),
    blobC = Color(0x8096E1D7),
    l1 = Color(0x80FFFFFF),
    l2 = Color(0xA6FFFFFF),
    l2Pressed = Color(0xD1FFFFFF),
    strong = Color(0xE0FFFFFF),
    dialog = Color(0xF7FFFFFF),
    borderTop = Color(0xF2FFFFFF),
    borderBottom = Color(0x99FFFFFF),
    hair = Color(0x140F1722),
    sheen = Color(0x80FFFFFF),
    text = Color(0xFF0F1722),
    text2 = Color(0xFF3F4A5B),
    text3 = Color(0xFF5A6576),
    accent = Color(0xFF1F74D6),
    accentInk = Color(0xFFFFFFFF),
    accentSoft = Color(0x1F1F74D6),
    accentText = Color(0xFF1A63B8),
    danger = Color(0xFFC42F3E),
    dangerSoft = Color(0x17C42F3E),
    success = Color(0xFF13804F),
    successSoft = Color(0x1F13804F),
    warning = Color(0xFFA8650A),
    warningSoft = Color(0x1FA8650A),
    track = Color(0x240F1722),
    shadow = Color(0x331E2D46),
    scrim = Color(0x4D05080C),
    lavender = Color(0xFF7B6CF0),
)

val LocalGlass = staticCompositionLocalOf { DarkGlass }

/** Короткий доступ к токенам: `Glass.colors.accent`. */
object Glass {
    val colors: GlassPalette
        @Composable get() = LocalGlass.current
}

/** Выбор темы пользователем. */
enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Immutable
data class ThemeState(val mode: ThemeMode, val isDark: Boolean, val set: (ThemeMode) -> Unit)

val LocalThemeState = staticCompositionLocalOf { ThemeState(ThemeMode.SYSTEM, true) {} }

private fun schemeFor(p: GlassPalette) = if (p.isDark) {
    darkColorScheme(
        primary = p.accent, onPrimary = p.accentInk,
        primaryContainer = Color(0xFF1C3550), onPrimaryContainer = p.accentText,
        secondary = p.accent, onSecondary = p.accentInk,
        secondaryContainer = p.accentSoft, onSecondaryContainer = p.accentText,
        tertiary = p.success, onTertiary = Color(0xFF04140D),
        tertiaryContainer = p.successSoft, onTertiaryContainer = p.success,
        background = Color.Transparent, onBackground = p.text,
        surface = Color.Transparent, onSurface = p.text,
        surfaceVariant = p.l2, onSurfaceVariant = p.text2,
        surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.bg, inversePrimary = Color(0xFF1F74D6),
        error = p.danger, onError = Color(0xFF2A0A0E),
        errorContainer = p.dangerSoft, onErrorContainer = p.danger,
        outline = p.text3, outlineVariant = p.hair, scrim = p.scrim,
        surfaceBright = p.l2, surfaceDim = p.l1,
        surfaceContainerLowest = p.l1, surfaceContainerLow = p.l1,
        surfaceContainer = p.dialog, surfaceContainerHigh = p.dialog, surfaceContainerHighest = p.l2,
    )
} else {
    lightColorScheme(
        primary = p.accent, onPrimary = p.accentInk,
        primaryContainer = Color(0xFFD6E7FA), onPrimaryContainer = p.accentText,
        secondary = p.accent, onSecondary = p.accentInk,
        secondaryContainer = p.accentSoft, onSecondaryContainer = p.accentText,
        tertiary = p.success, onTertiary = Color.White,
        tertiaryContainer = p.successSoft, onTertiaryContainer = p.success,
        background = Color.Transparent, onBackground = p.text,
        surface = Color.Transparent, onSurface = p.text,
        surfaceVariant = p.l2, onSurfaceVariant = p.text2,
        surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.bg, inversePrimary = Color(0xFF7CC4FF),
        error = p.danger, onError = Color.White,
        errorContainer = p.dangerSoft, onErrorContainer = p.danger,
        outline = p.text3, outlineVariant = p.hair, scrim = p.scrim,
        surfaceBright = p.l2, surfaceDim = p.l1,
        surfaceContainerLowest = p.l1, surfaceContainerLow = p.l1,
        surfaceContainer = p.dialog, surfaceContainerHigh = p.dialog, surfaceContainerHighest = p.l2,
    )
}

private val GlassTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
)

private val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun NcAdminTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkGlass else LightGlass
    CompositionLocalProvider(LocalGlass provides palette) {
        MaterialTheme(
            colorScheme = schemeFor(palette),
            typography = GlassTypography,
            shapes = GlassShapes,
            content = content,
        )
    }
}
