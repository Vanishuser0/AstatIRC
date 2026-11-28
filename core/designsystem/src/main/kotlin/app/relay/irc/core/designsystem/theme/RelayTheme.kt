package app.relay.irc.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.irc.core.designsystem.motion.LocalReduceMotion
import app.relay.irc.core.designsystem.motion.rememberSystemReduceMotion
import app.relay.irc.core.model.AccentPreset
import app.relay.irc.core.model.AppPreferences
import app.relay.irc.core.model.ThemeMode

@Immutable
data class RelayExtendedColors(
    val isDark: Boolean,
    val outgoingBubble: Color,
    val outgoingOnBubble: Color,
    val incomingBubble: Color,
    val incomingOnBubble: Color,
    val mentionContainer: Color,
    val mentionAccent: Color,
    val codeBackground: Color,
    val codeBorder: Color,
    val onlineGreen: Color,
    val connectingAmber: Color,
    val errorRose: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val fallbackGlassTint: Color,
)

val LocalRelayColors = staticCompositionLocalOf {
    lightExtendedColors(Color(0xFF3E5AF6))
}

private val RelayShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

private val RelayTypography = Typography(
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
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFamily = FontFamily.Default,
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RelayTheme(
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

    CompositionLocalProvider(
        LocalRelayColors provides extendedColors,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = RelayShapes,
            typography = RelayTypography,
            content = content,
        )
    }
}

private fun presetColorScheme(preset: AccentPreset, isDark: Boolean): ColorScheme {
    val primary = when (preset) {
        AccentPreset.OCEAN_INDIGO -> Color(0xFF425DF8)
        AccentPreset.EMERALD_TEAL -> Color(0xFF0E9F7F)
        AccentPreset.CORAL_BLUSH -> Color(0xFFE05263)
        AccentPreset.AMBER_SUN -> Color(0xFFD97706)
        AccentPreset.MONO_SLATE -> Color(0xFF475569)
    }
    val secondary = when (preset) {
        AccentPreset.OCEAN_INDIGO -> Color(0xFF0EA5E9)
        AccentPreset.EMERALD_TEAL -> Color(0xFF14B8A6)
        AccentPreset.CORAL_BLUSH -> Color(0xFFF97316)
        AccentPreset.AMBER_SUN -> Color(0xFFEAB308)
        AccentPreset.MONO_SLATE -> Color(0xFF64748B)
    }
    return if (isDark) {
        darkColorScheme(
            primary = primary.copy(alpha = 0.92f),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = primary.copy(alpha = 0.24f),
            onPrimaryContainer = Color(0xFFE8EDFF),
            secondary = secondary,
            background = Color(0xFF0B0E14),
            surface = Color(0xFF10141C),
            surfaceContainerLowest = Color(0xFF0A0D12),
            surfaceContainerLow = Color(0xFF141923),
            surfaceContainer = Color(0xFF19202C),
            surfaceContainerHigh = Color(0xFF202836),
            surfaceContainerHighest = Color(0xFF283142),
            onSurface = Color(0xFFECEFF4),
            onSurfaceVariant = Color(0xFF9BA6B8),
            outlineVariant = Color(0xFF2C3547),
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary.copy(alpha = 0.95f),
            secondary = secondary,
            background = Color(0xFFF6F8FC),
            surface = Color(0xFFFBFCFF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF1F4FA),
            surfaceContainer = Color(0xFFEAEFF7),
            surfaceContainerHigh = Color(0xFFE2E8F3),
            surfaceContainerHighest = Color(0xFFD8E0EE),
            onSurface = Color(0xFF121722),
            onSurfaceVariant = Color(0xFF5B6577),
            outlineVariant = Color(0xFFD2DAE8),
        )
    }
}

private fun lightExtendedColors(primary: Color) = RelayExtendedColors(
    isDark = false,
    outgoingBubble = primary,
    outgoingOnBubble = Color.White,
    incomingBubble = Color(0xFFFFFFFF),
    incomingOnBubble = Color(0xFF141824),
    mentionContainer = Color(0xFFFFF4E5),
    mentionAccent = Color(0xFFE07A16),
    codeBackground = Color(0xFFEEF2F8),
    codeBorder = Color(0xFFD5DCE8),
    onlineGreen = Color(0xFF16A34A),
    connectingAmber = Color(0xFFD97706),
    errorRose = Color(0xFFDC2626),
    glassRimTop = Color.White.copy(alpha = 0.72f),
    glassRimBottom = Color(0xFF94A3B8).copy(alpha = 0.20f),
    fallbackGlassTint = Color(0xFFF7F9FD).copy(alpha = 0.94f),
)

private fun darkExtendedColors(primary: Color) = RelayExtendedColors(
    isDark = true,
    outgoingBubble = primary.copy(alpha = 0.90f),
    outgoingOnBubble = Color.White,
    incomingBubble = Color(0xFF1B2230),
    incomingOnBubble = Color(0xFFECEFF4),
    mentionContainer = Color(0xFF332615),
    mentionAccent = Color(0xFFF59E0B),
    codeBackground = Color(0xFF0E131D),
    codeBorder = Color(0xFF283246),
    onlineGreen = Color(0xFF22C55E),
    connectingAmber = Color(0xFFF59E0B),
    errorRose = Color(0xFFEF4444),
    glassRimTop = Color.White.copy(alpha = 0.18f),
    glassRimBottom = Color.White.copy(alpha = 0.04f),
    fallbackGlassTint = Color(0xFF171D28).copy(alpha = 0.93f),
)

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

fun nickAccentColor(seed: Int, isDark: Boolean): Color {
    val palette = if (isDark) DARK_NICK_PALETTE else LIGHT_NICK_PALETTE
    return palette[(seed and 0x7FFFFFFF) % palette.size]
}
