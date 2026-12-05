package app.astat.irc.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.nickAccentColor
import java.util.Locale

/**
 * Derives a compact, readable channel monogram so channels are immediately distinguishable
 * instead of rendering an identical `#` across the entire list:
 * - `#ircv3-spec` -> `IS`
 * - `#android_dev` -> `AD`
 * - `#libera` -> `LI`
 * - `#中文技术交流` -> `中`
 */
fun deriveChannelMonogram(label: String): String {
    val cleaned = label.trim().trimStart('#', '&', '*', '+', '!')
    if (cleaned.isEmpty()) return "#"

    val firstCodePoint = cleaned.codePointAt(0)
    if (Character.isIdeographic(firstCodePoint) || firstCodePoint > 0x2E7F) {
        return String(Character.toChars(firstCodePoint))
    }

    val parts = cleaned.split('-', '_', '.', '/', ' ')
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    if (parts.size >= 2) {
        val a = parts[0].firstOrNull { it.isLetterOrDigit() }
        val b = parts[1].firstOrNull { it.isLetterOrDigit() }
        if (a != null && b != null) {
            return "$a$b".uppercase(Locale.ROOT)
        }
    }

    val alnum = cleaned.filter { it.isLetterOrDigit() }
    if (alnum.length >= 2) {
        return alnum.take(2).uppercase(Locale.ROOT)
    }
    return cleaned.take(1).uppercase(Locale.ROOT)
}

@Composable
fun AstatAvatarBadge(
    label: String,
    colorSeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isChannel: Boolean = false,
    showOnlineDot: Boolean = false,
    highlightPrimary: Boolean = false,
    isSystemModule: Boolean = !isChannel && label.startsWith("*") && label.length > 1,
) {
    val relayColors = LocalAstatColors.current
    val baseColor = nickAccentColor(colorSeed, relayColors.isDark)
    val glyph = remember(label, isChannel) {
        if (isChannel) {
            deriveChannelMonogram(label)
        } else {
            label.trimStart('#', '&', '*').firstOrNull()?.uppercase() ?: "R"
        }
    }
    val squircleRadius = (size.value * 0.30f).dp
    val shape = if (isChannel || isSystemModule) RoundedCornerShape(squircleRadius) else CircleShape

    val borderColor = when {
        highlightPrimary -> Color.Transparent
        isSystemModule -> relayColors.bubbleBorder
        isChannel -> baseColor.copy(alpha = if (relayColors.isDark) 0.42f else 0.30f)
        else -> baseColor.copy(alpha = if (relayColors.isDark) 0.34f else 0.26f)
    }

    val channelBrush = remember(baseColor, relayColors.isDark) {
        Brush.linearGradient(
            colors = listOf(
                baseColor.copy(alpha = if (relayColors.isDark) 0.30f else 0.20f),
                baseColor.copy(alpha = if (relayColors.isDark) 0.14f else 0.09f),
            ),
        )
    }
    val primaryBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        ),
    )

    val glyphColor = when {
        highlightPrimary -> MaterialTheme.colorScheme.onPrimary
        isChannel -> if (relayColors.isDark) Color(0xFFF2F6FC) else baseColor
        else -> baseColor
    }
    val glyphFontSize = (size.value * if (glyph.length >= 2) 0.32f else 0.38f).sp

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.BottomEnd,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .then(
                    when {
                        highlightPrimary -> Modifier.background(primaryBrush)
                        isSystemModule -> Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(BorderStroke(0.75.dp, borderColor), shape)
                        isChannel -> Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .background(channelBrush)
                            .border(BorderStroke(0.75.dp, borderColor), shape)
                        else -> Modifier
                            .background(baseColor.copy(alpha = if (relayColors.isDark) 0.20f else 0.14f))
                            .border(BorderStroke(0.5.dp, borderColor), shape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSystemModule) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size((size.value * 0.44f).dp),
                )
            } else {
                Text(
                    text = glyph,
                    color = glyphColor,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = glyphFontSize,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (isChannel) FontFamily.Default else FontFamily.Default,
                        letterSpacing = if (isChannel && glyph.length >= 2) (-0.4).sp else 0.sp,
                    ),
                )
            }
        }

        // Subtle bottom-right micro-badge: `#` for channels, `*` for ZNC modules, green dot for DMs
        when {
            (isChannel || isSystemModule) && size >= 36.dp -> {
                val badgeSize = if (size >= 48.dp) 18.dp else 15.dp
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(relayColors.canvasSurface)
                        .border(BorderStroke(0.75.dp, relayColors.bubbleBorder), CircleShape)
                        .align(Alignment.BottomEnd),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isSystemModule) "*" else "#",
                        color = if (isSystemModule) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            baseColor
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (size >= 48.dp) 10.sp else 9.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }
            showOnlineDot && !isSystemModule -> {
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
}
