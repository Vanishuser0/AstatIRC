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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.component.AstatAvatarBadge
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.ChannelMember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersSheet(
    members: List<ChannelMember>,
    onDismiss: () -> Unit,
    onStartDirectMessage: (String) -> Unit,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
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
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (ops.isNotEmpty()) {
                        item(key = "header_ops") {
                            MemberSectionHeader(stringResource(R.string.chat_role_ops), ops.size)
                        }
                        items(ops, key = { "op_${it.nick}" }) { member ->
                            MemberRow(member, onStartDirectMessage)
                        }
                    }
                    if (voiced.isNotEmpty()) {
                        item(key = "header_voice") {
                            MemberSectionHeader(stringResource(R.string.chat_role_voice), voiced.size)
                        }
                        items(voiced, key = { "voice_${it.nick}" }) { member ->
                            MemberRow(member, onStartDirectMessage)
                        }
                    }
                    if (regular.isNotEmpty()) {
                        item(key = "header_regular") {
                            MemberSectionHeader(stringResource(R.string.chat_role_members), regular.size)
                        }
                        items(regular, key = { "reg_${it.nick}" }) { member ->
                            MemberRow(member, onStartDirectMessage)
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
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun MemberRow(
    member: ChannelMember,
    onStartDirectMessage: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AstatAvatarBadge(
                label = member.nick,
                colorSeed = IrcTextFormatter.nickColorSeed(member.nick),
                size = 38.dp,
                showOnlineDot = !member.isAway,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${member.prefixSymbol}${member.nick}",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (member.isAway) {
                    Text(
                        text = stringResource(R.string.chat_member_away),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            FilledTonalButton(
                onClick = { onStartDirectMessage(member.nick) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.chat_member_start_dm),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
