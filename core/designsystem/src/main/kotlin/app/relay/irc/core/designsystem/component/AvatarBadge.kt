package app.relay.irc.core.designsystem.component

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.relay.irc.core.designsystem.theme.LocalRelayColors
import app.relay.irc.core.designsystem.theme.nickAccentColor

@Composable
fun RelayAvatarBadge(
    label: String,
    colorSeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isChannel: Boolean = false,
    showOnlineDot: Boolean = false,
) {
    val relayColors = LocalRelayColors.current
    val baseColor = nickAccentColor(colorSeed, relayColors.isDark)
    val glyph = if (isChannel) {
        "#"
    } else {
        label.trimStart('#', '&').firstOrNull()?.uppercase() ?: "R"
    }
    val shape = if (isChannel) RoundedCornerShape(15.dp) else CircleShape

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            baseColor.copy(alpha = 0.88f),
                            baseColor.copy(alpha = 0.62f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = glyph,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }

        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .align(Alignment.BottomEnd),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(relayColors.onlineGreen),
                )
            }
        }
    }
}
