package app.relay.irc.feature.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.relay.irc.core.model.SaslMechanism
import app.relay.irc.core.model.ServerTemplateId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddServerSheet(
    defaultNickname: String,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        host: String,
        port: Int,
        useTls: Boolean,
        nickname: String,
        channelsCsv: String,
        saslMechanism: SaslMechanism,
        saslUsername: String,
        saslPassword: String,
        isSandboxDemo: Boolean,
        keepAliveForeground: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var template by remember { mutableStateOf(ServerTemplateId.LIBERA_CHAT) }
    var name by remember { mutableStateOf("Libera.Chat") }
    var host by remember { mutableStateOf("irc.libera.chat") }
    var portText by remember { mutableStateOf("6697") }
    var useTls by remember { mutableStateOf(true) }
    var nickname by remember { mutableStateOf(defaultNickname) }
    var channelsCsv by remember { mutableStateOf("#libera, #android") }
    var saslMechanism by remember { mutableStateOf(SaslMechanism.NONE) }
    var saslUser by remember { mutableStateOf("") }
    var saslPass by remember { mutableStateOf("") }
    var keepAlive by remember { mutableStateOf(false) }

    fun applyTemplate(next: ServerTemplateId) {
        template = next
        when (next) {
            ServerTemplateId.SANDBOX_DEMO -> {
                name = "Relay Sandbox"
                host = "sandbox.relay.irc"
                portText = "6697"
                useTls = true
                channelsCsv = "#design-motion, #android-dev"
                saslMechanism = SaslMechanism.NONE
            }
            ServerTemplateId.LIBERA_CHAT -> {
                name = "Libera.Chat"
                host = "irc.libera.chat"
                portText = "6697"
                useTls = true
                channelsCsv = "#libera, #android"
                saslMechanism = SaslMechanism.NONE
            }
            ServerTemplateId.OFTC -> {
                name = "OFTC"
                host = "irc.oftc.net"
                portText = "6697"
                useTls = true
                channelsCsv = "#debian, #oftc"
                saslMechanism = SaslMechanism.NONE
            }
            ServerTemplateId.ERGO_SOJU -> {
                name = "Soju / Ergo Bouncer"
                host = "bouncer.example.org"
                portText = "6697"
                useTls = true
                channelsCsv = ""
                saslMechanism = SaslMechanism.PLAIN
            }
            ServerTemplateId.CUSTOM -> {
                name = ""
                host = ""
                portText = "6697"
                useTls = true
                channelsCsv = "#general"
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.add_server_title),
                style = MaterialTheme.typography.titleLarge,
            )

            Text(
                text = stringResource(R.string.add_server_template),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    ServerTemplateId.LIBERA_CHAT to R.string.template_libera,
                    ServerTemplateId.OFTC to R.string.template_oftc,
                    ServerTemplateId.ERGO_SOJU to R.string.template_ergo,
                    ServerTemplateId.SANDBOX_DEMO to R.string.template_sandbox,
                    ServerTemplateId.CUSTOM to R.string.template_custom,
                ).forEach { (id, labelRes) ->
                    FilterChip(
                        selected = template == id,
                        onClick = { applyTemplate(id) },
                        label = { Text(stringResource(labelRes)) },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.field_server_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(stringResource(R.string.field_host)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(2.2f),
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                    label = { Text(stringResource(R.string.field_port)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text(stringResource(R.string.field_nickname)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = channelsCsv,
                onValueChange = { channelsCsv = it },
                label = { Text(stringResource(R.string.field_channels)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.field_use_tls),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = useTls,
                    onCheckedChange = {
                        useTls = it
                        if (portText == "6697" && !it) portText = "6667"
                        if (portText == "6667" && it) portText = "6697"
                    },
                )
            }

            if (template != ServerTemplateId.SANDBOX_DEMO) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.field_keep_alive),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(
                        checked = keepAlive,
                        onCheckedChange = { keepAlive = it },
                    )
                }

                Text(
                    text = stringResource(R.string.field_sasl_mech),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SaslMechanism.entries.forEach { mech ->
                        FilterChip(
                            selected = saslMechanism == mech,
                            onClick = { saslMechanism = mech },
                            label = { Text(mech.name) },
                        )
                    }
                }

                if (saslMechanism == SaslMechanism.PLAIN || saslMechanism == SaslMechanism.NICKSERV) {
                    if (saslMechanism == SaslMechanism.PLAIN) {
                        OutlinedTextField(
                            value = saslUser,
                            onValueChange = { saslUser = it },
                            label = { Text(stringResource(R.string.field_sasl_user)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(
                        value = saslPass,
                        onValueChange = { saslPass = it },
                        label = { Text(stringResource(R.string.field_sasl_pass)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 6697
                        onConfirm(
                            name,
                            host,
                            port,
                            useTls,
                            nickname,
                            channelsCsv,
                            saslMechanism,
                            saslUser,
                            saslPass,
                            template == ServerTemplateId.SANDBOX_DEMO,
                            keepAlive,
                        )
                        onDismiss()
                    },
                    enabled = host.isNotBlank(),
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(stringResource(R.string.action_connect))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
