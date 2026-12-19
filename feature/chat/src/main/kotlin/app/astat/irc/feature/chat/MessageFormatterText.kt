package app.astat.irc.feature.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.irc.format.ZalgoSanitizer
import app.astat.irc.core.model.FormattedSpan
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.ceil

fun canInlineTimestampInFormattedContent(spans: ImmutableList<FormattedSpan>): Boolean =
    spans.isNotEmpty() && spans.last() !is FormattedSpan.CodeBlock

/**
 * Single-pass Telegram-style text + bottom-right timestamp layout (`ChatMessageCell.calcBackgroundWidth`):
 * - Measures text lines once via `rememberTextMeasurer()` with zero recomposition flicker.
 * - If `lastLineWidth + gap + timeWidth <= maxWidth`, places timestamp on the last line's baseline
 *   pinned flush to the bubble's bottom-right corner (`x = contentWidth - timeWidth`), adding zero height.
 * - Otherwise wraps timestamp cleanly onto a compact bottom-right line (`+2.dp`).
 */
@Composable
fun InlineTimestampTextLayout(
    text: AnnotatedString,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    timestamp: @Composable () -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.roundToPx() }
    val newLineGapPx = with(density) { 2.dp.roundToPx() }
    val baselineAdjustPx = with(density) { 1.dp.roundToPx() }

    Layout(
        modifier = modifier,
        content = {
            Text(text = text, style = textStyle)
            timestamp()
        },
    ) { measurables, constraints ->
        val maxWidth = constraints.maxWidth
        val timePlaceable = measurables[1].measure(
            constraints.copy(minWidth = 0, minHeight = 0),
        )
        val textLayout = textMeasurer.measure(
            text = text,
            style = textStyle,
            constraints = Constraints(maxWidth = maxWidth),
        )
        val lineCount = textLayout.lineCount.coerceAtLeast(1)
        var longestLineWidth = 0
        for (i in 0 until lineCount) {
            val lineW = ceil(textLayout.getLineRight(i) - textLayout.getLineLeft(i)).toInt()
            if (lineW > longestLineWidth) longestLineWidth = lineW
        }
        val lastLineIndex = lineCount - 1
        val lastLineWidth = ceil(
            textLayout.getLineRight(lastLineIndex) - textLayout.getLineLeft(lastLineIndex),
        ).toInt()

        val fitsOnLastLine = lastLineWidth + gapPx + timePlaceable.width <= maxWidth
        val textMaxWidth = longestLineWidth.coerceAtLeast(1).coerceAtMost(maxWidth)
        val textPlaceable = measurables[0].measure(
            Constraints(
                minWidth = 0,
                maxWidth = textMaxWidth,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            ),
        )

        val naturalWidth = if (fitsOnLastLine) {
            maxOf(longestLineWidth, lastLineWidth + gapPx + timePlaceable.width)
        } else {
            maxOf(longestLineWidth, timePlaceable.width)
        }
        val contentWidth = naturalWidth.coerceIn(constraints.minWidth, maxWidth)

        val totalHeight = if (fitsOnLastLine) {
            maxOf(textPlaceable.height, timePlaceable.height)
        } else {
            textPlaceable.height + newLineGapPx + timePlaceable.height
        }.coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(contentWidth, totalHeight) {
            textPlaceable.placeRelative(0, 0)
            val timeX = (contentWidth - timePlaceable.width).coerceAtLeast(0)
            val timeY = if (fitsOnLastLine) {
                (totalHeight - timePlaceable.height - baselineAdjustPx).coerceAtLeast(0)
            } else {
                textPlaceable.height + newLineGapPx
            }
            timePlaceable.placeRelative(timeX, timeY)
        }
    }
}

