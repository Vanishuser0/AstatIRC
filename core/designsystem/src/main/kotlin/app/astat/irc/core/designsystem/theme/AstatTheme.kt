package app.astat.irc.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.designsystem.motion.rememberSystemReduceMotion
import app.astat.irc.core.model.AccentPreset
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ThemeMode

@Immutable
data class AstatExtendedColors(
    val isDark: Boolean,
    val canvasSurface: Color,
    val outgoingBubble: Color,
    val outgoingBubbleTop: Color,
    val outgoingOnBubble: Color,
    val outgoingSecondary: Color,
    val incomingBubble: Color,
    val incomingOnBubble: Color,
    val bubbleBorder: Color,
    val subtleDivider: Color,
    val mentionContainer: Color,
    val mentionAccent: Color,
    val codeBackground: Color,
    val codeBorder: Color,
    val onlineGreen: Color,
    val connectingAmber: Color,
    val errorRose: Color,
    val glassTint: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val fallbackGlassTint: Color,
)

val LocalAstatColors = staticCompositionLocalOf {
    lightExtendedColors(Color(0xFF3E5AF6))
}

val LocalHarmonizeNickColors = staticCompositionLocalOf { true }

private val AstatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

private val AstatTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFamily = FontFamily.Default,
        fontFeatureSettings = "tnum",
    ),
)

@Composable
fun AstatTheme(
    preferences: AppPreferences,
    content: @Composable () -> Unit,
) {
    val isDark = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val reduceMotion = rememberSystemReduceMotion(preferences.reduceMotionOverride)
    val context = LocalContext.current

    val colorScheme = if (preferences.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        presetColorScheme(preferences.accentPreset, isDark)
    }

    val extendedColors = if (isDark) {
        darkExtendedColors(colorScheme.primary)
    } else {
        lightExtendedColors(colorScheme.primary)
    }
    val windowMetrics = rememberAstatWindowMetrics()

    CompositionLocalProvider(
        LocalAstatColors provides extendedColors,
        LocalReduceMotion provides reduceMotion,
        LocalAstatWindowMetrics provides windowMetrics,
        LocalHarmonizeNickColors provides preferences.harmonizeNickColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AstatShapes,
            typography = AstatTypography,
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}

private fun presetColorScheme(preset: AccentPreset, isDark: Boolean): ColorScheme {
    val primary = when (preset) {
        AccentPreset.OCEAN_INDIGO -> Color(0xFF2F6FED)
        AccentPreset.EMERALD_TEAL -> Color(0xFF0E9F7F)
        AccentPreset.CORAL_BLUSH -> Color(0xFFE05263)
        AccentPreset.AMBER_SUN -> Color(0xFFD97706)
        AccentPreset.MONO_SLATE -> Color(0xFF475569)
    }
    val secondary = when (preset) {
        AccentPreset.OCEAN_INDIGO -> Color(0xFF38BDF8)
        AccentPreset.EMERALD_TEAL -> Color(0xFF14B8A6)
        AccentPreset.CORAL_BLUSH -> Color(0xFFF97316)
        AccentPreset.AMBER_SUN -> Color(0xFFEAB308)
        AccentPreset.MONO_SLATE -> Color(0xFF64748B)
    }
    return if (isDark) {
        darkColorScheme(
            primary = primary.copy(alpha = 0.98f),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFEAF0FF),
            secondary = secondary,
            background = Color(0xFF0B121B),
            surface = Color(0xFF11131B),
            surfaceContainerLowest = Color(0xFF080E15),
            surfaceContainerLow = Color(0xFF131D2A),
            surfaceContainer = Color(0xFF162230),
            surfaceContainerHigh = Color(0xFF182434),
            surfaceContainerHighest = Color(0xFF233246),
            onSurface = Color(0xFFF2F6FC),
            onSurfaceVariant = Color(0xFF8BA0B8),
            outlineVariant = Color(0xFF1D2B3B),
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = primary.copy(alpha = 0.13f),
            onPrimaryContainer = primary.copy(alpha = 0.95f),
            secondary = secondary,
            background = Color(0xFFF3F6FA),
            surface = Color(0xFFFFFFFF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFF4F7FB),
            surfaceContainerHigh = Color(0xFFE9EFF6),
            surfaceContainerHighest = Color(0xFFDBE4F0),
            onSurface = Color(0xFF111722),
            onSurfaceVariant = Color(0xFF5C6B7F),
            outlineVariant = Color(0xFFD6E0ED),
        )
    }
}

private fun lightExtendedColors(primary: Color): AstatExtendedColors {
    val safeBubbleBg = if (primary.luminance() > 0.34f) lerp(primary, Color(0xFF0F172A), 0.26f) else primary
    return AstatExtendedColors(
        isDark = false,
        canvasSurface = Color(0xFFFFFFFF),
        outgoingBubble = safeBubbleBg,
        outgoingBubbleTop = lerp(safeBubbleBg, Color.White, 0.10f),
        outgoingOnBubble = Color.White,
        outgoingSecondary = lerp(safeBubbleBg, Color.White, 0.72f),
        incomingBubble = Color(0xFFFFFFFF),
        incomingOnBubble = Color(0xFF111722),
        bubbleBorder = Color(0x140F172A),
        subtleDivider = Color(0x120F172A),
        mentionContainer = Color(0xFFFFF6EA),
        mentionAccent = Color(0xFFD97706),
        codeBackground = Color(0xFFF1F5FA),
        codeBorder = Color(0xFFD5DFEC),
        onlineGreen = Color(0xFF16A34A),
        connectingAmber = Color(0xFFD97706),
        errorRose = Color(0xFFDC2626),
        glassTint = Color(0xFFFCFDFF),
        glassRimTop = Color.White.copy(alpha = 0.94f),
        glassRimBottom = Color(0xFF94A3B8).copy(alpha = 0.16f),
        fallbackGlassTint = Color(0xFFFCFDFF).copy(alpha = 0.96f),
    )
}

