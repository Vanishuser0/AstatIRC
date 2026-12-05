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
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val canUseRealtimeBlur = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            astatColors.glassRimTop,
            astatColors.glassRimBottom,
        ),
    )

    val tintAlpha = when {
        useThickMaterial && astatColors.isDark -> 0.86f
        useThickMaterial && !astatColors.isDark -> 0.90f
        astatColors.isDark -> 0.76f
        else -> 0.82f
    }

    val hazeStyle = HazeDefaults.style(
        backgroundColor = surfaceColor,
        tint = HazeTint(surfaceColor.copy(alpha = tintAlpha)),
        blurRadius = 22.dp,
        noiseFactor = 0.08f,
    )

    val surfaceModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.14f),
            spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.18f),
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
        .border(BorderStroke(1.dp, rimBrush), shape)

    Box(modifier = surfaceModifier) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}
