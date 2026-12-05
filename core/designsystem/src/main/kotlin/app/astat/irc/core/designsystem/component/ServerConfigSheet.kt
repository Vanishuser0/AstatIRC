package app.astat.irc.core.designsystem.component

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.security.KeyChain
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.astat.irc.core.designsystem.R
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.SaslMechanism
import app.astat.irc.core.model.ServerTemplateId
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerConfigSheet(
    defaultNickname: String,
    initialConfig: IrcServerConfig? = null,
    onDismiss: () -> Unit,
    onConfirm: (IrcServerConfig) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val isEditing = initialConfig != null

    var template by remember {
        mutableStateOf(
            when {
                initialConfig?.isSandboxDemo == true -> ServerTemplateId.SANDBOX_DEMO
                initialConfig != null -> ServerTemplateId.CUSTOM
                else -> ServerTemplateId.LIBERA_CHAT
            },
        )
    }
    var name by remember { mutableStateOf(initialConfig?.name ?: "Libera.Chat") }
    var host by remember { mutableStateOf(initialConfig?.host ?: "irc.libera.chat") }
    var portText by remember { mutableStateOf((initialConfig?.port ?: 6697).toString()) }
    var useTls by remember { mutableStateOf(initialConfig?.useTls ?: true) }
    var nickname by remember { mutableStateOf(initialConfig?.nickname ?: defaultNickname) }
    var altNickname by remember { mutableStateOf(initialConfig?.altNickname ?: "") }
    var username by remember { mutableStateOf(initialConfig?.username ?: defaultNickname.lowercase()) }
    var realname by remember { mutableStateOf(initialConfig?.realname ?: "AstatIRC User") }
    var channelsCsv by remember {
        mutableStateOf(
            initialConfig?.autoJoinChannels?.joinToString(", ") ?: "#libera, #android",
        )
    }
    var serverPassword by remember { mutableStateOf(initialConfig?.serverPassword ?: "") }
    var acceptInvalidCerts by remember { mutableStateOf(initialConfig?.acceptInvalidCerts ?: false) }
    var clientCertAlias by remember { mutableStateOf(initialConfig?.clientCertAlias ?: "") }
    var saslMechanism by remember { mutableStateOf(initialConfig?.saslMechanism ?: SaslMechanism.NONE) }
    var saslUser by remember { mutableStateOf(initialConfig?.saslUsername ?: "") }
    var saslPass by remember { mutableStateOf(initialConfig?.saslPassword ?: "") }
    var keepAlive by remember { mutableStateOf(initialConfig?.keepAliveForeground ?: false) }

    var showAdvanced by remember {
        mutableStateOf(
            initialConfig != null && (
                initialConfig.serverPassword.isNotBlank() ||
                    initialConfig.acceptInvalidCerts ||
                    initialConfig.clientCertAlias.isNotBlank() ||
                    initialConfig.saslMechanism != SaslMechanism.NONE ||
                    initialConfig.altNickname.isNotBlank()
                ),
        )
    }

    fun applyTemplate(next: ServerTemplateId) {
        template = next
        when (next) {
            ServerTemplateId.LIBERA_CHAT -> {
                name = "Libera.Chat"
                host = "irc.libera.chat"
                portText = "6697"
                useTls = true
                channelsCsv = "#libera, #android"
                saslMechanism = SaslMechanism.NONE
                serverPassword = ""
                acceptInvalidCerts = false
            }
            ServerTemplateId.OFTC -> {
                name = "OFTC"
                host = "irc.oftc.net"
                portText = "6697"
                useTls = true
                channelsCsv = "#debian, #oftc"
                saslMechanism = SaslMechanism.NONE
                serverPassword = ""
                acceptInvalidCerts = false
            }
            ServerTemplateId.BOUNCER_ZNC_SOJU -> {
                name = "Bouncer (Soju / ZNC)"
                host = ""
                portText = "6697"
                useTls = true
                channelsCsv = ""
                saslMechanism = SaslMechanism.NONE
                showAdvanced = true
            }
            ServerTemplateId.SANDBOX_DEMO -> {
                name = "Astat Sandbox"
                host = "sandbox.astat.irc"
                portText = "6697"
                useTls = true
                channelsCsv = "#design-motion, #android-dev"
                saslMechanism = SaslMechanism.NONE
                serverPassword = ""
                acceptInvalidCerts = false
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

    fun handleHostChange(rawInput: String) {
        var cleaned = rawInput.trim()
        if (cleaned.startsWith("ircs://", ignoreCase = true)) {
            cleaned = cleaned.substring(7)
            useTls = true
            if (portText == "6667") portText = "6697"
        } else if (cleaned.startsWith("irc://", ignoreCase = true)) {
            cleaned = cleaned.substring(6)
            useTls = false
            if (portText == "6697") portText = "6667"
        }
        cleaned = cleaned.substringBefore('/')
        val colonIdx = cleaned.lastIndexOf(':')
        if (colonIdx > 0 && cleaned.count { it == ':' } == 1) {
            val possiblePort = cleaned.substring(colonIdx + 1)
            if (possiblePort.all(Char::isDigit) && possiblePort.isNotEmpty()) {
                portText = possiblePort.take(5)
                cleaned = cleaned.substring(0, colonIdx)
            }
        }
        host = cleaned
    }

    val sanitizedHost = host.trim()
    val parsedPort = portText.toIntOrNull()?.takeIf { it in 1..65535 }
    val canSave = sanitizedHost.isNotEmpty() && parsedPort != null && nickname.isNotBlank()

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
                text = stringResource(
                    if (isEditing) R.string.server_sheet_edit_title else R.string.server_sheet_add_title,
                ),
                style = MaterialTheme.typography.titleLarge,
            )

            if (!isEditing) {
                Text(
                    text = stringResource(R.string.server_sheet_template),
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
                        ServerTemplateId.BOUNCER_ZNC_SOJU to R.string.template_bouncer,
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
                    onValueChange = ::handleHostChange,
                    label = { Text(stringResource(R.string.field_host)) },
                    placeholder = { Text(stringResource(R.string.field_host_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(2.2f),
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                    label = { Text(stringResource(R.string.field_port)) },
                    singleLine = true,
                    isError = parsedPort == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it.replace(" ", "") },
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
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAdvanced = !showAdvanced },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.field_advanced_toggle),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (showAdvanced) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showAdvanced,
                    enter = expandVertically(AstatMotion.enterTween(reduceMotion, 200)) +
                        fadeIn(AstatMotion.enterTween(reduceMotion, 160)),
                    exit = shrinkVertically(AstatMotion.exitTween(reduceMotion, 150)) +
                        fadeOut(AstatMotion.exitTween(reduceMotion, 110)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = serverPassword,
                            onValueChange = { serverPassword = it },
                            label = { Text(stringResource(R.string.field_server_password)) },
                            placeholder = { Text(stringResource(R.string.field_server_password_hint)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = altNickname,
                                onValueChange = { altNickname = it.replace(" ", "") },
                                label = { Text(stringResource(R.string.field_alt_nickname)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it.replace(" ", "") },
                                label = { Text(stringResource(R.string.field_username)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        OutlinedTextField(
                            value = realname,
                            onValueChange = { realname = it },
                            label = { Text(stringResource(R.string.field_realname)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (useTls) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = stringResource(R.string.field_accept_self_signed),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Text(
                                        text = stringResource(R.string.field_accept_self_signed_desc),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = acceptInvalidCerts,
                                    onCheckedChange = { acceptInvalidCerts = it },
                                )
                            }
                        }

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
                        Text(
                            text = stringResource(
                                when (saslMechanism) {
                                    SaslMechanism.NONE -> R.string.sasl_hint_none
                                    SaslMechanism.PLAIN -> R.string.sasl_hint_plain
                                    SaslMechanism.SCRAM_SHA_256 -> R.string.sasl_hint_scram
                                    SaslMechanism.EXTERNAL -> R.string.sasl_hint_external
                                    SaslMechanism.NICKSERV -> R.string.sasl_hint_nickserv
                                },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (saslMechanism == SaslMechanism.PLAIN ||
                            saslMechanism == SaslMechanism.SCRAM_SHA_256 ||
                            saslMechanism == SaslMechanism.NICKSERV
                        ) {
                            if (saslMechanism == SaslMechanism.PLAIN ||
                                saslMechanism == SaslMechanism.SCRAM_SHA_256
                            ) {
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
                        } else if (saslMechanism == SaslMechanism.EXTERNAL) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.field_client_cert_alias),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Text(
                                    text = clientCertAlias.ifBlank {
                                        stringResource(R.string.field_client_cert_none)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (clientCertAlias.isNotBlank()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = {
                                            val activity = context.findActivity() ?: return@FilledTonalButton
                                            runCatching {
                                                KeyChain.choosePrivateKeyAlias(
                                                    activity,
                                                    { chosen ->
                                                        Handler(Looper.getMainLooper()).post {
                                                            if (!chosen.isNullOrBlank()) {
                                                                clientCertAlias = chosen
                                                            }
                                                        }
                                                    },
                                                    null,
                                                    null,
                                                    sanitizedHost.ifBlank { null },
                                                    parsedPort ?: -1,
                                                    clientCertAlias.ifBlank { null },
                                                )
                                            }
                                        },
                                    ) {
                                        Text(stringResource(R.string.field_client_cert_pick))
                                    }
                                    if (clientCertAlias.isNotBlank()) {
                                        TextButton(onClick = { clientCertAlias = "" }) {
                                            Text(stringResource(R.string.field_client_cert_clear))
                                        }
                                    }
                                }
                            }
                        }
                    }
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
                        val channels = channelsCsv.split(',')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { if (it.startsWith("#") || it.startsWith("&")) it else "#$it" }
                            .distinctBy { it.lowercase() }
                            .toImmutableList()
                        val config = IrcServerConfig(
                            id = initialConfig?.id ?: UUID.randomUUID().toString(),
                            name = name.trim().ifBlank { sanitizedHost },
                            host = sanitizedHost,
                            port = parsedPort ?: 6697,
                            useTls = useTls,
                            nickname = nickname.trim().ifBlank { "AstatUser" },
                            username = username.trim().ifBlank { nickname.trim().lowercase().ifBlank { "astat" } },
                            realname = realname.trim().ifBlank { "AstatIRC User" },
                            altNickname = altNickname.trim(),
                            serverPassword = serverPassword,
                            acceptInvalidCerts = acceptInvalidCerts,
                            clientCertAlias = clientCertAlias.trim(),
                            saslMechanism = saslMechanism,
                            saslUsername = saslUser.trim(),
                            saslPassword = saslPass,
                            autoJoinChannels = channels,
                            isSandboxDemo = initialConfig?.isSandboxDemo ?: (template == ServerTemplateId.SANDBOX_DEMO),
                            keepAliveForeground = keepAlive,
                            createdAtEpochMs = initialConfig?.createdAtEpochMs ?: System.currentTimeMillis(),
                            sortOrder = initialConfig?.sortOrder ?: 0,
                        )
                        onConfirm(config)
                        onDismiss()
                    },
                    enabled = canSave,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(stringResource(R.string.action_save_connect))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
