package app.astat.irc.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity

enum class AstatWidthSizeClass {
    EXTRA_SMALL, // < 360.dp width (narrow phones, foldable cover displays, split rails)
    COMPACT,     // 360.dp .. 599.dp width (standard phones)
    MEDIUM,      // 600.dp .. 839.dp width (large foldables, small tablets, phone landscape)
    EXPANDED,    // >= 840.dp width (tablets, unfolded large foldables, desktop windows)
}

@Immutable
data class AstatWindowMetrics(
    val screenWidthDp: Int = 411,
    val screenHeightDp: Int = 915,
    val fontScale: Float = 1.0f,
    val widthSizeClass: AstatWidthSizeClass = AstatWidthSizeClass.COMPACT,
) {
    val isExtraSmallWidth: Boolean
        get() = widthSizeClass == AstatWidthSizeClass.EXTRA_SMALL

    val isTightHeader: Boolean
        get() = isExtraSmallWidth || (screenWidthDp < 410 && fontScale >= 1.35f)

    val isShortHeight: Boolean
        get() = screenHeightDp < 480

    val isMediumOrLarger: Boolean
        get() = widthSizeClass == AstatWidthSizeClass.MEDIUM || widthSizeClass == AstatWidthSizeClass.EXPANDED

    val isExpanded: Boolean
        get() = widthSizeClass == AstatWidthSizeClass.EXPANDED

    val useDualPane: Boolean
        get() = screenWidthDp >= 840 && screenHeightDp >= 440

    val dualPaneMasterWidthDp: Int
        get() = when {
            screenWidthDp >= 1200 -> 380
            screenWidthDp >= 960 -> 348
            else -> 320
        }

    val horizontalOuterPaddingDp: Int
        get() = when (widthSizeClass) {
            AstatWidthSizeClass.EXTRA_SMALL -> 8
            AstatWidthSizeClass.COMPACT -> 12
            AstatWidthSizeClass.MEDIUM -> 20
            AstatWidthSizeClass.EXPANDED -> 24
        }

    val maxContentWidthDp: Int
        get() = when (widthSizeClass) {
            AstatWidthSizeClass.EXTRA_SMALL, AstatWidthSizeClass.COMPACT -> screenWidthDp
            AstatWidthSizeClass.MEDIUM -> 680
            AstatWidthSizeClass.EXPANDED -> 760
        }

    val maxBubbleWidthDp: Int
        get() = when (widthSizeClass) {
            AstatWidthSizeClass.EXTRA_SMALL -> (screenWidthDp - 76).coerceIn(176, 260)
            AstatWidthSizeClass.COMPACT -> minOf(318, (screenWidthDp * 0.78f).toInt().coerceAtLeast(240))
            AstatWidthSizeClass.MEDIUM -> 440
            AstatWidthSizeClass.EXPANDED -> 480
        }

    val maxFocusBubbleWidthDp: Int
        get() = (screenWidthDp - 40).coerceIn(200, if (isMediumOrLarger) 460 else 328)

    val maxContextMenuWidthDp: Int
        get() = (screenWidthDp - 48).coerceIn(196, if (isMediumOrLarger) 310 else 276)

    val dockMaxWidthDp: Int
        get() = when (widthSizeClass) {
            AstatWidthSizeClass.EXTRA_SMALL -> (screenWidthDp - 16).coerceAtLeast(220)
            AstatWidthSizeClass.COMPACT -> (screenWidthDp - 32).coerceAtMost(440)
            AstatWidthSizeClass.MEDIUM -> 460
            AstatWidthSizeClass.EXPANDED -> 500
        }

    val maxDialogWidthDp: Int
        get() = when (widthSizeClass) {
            AstatWidthSizeClass.EXTRA_SMALL -> (screenWidthDp - 32).coerceAtLeast(240)
            AstatWidthSizeClass.COMPACT -> (screenWidthDp - 48).coerceAtMost(400)
            AstatWidthSizeClass.MEDIUM, AstatWidthSizeClass.EXPANDED -> 520
        }

    val maxDialogHeightDp: Int
        get() = (screenHeightDp * 0.56f).toInt().coerceIn(176, 420)

    companion object {
        fun fromDimensions(
            screenWidthDp: Int,
            screenHeightDp: Int,
            fontScale: Float = 1.0f,
        ): AstatWindowMetrics {
            val safeW = screenWidthDp.coerceAtLeast(200)
            val safeH = screenHeightDp.coerceAtLeast(240)
            val widthClass = when {
                safeW < 360 -> AstatWidthSizeClass.EXTRA_SMALL
                safeW < 600 -> AstatWidthSizeClass.COMPACT
                safeW < 840 -> AstatWidthSizeClass.MEDIUM
                else -> AstatWidthSizeClass.EXPANDED
            }
            return AstatWindowMetrics(
                screenWidthDp = safeW,
                screenHeightDp = safeH,
                fontScale = fontScale,
                widthSizeClass = widthClass,
            )
        }
    }
}

val LocalAstatWindowMetrics = staticCompositionLocalOf {
    AstatWindowMetrics()
}

@Composable
fun rememberAstatWindowMetrics(): AstatWindowMetrics {
    val configuration = LocalConfiguration.current
    val fontScale = LocalDensity.current.fontScale
    return remember(configuration.screenWidthDp, configuration.screenHeightDp, fontScale) {
        AstatWindowMetrics.fromDimensions(
            screenWidthDp = configuration.screenWidthDp,
            screenHeightDp = configuration.screenHeightDp,
            fontScale = fontScale,
        )
    }
}

@Composable
fun ProvideAstatPaneMetrics(
    paneWidthDp: Int,
    paneHeightDp: Int,
    content: @Composable () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    val paneMetrics = remember(paneWidthDp, paneHeightDp, fontScale) {
        AstatWindowMetrics.fromDimensions(
            screenWidthDp = paneWidthDp,
            screenHeightDp = paneHeightDp,
            fontScale = fontScale,
        )
    }
    CompositionLocalProvider(
        LocalAstatWindowMetrics provides paneMetrics,
        content = content,
    )
}
