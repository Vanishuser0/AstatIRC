package app.astat.irc.core.designsystem.component

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Progressive glassmorphism container:
 * - API 31+/32+ uses GPU Haze real-time frosted blur + tonal tint
 * - API 27-30 gracefully degrades to high-contrast translucent tonal surface + specular rim border
 * Always provides MaterialTheme.colorScheme.onSurface as LocalContentColor so child Text/Icon never fall back to black.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 8.dp,
    useThickMaterial: Boolean = false,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit,
) {
    val astatColors = LocalAstatColors.current
    val glassBase = astatColors.glassTint
    val canUseRealtimeBlur = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            astatColors.glassRimTop,
            astatColors.glassRimBottom,
        ),
    )

    val sheenBrush = Brush.verticalGradient(
        colors = if (astatColors.isDark) {
            listOf(Color.White.copy(alpha = 0.07f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
        },
    )

    val tintAlpha = when {
        useThickMaterial && astatColors.isDark -> 0.84f
        useThickMaterial && !astatColors.isDark -> 0.88f
        astatColors.isDark -> 0.72f
        else -> 0.78f
    }

    val hazeStyle = HazeDefaults.style(
        backgroundColor = glassBase,
        tint = HazeTint(glassBase.copy(alpha = tintAlpha)),
        blurRadius = 26.dp,
        noiseFactor = 0.04f,
    )

    val surfaceModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = if (astatColors.isDark) 0.28f else 0.10f),
            spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = if (astatColors.isDark) 0.34f else 0.14f),
        )
        .clip(shape)
        .then(
            if (canUseRealtimeBlur) {
                Modifier.hazeEffect(
                    state = hazeState,
                    style = hazeStyle,
                )
            } else {
                Modifier.background(astatColors.fallbackGlassTint)
            },
        )
        .background(sheenBrush)
        .border(BorderStroke(0.85.dp, rimBrush), shape)

    Box(modifier = surfaceModifier) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
