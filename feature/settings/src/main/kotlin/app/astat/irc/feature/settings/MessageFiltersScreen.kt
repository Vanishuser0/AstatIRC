package app.astat.irc.feature.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.irc.filter.MessageFilterEngine
import app.astat.irc.core.model.RegexFilterRule

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageFiltersRoute(
    onBack: () -> Unit,
    highlightKey: String? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filters = uiState.preferences.messageFilters
    val astatColors = LocalAstatColors.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val listState = rememberLazyListState()

    var editingSharedRule by remember { mutableStateOf<RegexFilterRule?>(null) }
    var showAddSharedDialog by remember { mutableStateOf(false) }
    var showAddShadowBanDialog by remember { mutableStateOf(false) }
    var editingChannelId by remember { mutableStateOf<String?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val channelLookup = remember(uiState.channels) {
        uiState.channels.associateBy { it.id }
    }
    val channelFilterIds = remember(filters.channelRules, filters.excludedChannelIds) {
        (filters.channelRules.map { it.channelId } + filters.excludedChannelIds).distinct().sorted()
    }

    LaunchedEffect(highlightKey) {
        if (highlightKey == "filters_master") {
            listState.animateScrollToItem(0)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.filters_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.filters_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val raw = clipboard.getText()?.text.orEmpty()
                            viewModel.importFiltersJson(raw)
                                .onSuccess { count ->
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.filters_imported_toast, count),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.filters_import_failed_toast),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.filters_import),
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(filters.exportJson()))
                            Toast.makeText(
                                context,
                                resources.getString(R.string.filters_exported_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = stringResource(R.string.filters_export),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = if (windowMetrics.isExtraSmallWidth) 12.dp else 16.dp,
                    end = if (windowMetrics.isExtraSmallWidth) 12.dp else 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 36.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Master controls card
                item(key = "filters_master") {
                    SettingsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.filters_master_enable),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.filters_master_enable_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = filters.enabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateMessageFilters { it.copy(enabled = enabled) }
                                },
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.filters_enable_dm),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = stringResource(R.string.filters_enable_dm_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = filters.enableInDirectMessages,
                                onCheckedChange = { enabled ->
                                    viewModel.updateMessageFilters { it.copy(enableInDirectMessages = enabled) }
                                },
                            )
                        }
                    }
                }

                // Shared regex filters section
                item(key = "header_shared") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SectionTitle(stringResource(R.string.filters_section_shared))
                        FilledTonalButton(
                            onClick = { showAddSharedDialog = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.filters_add_btn),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }
                }

                item(key = "shared_card") {
                    SettingsCard {
                        if (filters.sharedRules.isEmpty()) {
                            Text(
                                text = stringResource(R.string.filters_empty_shared),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            filters.sharedRules.forEachIndexed { idx, rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingSharedRule = rule }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = rule.pattern,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = if (rule.enabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (rule.caseInsensitive) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (rule.enabled) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            border = BorderStroke(
                                                0.5.dp,
                                                if (rule.enabled) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                } else {
                                                    astatColors.bubbleBorder
                                                },
                                            ),
                                        ) {
                                            Text(
                                                text = "Aa",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = if (rule.enabled) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = rule.enabled,
                                        onCheckedChange = { checked ->
                                            viewModel.toggleSharedFilter(rule.id, checked)
                                        },
                                    )
                                }
                                if (idx < filters.sharedRules.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                                }
                            }
                        }
                    }
                }

                // Channel filters section
                item(key = "header_channels") {
                    SectionTitle(stringResource(R.string.filters_section_channels))
                }

                item(key = "channels_card") {
                    SettingsCard {
                        if (channelFilterIds.isEmpty()) {
                            Text(
                                text = stringResource(R.string.filters_empty_channels),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            channelFilterIds.forEachIndexed { idx, chId ->
                                val channel = channelLookup[chId]
                                val displayName = channel?.target ?: chId.substringAfter("::", chId)
                                val ruleCount = filters.rulesForChannel(chId).size
                                val excluded = filters.isChannelExcluded(chId)
                                val summary = when {
                                    ruleCount > 0 && excluded -> stringResource(
                                        R.string.filters_channel_summary_both,
                                        ruleCount,
                                    )
                                    excluded -> stringResource(R.string.filters_channel_summary_excluded)
                                    else -> stringResource(R.string.filters_channel_summary_rules, ruleCount)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingChannelId = chId }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (idx < channelFilterIds.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                                }
                            }
                        }
                    }
                }

                // ShadowBan section
                item(key = "header_shadowban") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SectionTitle(stringResource(R.string.filters_section_shadowban))
                        FilledTonalButton(
                            onClick = { showAddShadowBanDialog = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.filters_add_nick_btn),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            )
                        }
                    }
                }

                item(key = "shadowban_card") {
                    val sortedNicks = remember(filters.shadowBannedNicks) {
                        filters.shadowBannedNicks.sorted()
                    }
                    SettingsCard {
                        if (sortedNicks.isEmpty()) {
                            Text(
                                text = stringResource(R.string.filters_empty_shadowban),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            sortedNicks.forEachIndexed { idx, nick ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = nick,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { viewModel.removeShadowBanNick(nick) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.filters_dialog_delete),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (idx < sortedNicks.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                                }
                            }
                        }
                    }
                }

                // Destructive Clear All button
                item(key = "clear_all_btn") {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { showClearAllConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, astatColors.errorRose.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = astatColors.errorRose),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.filters_clear_all))
                    }
                }
            }
        }
    }

    if (showAddSharedDialog) {
        RegexRuleEditDialog(
            initialRule = null,
            onDismiss = { showAddSharedDialog = false },
            onSave = { pattern, caseInsensitive ->
                if (viewModel.addSharedFilter(pattern, caseInsensitive)) {
                    showAddSharedDialog = false
                }
            },
            onDelete = null,
        )
    }

    editingSharedRule?.let { rule ->
        RegexRuleEditDialog(
            initialRule = rule,
            onDismiss = { editingSharedRule = null },
            onSave = { pattern, caseInsensitive ->
                if (viewModel.updateSharedFilter(rule.id, pattern, caseInsensitive)) {
                    editingSharedRule = null
                }
            },
            onDelete = {
                viewModel.removeSharedFilter(rule.id)
                editingSharedRule = null
            },
        )
    }

    if (showAddShadowBanDialog) {
        var nickInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddShadowBanDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.filters_dialog_shadowban_title)) },
            text = {
                OutlinedTextField(
                    value = nickInput,
                    onValueChange = { nickInput = it },
                    placeholder = { Text(stringResource(R.string.filters_dialog_shadowban_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addShadowBanNick(nickInput)
                        showAddShadowBanDialog = false
                    },
                    enabled = nickInput.trim().isNotEmpty(),
                ) {
                    Text(stringResource(R.string.filters_dialog_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddShadowBanDialog = false }) {
                    Text(stringResource(R.string.filters_dialog_cancel))
                }
            },
        )
    }

    editingChannelId?.let { chId ->
        val channelName = channelLookup[chId]?.target ?: chId.substringAfter("::", chId)
        val rules = filters.rulesForChannel(chId)
        val excluded = filters.isChannelExcluded(chId)
        var newPattern by remember(chId) { mutableStateOf("") }
        val patternErr = remember(newPattern) {
            if (newPattern.isBlank()) null else MessageFilterEngine.validateRegex(newPattern)
        }
        AlertDialog(
            onDismissRequest = { editingChannelId = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.filters_dialog_channel_title, channelName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.filters_dialog_exclude_shared),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = excluded,
                            onCheckedChange = { viewModel.toggleChannelExcludeShared(chId, it) },
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                    rules.forEach { rule ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = rule.pattern,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { viewModel.toggleChannelFilter(chId, rule.id, it) },
                            )
                            IconButton(onClick = { viewModel.removeChannelFilter(chId, rule.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.filters_dialog_delete),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newPattern,
                        onValueChange = { newPattern = it },
                        label = { Text(stringResource(R.string.filters_dialog_pattern_label)) },
                        isError = patternErr != null,
                        supportingText = patternErr?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPattern.isNotBlank() && patternErr == null) {
                            viewModel.addChannelFilter(chId, newPattern, caseInsensitive = true)
                            newPattern = ""
                        } else {
                            editingChannelId = null
                        }
                    },
                    enabled = newPattern.isBlank() || patternErr == null,
                ) {
                    Text(
                        text = stringResource(
                            if (newPattern.isNotBlank()) R.string.filters_add_btn else R.string.filters_dialog_save,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingChannelId = null }) {
                    Text(stringResource(R.string.filters_dialog_cancel))
                }
            },
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.filters_clear_all_confirm_title)) },
            text = { Text(stringResource(R.string.filters_clear_all_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllFilters()
                        showClearAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = astatColors.errorRose),
                ) {
                    Text(stringResource(R.string.filters_clear_all_confirm_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) {
                    Text(stringResource(R.string.filters_dialog_cancel))
                }
            },
        )
    }
}

