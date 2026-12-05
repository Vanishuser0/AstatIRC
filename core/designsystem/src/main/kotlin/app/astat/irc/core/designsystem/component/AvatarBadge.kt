package app.astat.irc.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.nickAccentColor

@Composable
fun AstatAvatarBadge(
    label: String,
    colorSeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isChannel: Boolean = false,
    showOnlineDot: Boolean = false,
    highlightPrimary: Boolean = false,
) {
    val relayColors = LocalAstatColors.current
    val baseColor = nickAccentColor(colorSeed, relayColors.isDark)
    val glyph = if (isChannel) {
        "#"
    } else {
        label.trimStart('#', '&').firstOrNull()?.uppercase() ?: "R"
    }
    val shape = if (isChannel) RoundedCornerShape(15.dp) else CircleShape

    val containerBg = when {
        highlightPrimary -> MaterialTheme.colorScheme.primary
        isChannel -> MaterialTheme.colorScheme.surfaceContainer
        else -> baseColor.copy(alpha = if (relayColors.isDark) 0.20f else 0.14f)
    }
    val borderColor = when {
        highlightPrimary -> Color.Transparent
        isChannel -> relayColors.bubbleBorder
        else -> baseColor.copy(alpha = if (relayColors.isDark) 0.34f else 0.26f)
    }
    val glyphColor = when {
        highlightPrimary -> MaterialTheme.colorScheme.onPrimary
        isChannel -> baseColor
        else -> baseColor
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .then(
                    if (highlightPrimary) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                ),
                            ),
                        )
                    } else {
                        Modifier
                            .background(containerBg)
                            .border(BorderStroke(0.5.dp, borderColor), shape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = glyph,
                color = glyphColor,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (isChannel) FontFamily.Monospace else FontFamily.Default,
                ),
            )
        }

        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(relayColors.canvasSurface)
                    .align(Alignment.BottomEnd),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.5.dp)
                        .clip(CircleShape)
                        .background(relayColors.onlineGreen),
                )
            }
        }
    }
}
