package app.astat.irc.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.component.AstatAvatarBadge
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.format.ZalgoSanitizer
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.LocalNameOverrides

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersSheet(
    members: List<ChannelMember>,
    serverId: String = "",
    localNameOverrides: LocalNameOverrides = LocalNameOverrides(),
    zalgoFilterEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onStartDirectMessage: (String) -> Unit,
    onEditNickAlias: ((String) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val uniqueMembers = remember(members) {
        members.distinctBy { it.nick.lowercase() }
    }
    val ops = remember(uniqueMembers) { uniqueMembers.filter { it.rolePriority <= 3 } }
    val voiced = remember(uniqueMembers) { uniqueMembers.filter { it.rolePriority == 4 } }
    val regular = remember(uniqueMembers) { uniqueMembers.filter { it.rolePriority >= 5 } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        val windowMetrics = LocalAstatWindowMetrics.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (windowMetrics.isExtraSmallWidth) 14.dp else 20.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                text = stringResource(R.string.chat_members_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (members.isEmpty()) {
                Text(
                    text = stringResource(R.string.chat_members_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 28.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    if (ops.isNotEmpty()) {
                        item(key = "header_ops") {
                            MemberSectionHeader(stringResource(R.string.chat_role_ops), ops.size)
                        }
                        itemsIndexed(ops, key = { _, m -> "op_${m.nick}" }) { idx, member ->
                            MemberRow(
                                member = member,
                                localAlias = localNameOverrides.nickAliasOrNull(serverId, member.nick),
                                zalgoFilterEnabled = zalgoFilterEnabled,
                                showDivider = idx < ops.lastIndex,
                                onStartDirectMessage = onStartDirectMessage,
                                onEditNickAlias = onEditNickAlias,
                            )
                        }
                    }
                    if (voiced.isNotEmpty()) {
                        item(key = "header_voice") {
                            MemberSectionHeader(stringResource(R.string.chat_role_voice), voiced.size)
                        }
                        itemsIndexed(voiced, key = { _, m -> "voice_${m.nick}" }) { idx, member ->
                            MemberRow(
                                member = member,
                                localAlias = localNameOverrides.nickAliasOrNull(serverId, member.nick),
                                zalgoFilterEnabled = zalgoFilterEnabled,
                                showDivider = idx < voiced.lastIndex,
                                onStartDirectMessage = onStartDirectMessage,
                                onEditNickAlias = onEditNickAlias,
                            )
                        }
                    }
                    if (regular.isNotEmpty()) {
                        item(key = "header_regular") {
                            MemberSectionHeader(stringResource(R.string.chat_role_members), regular.size)
                        }
                        itemsIndexed(regular, key = { _, m -> "reg_${m.nick}" }) { idx, member ->
                            MemberRow(
                                member = member,
                                localAlias = localNameOverrides.nickAliasOrNull(serverId, member.nick),
                                zalgoFilterEnabled = zalgoFilterEnabled,
                                showDivider = idx < regular.lastIndex,
                                onStartDirectMessage = onStartDirectMessage,
                                onEditNickAlias = onEditNickAlias,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberSectionHeader(title: String, count: Int) {
    Text(
        text = "$title · $count",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun MemberRow(
    member: ChannelMember,
    localAlias: String?,
    zalgoFilterEnabled: Boolean,
    showDivider: Boolean,
    onStartDirectMessage: (String) -> Unit,
    onEditNickAlias: ((String) -> Unit)?,
) {
    val astatColors = LocalAstatColors.current
    val cleanNick = remember(member.nick, zalgoFilterEnabled) {
        if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(member.nick) else member.nick
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AstatAvatarBadge(
                label = localAlias ?: cleanNick,
                colorSeed = IrcTextFormatter.nickColorSeed(member.nick),
                size = 40.dp,
                showOnlineDot = !member.isAway,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${member.prefixSymbol}${localAlias ?: cleanNick}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!localAlias.isNullOrBlank()) {
                    Text(
                        text = cleanNick,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (member.isAway) {
                    Text(
                        text = stringResource(R.string.chat_member_away),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onEditNickAlias != null) {
                IconButton(onClick = { onEditNickAlias(member.nick) }) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.chat_action_set_local_name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            FilledTonalButton(
                onClick = { onStartDirectMessage(member.nick) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.chat_member_start_dm),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = astatColors.subtleDivider,
                modifier = Modifier.padding(start = 52.dp),
            )
        }
    }
}