@Composable
private fun RegexRuleEditDialog(
    initialRule: RegexFilterRule?,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var pattern by remember(initialRule) { mutableStateOf(initialRule?.pattern.orEmpty()) }
    var caseInsensitive by remember(initialRule) { mutableStateOf(initialRule?.caseInsensitive ?: true) }
    val errorMsg = remember(pattern) {
        if (pattern.isBlank()) null else MessageFilterEngine.validateRegex(pattern)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                stringResource(
                    if (initialRule == null) R.string.filters_dialog_add_title else R.string.filters_dialog_edit_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text(stringResource(R.string.filters_dialog_pattern_label)) },
                    placeholder = { Text(stringResource(R.string.filters_dialog_pattern_hint)) },
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { err -> { Text(err) } },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { caseInsensitive = !caseInsensitive },
                ) {
                    Checkbox(
                        checked = caseInsensitive,
                        onCheckedChange = { caseInsensitive = it },
                    )
                    Text(
                        text = stringResource(R.string.filters_dialog_case_insensitive),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(pattern, caseInsensitive) },
                enabled = pattern.isNotBlank() && errorMsg == null,
            ) {
                Text(stringResource(R.string.filters_dialog_save))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.filters_dialog_delete),
                            color = LocalAstatColors.current.errorRose,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.filters_dialog_cancel))
                }
            }
        },
    )
}
