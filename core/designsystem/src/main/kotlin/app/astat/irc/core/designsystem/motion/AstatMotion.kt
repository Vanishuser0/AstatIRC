package app.astat.irc.core.designsystem.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalReduceMotion = staticCompositionLocalOf { false }

object AstatMotion {

    fun <T> spatialSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.78f,
                stiffness = 380f,
            )
        }

    fun <T> snappySpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.68f,
                stiffness = 620f,
            )
        }

    fun <T> bouncySpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.56f,
                stiffness = 460f,
            )
        }

    fun <T> effectsSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 500f,
            )
        }
}

@Composable
fun rememberSystemReduceMotion(userOverride: Boolean): Boolean {
    val context = LocalContext.current
    val systemScaleZero = remember(context) { isAnimatorScaleZero(context) }
    return userOverride || systemScaleZero
}

private fun isAnimatorScaleZero(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f,
    ) == 0f
}.getOrDefault(false)
