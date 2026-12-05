package app.astat.irc.core.designsystem.effect

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.motion.LocalReduceMotion

private const val AURORA_SHADER_SOURCE = """
uniform float2 iResolution;
uniform float iTime;
uniform half4 uColorA;
uniform half4 uColorB;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0));
    float wave = sin(uv.x * 5.0 + iTime * 1.4) * 0.5 + 0.5;
    float shimmer = cos(uv.y * 4.0 - iTime * 1.1) * 0.5 + 0.5;
    float mixFactor = clamp((wave * 0.65 + shimmer * 0.35), 0.0, 1.0);
    return mix(uColorA, uColorB, half(mixFactor));
}
"""

/**
 * Subtle ambient aurora highlight for active connection handshakes and @mention badges.
 * - Android 13+ (API 33+): GPU AGSL RuntimeShader
 * - Android 8.1-12 (API 27-32): smooth linear gradient sweep fallback
 */
@Composable
fun Modifier.statusAuroraBackground(
    enabled: Boolean,
    cornerRadius: Dp = 18.dp,
    primaryColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
    secondaryColor: Color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
): Modifier {
    if (!enabled) return this
    val reduceMotion = LocalReduceMotion.current

    val phase by if (reduceMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.4f) }
    } else {
        rememberInfiniteTransition(label = "aurora_transition").animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "aurora_phase",
        )
    }

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        agslAuroraModifier(
            phase = phase,
            cornerRadius = cornerRadius,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
        )
    } else {
        fallbackGradientModifier(
            phase = phase,
            cornerRadius = cornerRadius,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.agslAuroraModifier(
    phase: Float,
    cornerRadius: Dp,
    primaryColor: Color,
    secondaryColor: Color,
): Modifier {
    val shader = remember { RuntimeShader(AURORA_SHADER_SOURCE) }
    val brush = remember(shader) { ShaderBrush(shader) }

    return this.drawBehind {
        shader.setFloatUniform("iResolution", size.width, size.height)
        shader.setFloatUniform("iTime", phase)
        shader.setFloatUniform(
            "uColorA",
            primaryColor.red,
            primaryColor.green,
            primaryColor.blue,
            primaryColor.alpha,
        )
        shader.setFloatUniform(
            "uColorB",
            secondaryColor.red,
            secondaryColor.green,
            secondaryColor.blue,
            secondaryColor.alpha,
        )
        val radiusPx = cornerRadius.toPx()
        drawRoundRect(
            brush = brush,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )
    }
}

private fun Modifier.fallbackGradientModifier(
    phase: Float,
    cornerRadius: Dp,
    primaryColor: Color,
    secondaryColor: Color,
): Modifier = this.drawBehind {
    val shift = (kotlin.math.sin(phase) * 0.5f + 0.5f)
    val brush = Brush.horizontalGradient(
        colors = listOf(
            primaryColor.copy(alpha = primaryColor.alpha * (0.7f + 0.3f * shift)),
            secondaryColor,
            primaryColor.copy(alpha = primaryColor.alpha * (1.0f - 0.3f * shift)),
        ),
    )
    val radiusPx = cornerRadius.toPx()
    drawRoundRect(
        brush = brush,
        cornerRadius = CornerRadius(radiusPx, radiusPx),
    )
}