@Composable
fun MessageFormattedContent(
    spans: ImmutableList<FormattedSpan>,
    textColor: Color,
    isOutgoingBubble: Boolean,
    modifier: Modifier = Modifier,
    onChannelClick: (String) -> Unit = {},
    onOpenUrl: ((String) -> Unit)? = null,
    zalgoFilterEnabled: Boolean = false,
    inlineTrailingTimestamp: (@Composable () -> Unit)? = null,
) {
    val relayColors = LocalAstatColors.current
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val effectiveOpenUrl: (String) -> Unit = onOpenUrl ?: { url -> runCatching { uriHandler.openUri(url) } }

    val segments = remember(spans) { groupInlineAndBlockSpans(spans) }

    // Fast path for single inline text run with inline timestamp: avoid an intermediate Column
    // so CompactBubbleColumn's minWidth propagates directly into InlineTimestampTextLayout
    // and pins the timestamp flush to the bubble's bottom-right corner.
    val singleInlineRun = segments.singleOrNull() as? SpanSegment.InlineRun
    if (singleInlineRun != null && inlineTrailingTimestamp != null) {
        val linkColor = if (isOutgoingBubble) {
            Color.White.copy(alpha = 0.96f)
        } else {
            MaterialTheme.colorScheme.primary
        }
        val inlineCodeBg = if (isOutgoingBubble) {
            Color.White.copy(alpha = 0.18f)
        } else {
            relayColors.codeBackground
        }
        val annotated = remember(singleInlineRun.items, textColor, linkColor, inlineCodeBg, onChannelClick, effectiveOpenUrl, zalgoFilterEnabled) {
            buildFormattedAnnotatedString(
                items = singleInlineRun.items,
                textColor = textColor,
                linkColor = linkColor,
                inlineCodeBg = inlineCodeBg,
                onOpenUrl = effectiveOpenUrl,
                onChannelClick = onChannelClick,
                zalgoFilterEnabled = zalgoFilterEnabled,
            )
        }
        if (annotated.isNotEmpty()) {
            InlineTimestampTextLayout(
                text = annotated,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                modifier = modifier,
                timestamp = inlineTrailingTimestamp,
            )
        }
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        segments.forEachIndexed { segIndex, segment ->
            val isLastSegment = segIndex == segments.lastIndex
            when (segment) {
                is SpanSegment.InlineRun -> {
                    val linkColor = if (isOutgoingBubble) {
                        Color.White.copy(alpha = 0.96f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val inlineCodeBg = if (isOutgoingBubble) {
                        Color.White.copy(alpha = 0.18f)
                    } else {
                        relayColors.codeBackground
                    }

                    val annotated = remember(segment.items, textColor, linkColor, inlineCodeBg, onChannelClick, effectiveOpenUrl, zalgoFilterEnabled) {
                        buildFormattedAnnotatedString(
                            items = segment.items,
                            textColor = textColor,
                            linkColor = linkColor,
                            inlineCodeBg = inlineCodeBg,
                            onOpenUrl = effectiveOpenUrl,
                            onChannelClick = onChannelClick,
                            zalgoFilterEnabled = zalgoFilterEnabled,
                        )
                    }

                    if (annotated.isNotEmpty()) {
                        val bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor)
                        if (isLastSegment && inlineTrailingTimestamp != null) {
                            InlineTimestampTextLayout(
                                text = annotated,
                                textStyle = bodyStyle,
                                timestamp = inlineTrailingTimestamp,
                            )
                        } else {
                            Text(
                                text = annotated,
                                style = bodyStyle,
                            )
                        }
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

private fun buildFormattedAnnotatedString(
    items: List<FormattedSpan>,
    textColor: Color,
    linkColor: Color,
    inlineCodeBg: Color,
    onOpenUrl: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    zalgoFilterEnabled: Boolean,
): AnnotatedString = buildAnnotatedString {
    for (item in items) {
        when (item) {
            is FormattedSpan.StyledText -> {
                val displayText = if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(item.text) else item.text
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
                append(displayText)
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
                        linkInteractionListener = { onOpenUrl(item.url) },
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
                        linkInteractionListener = { onChannelClick(item.channelName) },
                    ),
                )
                append(item.text)
                pop()
            }
            is FormattedSpan.CodeBlock -> Unit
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
