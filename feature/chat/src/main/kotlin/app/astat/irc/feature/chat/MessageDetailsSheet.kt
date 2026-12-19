package app.astat.irc.feature.chat

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.irc.protocol.IrcMessageParser
import app.astat.irc.core.model.ChatMessage
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DETAILS_UTC_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS 'UTC'").withZone(ZoneOffset.UTC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageDetailsSheet(
    message: ChatMessage,
    serverName: String,
    channelTarget: String,
    localNickAlias: String?,
    isShadowBanned: Boolean,
    onDismiss: () -> Unit,
    onAddToFilter: (ChatMessage) -> Unit,
    onToggleShadowBan: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val astatColors = LocalAstatColors.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val resources = LocalResources.current

    val parsedFrame = remember(message.rawIrcLine) {
        message.rawIrcLine?.takeIf { it.isNotBlank() }?.let { IrcMessageParser.parse(it) }
    }
    val utcTimestamp = remember(message.timestampEpochMs) {
        DETAILS_UTC_FORMATTER.format(Instant.ofEpochMilli(message.timestampEpochMs))
    }
    val jsonExport = remember(message, serverName, channelTarget, parsedFrame, localNickAlias) {
        val obj = JSONObject().apply {
            put("id", message.id)
            put("msgId", message.msgId)
            put("serverId", message.serverId)
            put("serverName", serverName)
            put("channel", channelTarget)
            put("senderNick", message.senderNick)
            if (!localNickAlias.isNullOrBlank()) put("localNickAlias", localNickAlias)
            put("kind", message.kind.name)
            put("isMine", message.isMine)
            put("isMention", message.isMention)
            put("timestampEpochMs", message.timestampEpochMs)
            put("timestampUtc", utcTimestamp)
            put("rawContent", message.rawContent)
            parsedFrame?.prefix?.raw?.takeIf { it.isNotBlank() }?.let { put("ircPrefix", it) }
            parsedFrame?.command?.takeIf { it.isNotBlank() }?.let { put("ircCommand", it) }
            if (parsedFrame != null && parsedFrame.tags.isNotEmpty()) {
                val tagsObj = JSONObject()
                parsedFrame.tags.forEach { (k, v) -> tagsObj.put(k, v) }
                put("ircv3Tags", tagsObj)
            }
            message.rawIrcLine?.let { put("rawIrcLine", it) }
        }
        obj.toString(2)
    }

    fun copyValue(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        Toast.makeText(
            context,
            resources.getString(R.string.details_copied_value, label),
            Toast.LENGTH_SHORT,
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (windowMetrics.isExtraSmallWidth) 14.dp else 18.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header row: Message Details + Export JSON + Copy Raw
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.details_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(jsonExport))
                        Toast.makeText(
                            context,
                            resources.getString(R.string.details_json_exported),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.details_export_json),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                        maxLines = 1,
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        copyValue(
                            resources.getString(R.string.details_section_raw),
                            message.rawIrcLine ?: message.rawContent,
                        )
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.details_copy_raw),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // 1) Metadata card
            DetailsSectionLabel(stringResource(R.string.details_section_metadata))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = astatColors.canvasSurface.copy(alpha = 0.55f),
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val senderDisplay = if (!localNickAlias.isNullOrBlank()) {
                        "${message.senderNick} (${stringResource(R.string.chat_local_alias_badge, localNickAlias)})"
                    } else {
                        message.senderNick
                    }
                    val metaRows = buildList {
                        add(Triple(stringResource(R.string.details_field_msgid), message.msgId.ifBlank { message.id }, true))
                        add(Triple(stringResource(R.string.details_field_server), serverName.ifBlank { message.serverId }, false))
                        add(Triple(stringResource(R.string.details_field_channel), channelTarget, true))
                        add(Triple(stringResource(R.string.details_field_sender), senderDisplay, false))
                        parsedFrame?.prefix?.raw?.takeIf { it.isNotBlank() }?.let {
                            add(Triple(stringResource(R.string.details_field_prefix), it, true))
                        }
                        parsedFrame?.command?.takeIf { it.isNotBlank() }?.let {
                            add(Triple(stringResource(R.string.details_field_command), it, true))
                        }
                        add(Triple(stringResource(R.string.details_field_kind), message.kind.name, true))
                        add(
                            Triple(
                                stringResource(R.string.details_field_timestamp),
                                "$utcTimestamp · ${message.timestampEpochMs}",
                                true,
                            ),
                        )
                    }
                    metaRows.forEachIndexed { idx, (label, value, isMono) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { copyValue(label, value) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = value,
                                style = if (isMono) {
                                    MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                    )
                                } else {
                                    MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                },
                                color = if (label == stringResource(R.string.details_field_channel)) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (idx < metaRows.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                        }
                    }
                }
            }

            // 2) IRCv3 Tags card
            DetailsSectionLabel(stringResource(R.string.details_section_tags))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = astatColors.canvasSurface.copy(alpha = 0.55f),
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val tags = parsedFrame?.tags.orEmpty().entries.toList()
                if (tags.isEmpty()) {
                    Text(
                        text = stringResource(R.string.details_tags_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        tags.forEachIndexed { idx, (tagKey, tagValue) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { copyValue("@$tagKey", tagValue) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "@$tagKey",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = tagValue.ifEmpty { "true" },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.End,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            if (idx < tags.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                            }
                        }
                    }
                }
            }

            // 3) Raw IRCv3 Frame console
            DetailsSectionLabel(stringResource(R.string.details_section_raw))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = astatColors.canvasSurface,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectionContainer(modifier = Modifier.weight(1f)) {
                        Text(
                            text = message.rawIrcLine ?: message.rawContent,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = {
                            copyValue(
                                resources.getString(R.string.details_section_raw),
                                message.rawIrcLine ?: message.rawContent,
                            )
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.details_copy_raw),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // 4) Quick footer actions
            if (!message.isMine && message.senderNick != "*") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onAddToFilter(message)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.details_action_add_filter),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleShadowBan(message.senderNick)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isShadowBanned) astatColors.bubbleBorder else astatColors.errorRose.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = if (isShadowBanned) MaterialTheme.colorScheme.onSurface else astatColors.errorRose,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isShadowBanned) {
                                stringResource(R.string.chat_action_unshadowban, message.senderNick)
                            } else {
                                stringResource(R.string.details_action_shadowban)
                            },
                            color = if (isShadowBanned) MaterialTheme.colorScheme.onSurface else astatColors.errorRose,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DetailsSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp),
    )
}
