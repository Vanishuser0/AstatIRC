package app.astat.irc.feature.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.model.FormattedSpan
import kotlinx.collections.immutable.ImmutableList

@Composable
fun MessageFormattedContent(
    spans: ImmutableList<FormattedSpan>,
    textColor: Color,
    isOutgoingBubble: Boolean,
    modifier: Modifier = Modifier,
    onChannelClick: (String) -> Unit = {},
) {
    val relayColors = LocalAstatColors.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current

    val segments = remember(spans) { groupInlineAndBlockSpans(spans) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        segments.forEach { segment ->
            when (segment) {
                is SpanSegment.InlineRun -> {
                    val linkColor = if (isOutgoingBubble) {
                        Color.White.copy(alpha = 0.96f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val inlineCodeBg = if (isOutgoingBubble) {
                        Color.Black.copy(alpha = 0.22f)
                    } else {
                        relayColors.codeBackground
                    }

                    val annotated = remember(segment.items, textColor, linkColor, inlineCodeBg, onChannelClick) {
                        buildAnnotatedString {
                            for (item in segment.items) {
                                when (item) {
                                    is FormattedSpan.StyledText -> {
                                        val decor = when {
                                            item.underline && item.strikethrough ->
                                                TextDecoration.combine(
                                                    listOf(TextDecoration.Underline, TextDecoration.LineThrough),
                                                )
                                            item.underline -> TextDecoration.Underline
                                            item.strikethrough -> TextDecoration.LineThrough
                                            else -> null
                                        }
                                        val fg = item.fgColorIndex?.let { mircColorOrNull(it) } ?: textColor
                                        val bg = item.bgColorIndex?.let { mircColorOrNull(it) } ?: Color.Unspecified
                                        pushStyle(
                                            SpanStyle(
                                                color = fg,
                                                background = bg,
                                                fontWeight = if (item.bold) FontWeight.Bold else null,
                                                fontStyle = if (item.italic) FontStyle.Italic else null,
                                                fontFamily = if (item.monospace) FontFamily.Monospace else null,
                                                textDecoration = decor,
                                            ),
                                        )
                                        append(item.text)
                                        pop()
                                    }
                                    is FormattedSpan.InlineCode -> {
                                        pushStyle(
                                            SpanStyle(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 13.5.sp,
                                                background = inlineCodeBg,
                                                color = textColor,
                                            ),
                                        )
                                        append(" ${item.text} ")
                                        pop()
                                    }
                                    is FormattedSpan.Link -> {
                                        pushLink(
                                            LinkAnnotation.Url(
                                                url = item.url,
                                                styles = TextLinkStyles(
                                                    style = SpanStyle(
                                                        color = linkColor,
                                                        textDecoration = TextDecoration.Underline,
                                                        fontWeight = FontWeight.Medium,
                                                    ),
                                                ),
                                                linkInteractionListener = {
                                                    runCatching { uriHandler.openUri(item.url) }
                                                },
                                            ),
                                        )
                                        append(item.text)
                                        pop()
                                    }
                                    is FormattedSpan.ChannelLink -> {
                                        pushLink(
                                            LinkAnnotation.Clickable(
                                                tag = "channel",
                                                styles = TextLinkStyles(
                                                    style = SpanStyle(
                                                        color = linkColor,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = TextDecoration.Underline,
                                                    ),
                                                ),
                                                linkInteractionListener = {
                                                    onChannelClick(item.channelName)
                                                },
                                            ),
                                        )
                                        append(item.text)
                                        pop()
                                    }
                                    is FormattedSpan.CodeBlock -> Unit
                                }
                            }
                        }
                    }

                    if (annotated.isNotEmpty()) {
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                        )
                    }
                }
                is SpanSegment.CodeBlockItem -> {
                    val block = segment.block
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = relayColors.codeBackground,
                        border = BorderStroke(1.dp, relayColors.codeBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(relayColors.codeBorder.copy(alpha = 0.35f))
                                    .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = block.language ?: "code",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { clipboard.setText(AnnotatedString(block.text)) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.chat_copy_code),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = block.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface SpanSegment {
    data class InlineRun(val items: List<FormattedSpan>) : SpanSegment
    data class CodeBlockItem(val block: FormattedSpan.CodeBlock) : SpanSegment
}

private fun groupInlineAndBlockSpans(spans: List<FormattedSpan>): List<SpanSegment> {
    val result = mutableListOf<SpanSegment>()
    val buffer = mutableListOf<FormattedSpan>()
    for (span in spans) {
        if (span is FormattedSpan.CodeBlock) {
            if (buffer.isNotEmpty()) {
                result += SpanSegment.InlineRun(buffer.toList())
                buffer.clear()
            }
            result += SpanSegment.CodeBlockItem(span)
        } else {
            buffer += span
        }
    }
    if (buffer.isNotEmpty()) {
        result += SpanSegment.InlineRun(buffer.toList())
    }
    return result
}

private val MIRC_COLORS = listOf(
    Color(0xFFFFFFFF), // 0 white
    Color(0xFF000000), // 1 black
    Color(0xFF00007F), // 2 blue
    Color(0xFF009300), // 3 green
    Color(0xFFFF0000), // 4 red
    Color(0xFF7F0000), // 5 brown
    Color(0xFF9C009C), // 6 purple
    Color(0xFFFC7F00), // 7 orange
    Color(0xFFFFFF00), // 8 yellow
    Color(0xFF00FC00), // 9 light green
    Color(0xFF009393), // 10 cyan
    Color(0xFF00FFFF), // 11 light cyan
    Color(0xFF0000FC), // 12 light blue
    Color(0xFFFF00FF), // 13 pink
    Color(0xFF7F7F7F), // 14 grey
    Color(0xFFD2D2D2), // 15 light grey
)

private fun mircColorOrNull(index: Int): Color? = MIRC_COLORS.getOrNull(index)