private fun darkExtendedColors(primary: Color): AstatExtendedColors {
    val bubbleBg = if (primary.luminance() > 0.34f) lerp(primary, Color(0xFF122234), 0.54f) else primary
    return AstatExtendedColors(
        isDark = true,
        canvasSurface = Color(0xFF0B121B),
        outgoingBubble = bubbleBg,
        outgoingBubbleTop = lerp(bubbleBg, Color.White, 0.08f),
        outgoingOnBubble = Color.White,
        outgoingSecondary = lerp(bubbleBg, Color.White, 0.72f),
        incomingBubble = Color(0xFF162230),
        incomingOnBubble = Color(0xFFF2F6FC),
        bubbleBorder = Color(0xFF223346),
        subtleDivider = Color(0xFF1D2B3B),
        mentionContainer = Color(0xFF2D2112),
        mentionAccent = Color(0xFFF59E0B),
        codeBackground = Color(0xFF111A26),
        codeBorder = Color(0xFF223346),
        onlineGreen = Color(0xFF22C55E),
        connectingAmber = Color(0xFFF59E0B),
        errorRose = Color(0xFFEF4444),
        glassTint = Color(0xFF182434),
        glassRimTop = Color.White.copy(alpha = 0.22f),
        glassRimBottom = Color.White.copy(alpha = 0.05f),
        fallbackGlassTint = Color(0xFF182434).copy(alpha = 0.94f),
    )
}

private val LIGHT_NICK_PALETTE = listOf(
    Color(0xFF2563EB),
    Color(0xFF0D9488),
    Color(0xFFD946EF),
    Color(0xFFEA580C),
    Color(0xFF059669),
    Color(0xFF7C3AED),
    Color(0xFFE11D48),
    Color(0xFF0284C7),
)

private val DARK_NICK_PALETTE = listOf(
    Color(0xFF60A5FA),
    Color(0xFF2DD4BF),
    Color(0xFFE879F9),
    Color(0xFFFB923C),
    Color(0xFF34D399),
    Color(0xFFA78BFA),
    Color(0xFFFB7185),
    Color(0xFF38BDF8),
)

fun nickAccentColor(
    seed: Int,
    isDark: Boolean,
    harmonizeWithPrimary: Color? = null,
): Color {
    val palette = if (isDark) DARK_NICK_PALETTE else LIGHT_NICK_PALETTE
    val base = palette[(seed and 0x7FFFFFFF) % palette.size]
    if (harmonizeWithPrimary == null) return base
    val harmonized = harmonizeColor(base, harmonizeWithPrimary)
    return if (isDark) softenColorForDarkText(harmonized) else harmonized
}

@Composable
fun themedNickAccentColor(seed: Int): Color {
    val isDark = LocalAstatColors.current.isDark
    val harmonize = LocalHarmonizeNickColors.current
    val primary = MaterialTheme.colorScheme.primary
    return nickAccentColor(
        seed = seed,
        isDark = isDark,
        harmonizeWithPrimary = if (harmonize) primary else null,
    )
}

/**
 * Harmonizes [designColor] toward [sourceColor] (inspired by Material Color Utilities
 * `Blend.harmonize` / NagramX `MonetHelper`) by rotating hue up to 15 degrees toward
 * the active Material You / accent primary color while preserving identity and contrast.
 */
fun harmonizeColor(designColor: Color, sourceColor: Color): Color {
    val designHsl = colorToHsl(designColor)
    val sourceHsl = colorToHsl(sourceColor)
    val diff = shortestHueDelta(designHsl[0], sourceHsl[0])
    val rotation = (diff * 0.5f).coerceIn(-15f, 15f)
    val nextHue = (designHsl[0] + rotation + 360f) % 360f
    return hslToColor(nextHue, designHsl[1], designHsl[2], designColor.alpha)
}

/**
 * Softens vibrant dark-mode nickname colors slightly toward neutral frost ink
 * (22% blend, matching NagramX `MonetHelper.DARK_NAME_SOFTEN_RATIO`) for comfortable
 * readability on dark slate surfaces.
 */
fun softenColorForDarkText(color: Color): Color =
    lerp(color, Color(0xFFF2F6FC), 0.22f)

private fun shortestHueDelta(fromHue: Float, toHue: Float): Float {
    val raw = ((toHue - fromHue) % 360f + 540f) % 360f - 180f
    return raw
}

private fun colorToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val d = max - min
    val l = (max + min) / 2f
    val s = if (d == 0f) 0f else d / (1f - kotlin.math.abs(2f * l - 1f))
    val h = when {
        d == 0f -> 0f
        max == r -> 60f * (((g - b) / d) % 6f)
        max == g -> 60f * (((b - r) / d) + 2f)
        else -> 60f * (((r - g) / d) + 4f)
    }
    return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

private fun hslToColor(h: Float, s: Float, l: Float, alpha: Float): Color {
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = alpha,
    )
}
