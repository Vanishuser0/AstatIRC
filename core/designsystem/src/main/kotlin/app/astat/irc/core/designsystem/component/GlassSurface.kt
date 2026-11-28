package app.astat.irc.core.designsystem.component

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Progressive glassmorphism container:
 * - API 31+/32+ uses GPU Haze real-time frosted blur + surface tint
 * - API 28-30 gracefully degrades to high-contrast translucent tonal surface + specular rim border
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 8.dp,
    useThickMaterial: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val relayColors = LocalAstatColors.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val canUseRealtimeBlur = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            relayColors.glassRimTop,
            relayColors.glassRimBottom,
        ),
    )

    val hazeStyle = if (useThickMaterial) {
        HazeMaterials.regular(containerColor = surfaceColor)
    } else {
        HazeMaterials.thin(containerColor = surfaceColor)
    }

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
                Modifier.background(relayColors.fallbackGlassTint)
            },
        )
        .border(BorderStroke(1.dp, rimBrush), shape)

    Box(
        modifier = surfaceModifier,
        content = content,
    )
}
