package app.astat.irc.feature.settings

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.designsystem.component.AstatAvatarBadge
import app.astat.irc.core.designsystem.component.AstatSegmentedControl
import app.astat.irc.core.designsystem.component.ServerConfigSheet
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.model.AccentPreset
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.DnsResolverMode
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.ThemeMode
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    contentPadding: PaddingValues,
    onOpenTranslatorSettings: (highlightKey: String?) -> Unit = {},
    onOpenMessageFilters: (highlightKey: String?) -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences
    val reduceMotion = LocalReduceMotion.current

    val astatColors = LocalAstatColors.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var editingServer by remember { mutableStateOf<IrcServerConfig?>(null) }
    var logsServerId by remember { mutableStateOf<String?>(null) }
    var reorderServersMode by remember { mutableStateOf(false) }
    var showEditNicknameDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var highlightedCardKey by remember { mutableStateOf<String?>(null) }
    var customDohDraft by remember(prefs.customDohUrls) { mutableStateOf(prefs.customDohUrls) }

    val searchResults = remember(searchQuery, context) {
        SettingsSearchIndex.search(context, searchQuery)
    }

    LaunchedEffect(highlightedCardKey) {
        if (highlightedCardKey != null) {
            delay(1_800L)
            highlightedCardKey = null
        }
    }

    LaunchedEffect(uiState.servers.size) {
        if (uiState.servers.size <= 1) {
            reorderServersMode = false
        }
    }

    val orderedMainKeys = remember {
        listOf(
            "settings_search",
            "profile_hero",
            "section_appearance",
            "theme_card",
            "layout_preview_card",
            "section_content_filters",
            "content_filters_card",
            "section_chat_interactions",
            "chat_interactions_card",
            "section_privacy",
            "privacy_card",
            "section_translation",
            "translation_entry_card",
            "section_network_dns",
            "network_dns_card",
            "section_network",
            "keepalive_card",
            "servers_header",
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "settings_search") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.settings_search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.settings_search_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                if (searchQuery.isNotBlank()) {
                    SettingsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_search_live_matches),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_search_found_count, searchResults.size),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (searchResults.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_search_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            searchResults.forEachIndexed { idx, result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            searchQuery = ""
                                            when (result.entry.destination) {
                                                SettingsDestination.MAIN -> {
                                                    val targetIndex = orderedMainKeys.indexOf(result.entry.targetItemKey)
                                                    if (targetIndex >= 0) {
                                                        highlightedCardKey = result.entry.targetItemKey
                                                        scope.launch {
                                                            listState.animateScrollToItem(targetIndex)
                                                        }
                                                    }
                                                }
                                                SettingsDestination.TRANSLATOR -> {
                                                    onOpenTranslatorSettings(result.entry.targetItemKey)
                                                }
                                                SettingsDestination.FILTERS -> {
                                                    onOpenMessageFilters(result.entry.targetItemKey)
                                                }
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = SettingsSearchIndex.highlightMatches(
                                                text = result.title,
                                                query = searchQuery,
                                                highlightColor = MaterialTheme.colorScheme.primary,
                                            ),
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${stringResource(R.string.settings_breadcrumb_root)} › ${result.category}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                if (idx < searchResults.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "profile_hero") {
            val hasActiveConnection = uiState.servers.any { it.connectionState is ConnectionState.Connected }
            val heroGradient = Brush.linearGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = if (astatColors.isDark) 0.16f else 0.08f),
                    MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            )
            Surface(
                onClick = { showEditNicknameDialog = true },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroGradient)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AstatAvatarBadge(
                        label = prefs.defaultNickname,
                        colorSeed = remember(prefs.defaultNickname) { prefs.defaultNickname.hashCode() },
                        isChannel = false,
                        showOnlineDot = hasActiveConnection,
                        highlightPrimary = true,
                        size = 60.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = prefs.defaultNickname,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.settings_profile_subtitle, uiState.servers.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FilledTonalIconButton(onClick = { showEditNicknameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.settings_profile_edit_title),
                        )
                    }
                }
            }
        }

        item(key = "section_appearance") {
            SectionTitle(stringResource(R.string.settings_section_appearance))
        }

        item(key = "theme_card") {
            SettingsCard(highlighted = highlightedCardKey == "theme_card") {
                Text(
                    text = stringResource(R.string.settings_theme_mode),
                    style = MaterialTheme.typography.titleMedium,
                )
                AstatSegmentedControl(
                    options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
                    ),
                    selectedOption = prefs.themeMode,
                    onSelect = viewModel::setThemeMode,
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(R.string.settings_dynamic_color_desc),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefs.dynamicColorEnabled,
                            onCheckedChange = viewModel::setDynamicColor,
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_accent_preset),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(presetNameRes(prefs.accentPreset)),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val color = presetSwatchColor(preset)
                        val selected = prefs.accentPreset == preset &&
                            (!prefs.dynamicColorEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.dynamicColorEnabled) {
                                        viewModel.setDynamicColor(false)
                                    }
                                    viewModel.setAccentPreset(preset)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_reduce_motion),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.settings_reduce_motion_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = prefs.reduceMotionOverride,
                        onCheckedChange = viewModel::setReduceMotion,
                    )
                }
            }
        }

        item(key = "layout_preview_card") {
            SettingsCard(highlighted = highlightedCardKey == "layout_preview_card") {
                Text(
                    text = stringResource(R.string.settings_chat_layout),
                    style = MaterialTheme.typography.titleMedium,
                )
                AstatSegmentedControl(
                    options = listOf(
                        MessageLayoutMode.MODERN_BUBBLE to stringResource(R.string.settings_layout_bubble),
                        MessageLayoutMode.COMMUNITY_STREAM to stringResource(R.string.settings_layout_stream),
                    ),
                    selectedOption = prefs.messageLayoutMode,
                    onSelect = viewModel::setMessageLayoutMode,
                )

                AnimatedContent(
                    targetState = prefs.messageLayoutMode,
                    transitionSpec = {
                        fadeIn(AstatMotion.enterTween(reduceMotion, 160)) togetherWith
                            fadeOut(AstatMotion.exitTween(reduceMotion, 110))
                    },
                    label = "layout_preview",
                ) { mode ->
                    LayoutPreviewMiniCard(mode)
                }
            }
        }

        item(key = "section_content_filters") {
            SectionTitle(stringResource(R.string.settings_section_content_filters))
        }

        item(key = "content_filters_card") {
            SettingsCard(highlighted = highlightedCardKey == "content_filters_card") {
                val activeCount = prefs.messageFilters.activeRuleCount()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMessageFilters(null) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FilterAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_message_filters_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                if (prefs.messageFilters.enabled) {
                                    R.string.settings_message_filters_subtitle_on
                                } else {
                                    R.string.settings_message_filters_subtitle_off
                                },
                                activeCount,
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_zalgo_filter),
                    subtitle = stringResource(R.string.settings_zalgo_filter_desc),
                    checked = prefs.zalgoFilterEnabled,
                    onCheckedChange = viewModel::setZalgoFilter,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_pangu_on_send),
                    subtitle = stringResource(R.string.settings_pangu_on_send_desc),
                    checked = prefs.panguOnSendEnabled,
                    onCheckedChange = viewModel::setPanguOnSend,
                )
            }
        }

        item(key = "section_chat_interactions") {
            SectionTitle(stringResource(R.string.settings_section_chat_interactions))
        }

        item(key = "chat_interactions_card") {
            SettingsCard(highlighted = highlightedCardKey == "chat_interactions_card") {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_hide_keyboard_scroll),
                    subtitle = stringResource(R.string.settings_hide_keyboard_scroll_desc),
                    checked = prefs.hideKeyboardOnScroll,
                    onCheckedChange = viewModel::setHideKeyboardOnScroll,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_confirm_open_link),
                    subtitle = stringResource(R.string.settings_confirm_open_link_desc),
                    checked = prefs.confirmBeforeOpenLink,
                    onCheckedChange = viewModel::setConfirmBeforeOpenLink,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_confirm_send_command),
                    subtitle = stringResource(R.string.settings_confirm_send_command_desc),
                    checked = prefs.confirmBeforeSendCommand,
                    onCheckedChange = viewModel::setConfirmBeforeSendCommand,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_composer_channel_hint),
                    subtitle = stringResource(R.string.settings_composer_channel_hint_desc),
                    checked = prefs.composerHintUseChannelName,
                    onCheckedChange = viewModel::setComposerHintUseChannelName,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_remember_clicked_replies),
                    subtitle = stringResource(R.string.settings_remember_clicked_replies_desc),
                    checked = prefs.rememberClickedReplies,
                    onCheckedChange = viewModel::setRememberClickedReplies,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_harmonize_nick_colors),
                    subtitle = stringResource(R.string.settings_harmonize_nick_colors_desc),
                    checked = prefs.harmonizeNickColors,
                    onCheckedChange = viewModel::setHarmonizeNickColors,
                )
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_local_name_overrides),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = astatColors.canvasSurface,
                        border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.settings_local_name_overrides_count,
                                prefs.localNameOverrides.totalCount(),
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.clearAllLocalNameOverrides()
                            Toast.makeText(
                                context,
                                resources.getString(R.string.settings_local_name_overrides_cleared),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        enabled = prefs.localNameOverrides.totalCount() > 0,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 34.dp),
                    ) {
                        Text(text = stringResource(R.string.settings_local_name_overrides_reset))
                    }
                }
            }
        }

        item(key = "section_privacy") {
            SectionTitle(stringResource(R.string.settings_section_privacy))
        }

        item(key = "privacy_card") {
            SettingsCard(highlighted = highlightedCardKey == "privacy_card") {
                val policies = listOf(
                    Triple(
                        MediaPrivacyPolicy.TRUSTED_HTTPS_ONLY,
                        R.string.settings_media_trusted,
                        R.string.settings_media_trusted_desc,
                    ),
                    Triple(
                        MediaPrivacyPolicy.ALWAYS_AUTO,
                        R.string.settings_media_auto,
                        R.string.settings_media_auto_desc,
                    ),
                    Triple(
                        MediaPrivacyPolicy.MANUAL_CLICK_ONLY,
                        R.string.settings_media_manual,
                        R.string.settings_media_manual_desc,
                    ),
                )
                policies.forEachIndexed { index, (policy, titleRes, descRes) ->
                    RadioOptionRow(
                        selected = prefs.mediaPrivacyPolicy == policy,
                        title = stringResource(titleRes),
                        subtitle = stringResource(descRes),
                        onClick = { viewModel.setMediaPrivacyPolicy(policy) },
                    )
                    if (index < policies.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = astatColors.subtleDivider,
                            modifier = Modifier.padding(start = 46.dp),
                        )
                    }
                }
            }
        }

        item(key = "section_translation") {
            SectionTitle(stringResource(R.string.settings_section_translation))
        }

        item(key = "translation_entry_card") {
            val transPrefs = prefs.translation
            Surface(
                onClick = { onOpenTranslatorSettings(null) },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(42.dp),
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_translation_entry_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.settings_translation_entry_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (transPrefs.enabled) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = if (transPrefs.enabled) {
                                transPrefs.providerDisplayTag()
                            } else {
                                stringResource(R.string.settings_translation_disabled_tag)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (transPrefs.enabled) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "section_network_dns") {
            SectionTitle(stringResource(R.string.settings_section_network_dns))
        }

        item(key = "network_dns_card") {
            SettingsCard(highlighted = highlightedCardKey == "network_dns_card") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_dns_resolver),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(
                            when (prefs.dnsResolverMode) {
                                DnsResolverMode.SYSTEM -> R.string.settings_dns_system
                                DnsResolverMode.BUILTIN_DOH -> R.string.settings_dns_builtin_doh
                                DnsResolverMode.CUSTOM_DOH -> R.string.settings_dns_custom_doh
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                AstatSegmentedControl(
                    options = listOf(
                        DnsResolverMode.SYSTEM to stringResource(R.string.settings_dns_system),
                        DnsResolverMode.BUILTIN_DOH to stringResource(R.string.settings_dns_builtin_doh),
                        DnsResolverMode.CUSTOM_DOH to stringResource(R.string.settings_dns_custom_doh),
                    ),
                    selectedOption = prefs.dnsResolverMode,
                    onSelect = viewModel::setDnsResolverMode,
                )
                if (prefs.dnsResolverMode == DnsResolverMode.CUSTOM_DOH) {
                    OutlinedTextField(
                        value = customDohDraft,
                        onValueChange = { next ->
                            customDohDraft = next
                            viewModel.setCustomDohUrls(next)
                        },
                        label = { Text(stringResource(R.string.settings_dns_custom_doh_label)) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.settings_dns_custom_doh_hint),
                                fontFamily = FontFamily.Monospace,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = astatColors.subtleDivider)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_dns_prefer_ipv6),
                    subtitle = stringResource(R.string.settings_dns_prefer_ipv6_desc),
                    checked = prefs.preferIpv6,
                    onCheckedChange = viewModel::setPreferIpv6,
                )
            }
        }

        item(key = "section_network") {
            SectionTitle(stringResource(R.string.settings_section_network))
        }

        item(key = "keepalive_card") {
            SettingsCard(highlighted = highlightedCardKey == "keepalive_card") {
                val policies = listOf(
                    Triple(
                        KeepAlivePolicy.SMART_DUAL,
                        R.string.settings_keepalive_smart,
                        R.string.settings_keepalive_smart_desc,
                    ),
                    Triple(
                        KeepAlivePolicy.ALWAYS_FOREGROUND,
                        R.string.settings_keepalive_fg,
                        R.string.settings_keepalive_fg_desc,
                    ),
                    Triple(
                        KeepAlivePolicy.ON_DEMAND_BOUNCER,
                        R.string.settings_keepalive_bouncer,
                        R.string.settings_keepalive_bouncer_desc,
                    ),
                )
                policies.forEachIndexed { index, (policy, titleRes, descRes) ->
                    RadioOptionRow(
                        selected = prefs.keepAlivePolicy == policy,
                        title = stringResource(titleRes),
                        subtitle = stringResource(descRes),
                        onClick = { viewModel.setKeepAlivePolicy(policy) },
                    )
                    if (index < policies.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = astatColors.subtleDivider,
                            modifier = Modifier.padding(start = 46.dp),
                        )
                    }
                }
            }
        }

        item(key = "servers_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SectionTitle(stringResource(R.string.settings_servers_title))
                }
                if (uiState.servers.size > 1) {
                    FilterChip(
                        selected = reorderServersMode,
                        onClick = { reorderServersMode = !reorderServersMode },
                        label = {
                            Text(
                                text = stringResource(
                                    if (reorderServersMode) {
                                        R.string.settings_servers_reorder_done
                                    } else {
                                        R.string.settings_servers_reorder
                                    },
                                ),
                                maxLines = 1,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (reorderServersMode) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }

        itemsIndexed(uiState.servers, key = { _, srv -> srv.config.id }) { index, srv ->
            val connected = srv.connectionState is ConnectionState.Connected
            val astatColors = LocalAstatColors.current
            val stateText = when (val st = srv.connectionState) {
                is ConnectionState.Connected -> {
                    val lat = st.latencyMs?.let { " · ${it}ms" }.orEmpty()
                    "${stringResource(R.string.settings_status_connected)}$lat"
                }
                is ConnectionState.Connecting -> stringResource(R.string.settings_status_connecting)
                is ConnectionState.Authenticating -> stringResource(R.string.settings_status_auth)
                is ConnectionState.SyncingHistory -> stringResource(R.string.settings_status_sync)
                is ConnectionState.Reconnecting -> stringResource(
                    R.string.settings_status_reconnecting,
                    st.attempt,
                    st.lastError.orEmpty(),
                )
                is ConnectionState.Error -> stringResource(R.string.settings_status_error, st.reason)
                is ConnectionState.Disconnected -> stringResource(R.string.settings_status_disconnected)
            }
            val stateColor = when (srv.connectionState) {
                is ConnectionState.Connected -> astatColors.onlineGreen
                is ConnectionState.Error -> astatColors.errorRose
                is ConnectionState.Reconnecting,
                is ConnectionState.Connecting,
                is ConnectionState.Authenticating,
                is ConnectionState.SyncingHistory,
                -> astatColors.connectingAmber
                is ConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(placementSpec = AstatMotion.spatialSpring(reduceMotion)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(stateColor),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = srv.config.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stateText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = stateColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = astatColors.canvasSurface,
                                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                            ) {
                                Text(
                                    text = if (srv.config.isSandboxDemo) {
                                        stringResource(R.string.settings_server_sandbox)
                                    } else {
                                        "${srv.config.host}:${srv.config.port}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                            if (reorderServersMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        if (reorderServersMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_server_order_position, index + 1),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { viewModel.moveServerUp(srv.config.id) },
                                        enabled = index > 0,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = stringResource(R.string.settings_server_move_up),
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = { viewModel.moveServerDown(srv.config.id) },
                                        enabled = index < uiState.servers.lastIndex,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = stringResource(R.string.settings_server_move_down),
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        if (connected) {
                                            viewModel.disconnectServer(srv.config.id)
                                        } else {
                                            viewModel.connectServer(srv.config.id)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 36.dp),
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (connected) R.string.settings_server_disconnect else R.string.settings_server_connect,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!srv.config.isSandboxDemo) {
                                        IconButton(onClick = { logsServerId = srv.config.id }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Terminal,
                                                contentDescription = stringResource(R.string.settings_server_logs),
                                            )
                                        }
                                        IconButton(onClick = { editingServer = srv.config }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = stringResource(R.string.settings_server_edit),
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteServer(srv.config.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.settings_server_delete),
                                            tint = astatColors.errorRose,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val caps = (srv.connectionState as? ConnectionState.Connected)?.activeCapabilities
                    if (!caps.isNullOrEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            caps.forEach { cap ->
                                Surface(
                                    shape = CircleShape,
                                    color = astatColors.canvasSurface,
                                    border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                                ) {
                                    Text(
                                        text = cap,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingServer?.let { serverToEdit ->
        ServerConfigSheet(
            defaultNickname = prefs.defaultNickname,
            initialConfig = serverToEdit,
            onDismiss = { editingServer = null },
            onConfirm = viewModel::saveAndConnectServer,
        )
    }

    logsServerId?.let { targetId ->
        val logs by viewModel.observeServerLogs(targetId)
            .collectAsStateWithLifecycle(initialValue = persistentListOf())
        AlertDialog(
            onDismissRequest = { logsServerId = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.settings_server_logs)) },
            text = {
                if (logs.isEmpty()) {
                    Text(stringResource(R.string.settings_server_logs_empty))
                } else {
                    SelectionContainer {
                        Text(
                            text = logs.joinToString("\n"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp,
                            ),
                            modifier = Modifier
                                .heightIn(max = windowMetrics.maxDialogHeightDp.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { logsServerId = null }) {
                    Text(stringResource(R.string.settings_server_close))
                }
            },
        )
    }

    if (showEditNicknameDialog) {
        var nickDraft by remember(prefs.defaultNickname) { mutableStateOf(prefs.defaultNickname) }
        AlertDialog(
            onDismissRequest = { showEditNicknameDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.settings_profile_edit_title)) },
            text = {
                OutlinedTextField(
                    value = nickDraft,
                    onValueChange = { nickDraft = it },
                    label = { Text(stringResource(R.string.settings_profile_nick_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setDefaultNickname(nickDraft)
                        showEditNicknameDialog = false
                    },
                    enabled = nickDraft.trim().isNotEmpty(),
                ) {
                    Text(stringResource(R.string.settings_profile_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNicknameDialog = false }) {
                    Text(stringResource(R.string.settings_server_close))
                }
            },
        )
    }
}

@Composable
private fun LayoutPreviewMiniCard(mode: MessageLayoutMode) {
    val astatColors = LocalAstatColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = astatColors.canvasSurface,
        border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (mode == MessageLayoutMode.MODERN_BUBBLE) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
                    color = astatColors.incomingBubble,
                ) {
                    Text(
                        text = stringResource(R.string.settings_preview_msg1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = astatColors.incomingOnBubble,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 16.dp, bottomEnd = 4.dp),
                    color = astatColors.outgoingBubble,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.settings_preview_msg2),
                        style = MaterialTheme.typography.bodyMedium,
                        color = astatColors.outgoingOnBubble,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                AstatAvatarBadge(
                    label = "E",
                    colorSeed = 7,
                    size = 30.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_preview_sender),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.settings_preview_msg1),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_preview_msg2),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
    )
}

@Composable
internal fun SettingsCard(
    highlighted: Boolean = false,
    content: @Composable () -> Unit,
) {
    val astatColors = LocalAstatColors.current
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) MaterialTheme.colorScheme.primary else astatColors.bubbleBorder,
        animationSpec = tween(durationMillis = 320),
        label = "settingsCardBorder",
    )
    val bgColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = if (astatColors.isDark) 0.14f else 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 320),
        label = "settingsCardBg",
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(if (highlighted) 1.25.dp else 0.5.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun RadioOptionRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun presetNameRes(preset: AccentPreset): Int = when (preset) {
    AccentPreset.OCEAN_INDIGO -> R.string.settings_preset_cobalt
    AccentPreset.EMERALD_TEAL -> R.string.settings_preset_emerald
    AccentPreset.CORAL_BLUSH -> R.string.settings_preset_coral
    AccentPreset.AMBER_SUN -> R.string.settings_preset_amber
    AccentPreset.MONO_SLATE -> R.string.settings_preset_slate
}

private fun presetSwatchColor(preset: AccentPreset): Color = when (preset) {
    AccentPreset.OCEAN_INDIGO -> Color(0xFF2F6FED)
    AccentPreset.EMERALD_TEAL -> Color(0xFF0E9F7F)
    AccentPreset.CORAL_BLUSH -> Color(0xFFE05263)
    AccentPreset.AMBER_SUN -> Color(0xFFD97706)
    AccentPreset.MONO_SLATE -> Color(0xFF475569)
}
