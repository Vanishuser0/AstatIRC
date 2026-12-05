package app.astat.irc.core.designsystem.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalReduceMotion = staticCompositionLocalOf { false }

object AstatMotion {

    /** Unified 250ms motion clock from Telegram Android ChatListItemAnimator.DEFAULT_DURATION. */
    const val TELEGRAM_DURATION_MS = 250

    /** Crisp 180ms decelerate reset duration for swipe-to-reply release. */
    const val SWIPE_RESET_DURATION_MS = 180

    /** Floating scroll date pill fade duration (150ms) and post-scroll hold (1000ms). */
    const val FLOATING_DATE_FADE_MS = 150
    const val FLOATING_DATE_HOLD_MS = 1000L

    /** Context scrim overlay dismiss duration (220ms). */
    const val SCRIM_DISMISS_DURATION_MS = 220

    /** Emil Kowalski strong ease-out: immediate start, crisp settle for UI enter/exit. */
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** Strong ease-in-out for on-screen spatial morphing. */
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    /**
     * Telegram ChatListItemAnimator.DEFAULT_INTERPOLATOR:
     * fast initial impulse with a long, calm settle and zero overshoot.
     */
    val TelegramEaseOut = CubicBezierEasing(0.19919473f, 0.01064453f, 0.27920937f, 0.9102539f)

    /** Standard decelerate easing for swipe-to-reply snap-back. */
    val TelegramDecelerate = CubicBezierEasing(0f, 0f, 0.58f, 1f)

    fun <T> telegramTween(
        reduceMotion: Boolean = false,
        durationMs: Int = TELEGRAM_DURATION_MS,
    ): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = TelegramEaseOut)

    fun <T> swipeResetTween(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = SWIPE_RESET_DURATION_MS, easing = TelegramDecelerate)

    fun <T> floatingDateTween(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = FLOATING_DATE_FADE_MS, easing = TelegramEaseOut)

    fun <T> enterTween(reduceMotion: Boolean = false, durationMs: Int = 200): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = EaseOut)

    fun <T> exitTween(reduceMotion: Boolean = false, durationMs: Int = 150): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = durationMs, easing = EaseOut)

    fun <T> pressTween(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(durationMillis = 140, easing = EaseOut)

    fun <T> replyTriggerSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = 400f,
            )
        }

    fun <T> replyRingSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 200f,
            )
        }

    fun <T> spatialSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.84f,
                stiffness = 440f,
            )
        }

    fun <T> snappySpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.78f,
                stiffness = 660f,
            )
        }

    fun <T> bouncySpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = 0.68f,
                stiffness = 520f,
            )
        }

    fun <T> effectsSpring(reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 560f,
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
