package app.astat.irc.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.designsystem.component.AstatAvatarBadge
import app.astat.irc.core.designsystem.component.DockDestination
import app.astat.irc.core.designsystem.component.FloatingGlassDock
import app.astat.irc.core.designsystem.component.GlassSurface
import app.astat.irc.core.designsystem.component.ServerConfigSheet
import app.astat.irc.core.designsystem.effect.statusAuroraBackground
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.format.ZalgoSanitizer
import app.astat.irc.core.model.ChannelDirectoryEntry
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.LocalNameOverrides
import app.astat.irc.core.model.MentionItem
import app.astat.irc.core.model.ServerStateSummary
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.collections.immutable.persistentListOf
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeRoute(
    onOpenChannel: (String) -> Unit,
    settingsTabContent: @Composable (PaddingValues) -> Unit,
    selectedChannelId: String? = null,
    prefillServer: IrcServerConfig? = null,
    onConsumedPrefill: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current
    val hazeState = rememberHazeState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showAddServerSheet by rememberSaveable { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<IrcServerConfig?>(null) }
    var actionChannel by remember { mutableStateOf<ChannelSummary?>(null) }
    var actionServer by remember { mutableStateOf<ServerStateSummary?>(null) }
    var consoleServerId by remember { mutableStateOf<String?>(null) }

    val hasAnyUnread = remember(uiState.channels) {
        uiState.channels.any { it.unreadCount > 0 || it.mentionCount > 0 }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val focusedErrorServer = remember(uiState.servers, uiState.selectedServerId) {
        val candidates = if (uiState.selectedServerId != null) {
            uiState.servers.filter { it.config.id == uiState.selectedServerId }
        } else {
            uiState.servers
        }
        candidates.firstOrNull { srv ->
            srv.connectionState is ConnectionState.Error ||
                (srv.connectionState is ConnectionState.Reconnecting &&
                    (srv.connectionState as ConnectionState.Reconnecting).lastError != null)
        }
    }

    val density = LocalDensity.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val tightHeader = windowMetrics.isTightHeader
    val outerHorizontalPadding = windowMetrics.horizontalOuterPaddingDp.dp
    var topChromeHeightPx by remember { mutableIntStateOf(0) }
    val fallbackChromeHeight = when {
        selectedTab == 3 -> 72.dp
        focusedErrorServer != null -> 174.dp
        else -> 120.dp
    }
    val measuredChromeHeight = if (topChromeHeightPx > 0) {
        with(density) { topChromeHeightPx.toDp() }
    } else {
        fallbackChromeHeight
    }
    val topVerticalMargin = if (windowMetrics.isShortHeight) 4.dp else 8.dp
    val dockBottomMargin = if (windowMetrics.isShortHeight) 8.dp else 14.dp
    val dockClearance = if (windowMetrics.isShortHeight || windowMetrics.isExtraSmallWidth) 86.dp else 96.dp
    val topContentPadding = statusBarTop + topVerticalMargin + measuredChromeHeight + 8.dp
    val bottomContentPadding = navBarBottom + dockClearance

    val destinations = listOf(
        DockDestination("chats", stringResource(R.string.dock_chats), Icons.Rounded.ChatBubbleOutline),
        DockDestination(
            "mentions",
            stringResource(R.string.dock_mentions),
            Icons.Rounded.AlternateEmail,
            badgeCount = uiState.unreadMentionCount,
        ),
        DockDestination("explore", stringResource(R.string.dock_explore), Icons.Rounded.Explore),
        DockDestination("settings", stringResource(R.string.dock_settings), Icons.Rounded.Settings),
    )

    val astatColors = LocalAstatColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (selectedTab == 3) MaterialTheme.colorScheme.background else astatColors.canvasSurface,
            ),
    ) {
        // Full-bleed content plane captured by Haze for refractive floating islands
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                    .fillMaxWidth(),
                transitionSpec = {
                    fadeIn(AstatMotion.enterTween(reduceMotion, 160)) togetherWith
                        fadeOut(AstatMotion.exitTween(reduceMotion, 110))
                },
                label = "home_tab_transition",
            ) { tab ->
                when (tab) {
                    0 -> ChatsTabList(
                        channels = uiState.channels,
                        selectedChannelId = selectedChannelId,
                        localNameOverrides = uiState.localNameOverrides,
                        zalgoFilterEnabled = uiState.zalgoFilterEnabled,
                        contentPadding = PaddingValues(
                            top = topContentPadding,
                            bottom = bottomContentPadding,
                        ),
                        onOpenChannel = onOpenChannel,
                        onLongClickChannel = { actionChannel = it },
                    )
                    1 -> MentionsTabList(
                        mentions = uiState.mentions,
                        localNameOverrides = uiState.localNameOverrides,
                        zalgoFilterEnabled = uiState.zalgoFilterEnabled,
                        contentPadding = PaddingValues(
                            top = topContentPadding,
                            bottom = bottomContentPadding,
                        ),
                        onOpenMention = { item ->
                            onOpenChannel(ChannelSummary.channelId(item.serverId, item.target))
                        },
                    )
                    2 -> ExploreTabContent(
                        servers = uiState.servers,
                        selectedServerId = uiState.selectedServerId,
                        directory = uiState.directory,
                        contentPadding = PaddingValues(
                            top = topContentPadding,
                            bottom = bottomContentPadding,
                        ),
                        onJoinChannel = { serverId, channelName ->
                            val normalized = ChannelSummary.normalizeChannelName(channelName)
                            if (normalized.isNotEmpty()) {
                                viewModel.joinChannel(serverId, normalized)
                                onOpenChannel(ChannelSummary.channelId(serverId, normalized))
                            }
                        },
                        onOpenChannel = onOpenChannel,
                        onRefresh = viewModel::refreshDirectory,
                    )
                    else -> settingsTabContent(
                        PaddingValues(
                            top = topContentPadding,
                            bottom = bottomContentPadding,
                            start = outerHorizontalPadding,
                            end = outerHorizontalPadding,
                        ),
                    )
                }
            }
        }

        // Unified Top Floating Glass Island (Title + Search + Integrated Network Tabs)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                .fillMaxWidth()
                .padding(
                    top = statusBarTop + topVerticalMargin,
                    start = outerHorizontalPadding,
                    end = outerHorizontalPadding,
                )
                .onSizeChanged { topChromeHeightPx = it.height },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassSurface(
                hazeState = hazeState,
                shape = RoundedCornerShape(26.dp),
                elevation = 10.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (tightHeader) 10.dp else 14.dp,
                                vertical = if (windowMetrics.isShortHeight) 4.dp else 6.dp,
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (windowMetrics.isShortHeight) 40.dp else 46.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (tightHeader) 28.dp else 30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Terminal,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(if (tightHeader) 16.dp else 18.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(if (tightHeader) 8.dp else 10.dp))
                            Text(
                                text = if (selectedTab == 3) {
                                    stringResource(R.string.dock_settings)
                                } else {
                                    stringResource(R.string.home_title)
                                },
                                style = if (tightHeader) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selectedTab != 3) {
                                val iconBtnMod = if (tightHeader) Modifier.size(38.dp) else Modifier
                                if (hasAnyUnread) {
                                    IconButton(onClick = viewModel::markAllRead, modifier = iconBtnMod) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = stringResource(R.string.home_mark_all_read),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        searchExpanded = !searchExpanded
                                        if (!searchExpanded) viewModel.updateSearchQuery("")
                                    },
                                    modifier = iconBtnMod,
                                ) {
                                    Icon(
                                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.home_search_hint),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                IconButton(onClick = { showAddServerSheet = true }, modifier = iconBtnMod) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.home_add_server),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = searchExpanded && selectedTab != 3,
                            enter = expandVertically(AstatMotion.enterTween(reduceMotion, 200)) +
                                fadeIn(AstatMotion.enterTween(reduceMotion, 160)),
                            exit = shrinkVertically(AstatMotion.exitTween(reduceMotion, 150)) +
                                fadeOut(AstatMotion.exitTween(reduceMotion, 110)),
                        ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = viewModel::updateSearchQuery,
                                placeholder = { Text(stringResource(R.string.home_search_hint)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 6.dp),
                            )
                        }
                    }

                    if (selectedTab != 3 && uiState.servers.isNotEmpty()) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = astatColors.subtleDivider,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                        Box(modifier = Modifier.padding(vertical = 7.dp)) {
                            ServerFilterRow(
                                servers = uiState.servers,
                                selectedServerId = uiState.selectedServerId,
                                onSelectServer = viewModel::selectServer,
                                onLongClickServer = { actionServer = it },
                            )
                        }
                    }
                }
            }

            if (selectedTab != 3) {
                focusedErrorServer?.let { errServer ->
                    ConnectionIssueBanner(
                        server = errServer,
                        onRetry = { viewModel.reconnectServer(errServer.config.id) },
                        onEdit = { editingServer = errServer.config },
                    )
                }
            }
        }

        // Floating glass bottom capsule dock
        FloatingGlassDock(
            destinations = destinations,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = windowMetrics.dockMaxWidthDp.dp)
                .padding(bottom = navBarBottom + dockBottomMargin, start = outerHorizontalPadding, end = outerHorizontalPadding)
                .fillMaxWidth(),
        )
    }

    val sheetInitialConfig = editingServer ?: prefillServer
    if (showAddServerSheet || sheetInitialConfig != null) {
        ServerConfigSheet(
            defaultNickname = uiState.defaultNickname,
            initialConfig = sheetInitialConfig,
            onDismiss = {
                showAddServerSheet = false
                editingServer = null
                if (prefillServer != null) onConsumedPrefill()
            },
            onConfirm = { config ->
                viewModel.saveAndConnectServer(config)
                if (prefillServer != null) onConsumedPrefill()
            },
        )
    }

    actionChannel?.let { targetChannel ->
        val isChan = targetChannel.type == ChannelType.CHANNEL
        AlertDialog(
            onDismissRequest = { actionChannel = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(targetChannel.target) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (targetChannel.unreadCount > 0 || targetChannel.mentionCount > 0) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.markChannelRead(targetChannel.id)
                                actionChannel = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.home_action_mark_read))
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            viewModel.leaveOrCloseChannel(targetChannel.id)
                            actionChannel = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (isChan) R.string.home_action_leave_channel else R.string.home_action_close_dm,
                            ),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionChannel = null }) {
                    Text(stringResource(R.string.home_action_close))
                }
            },
        )
    }

    actionServer?.let { srv ->
        val connected = srv.connectionState is ConnectionState.Connected
        AlertDialog(
            onDismissRequest = { actionServer = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(srv.config.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (connected) {
                                viewModel.disconnectServer(srv.config.id)
                            } else {
                                viewModel.reconnectServer(srv.config.id)
                            }
                            actionServer = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(
                                if (connected) R.string.home_server_disconnect else R.string.home_server_connect,
                            ),
                        )
                    }
                    if (!srv.config.isSandboxDemo) {
                        FilledTonalButton(
                            onClick = {
                                consoleServerId = srv.config.id
                                actionServer = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.home_server_console))
                        }
                        FilledTonalButton(
                            onClick = {
                                editingServer = srv.config
                                actionServer = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.home_action_edit_server))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionServer = null }) {
                    Text(stringResource(R.string.home_action_close))
                }
            },
        )
    }

    consoleServerId?.let { targetId ->
        val logs by viewModel.observeServerLogs(targetId)
            .collectAsStateWithLifecycle(initialValue = persistentListOf())
        AlertDialog(
            onDismissRequest = { consoleServerId = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.home_server_console)) },
            text = {
                if (logs.isEmpty()) {
                    Text(stringResource(R.string.home_logs_empty))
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
                TextButton(onClick = { consoleServerId = null }) {
                    Text(stringResource(R.string.home_action_close))
                }
            },
        )
    }
}

@Composable
private fun ConnectionIssueBanner(
    server: ServerStateSummary,
    onRetry: () -> Unit,
    onEdit: () -> Unit,
) {
    val msg = when (val st = server.connectionState) {
        is ConnectionState.Error -> stringResource(R.string.status_error, st.reason)
        is ConnectionState.Reconnecting -> stringResource(
            R.string.status_reconnecting_error,
            st.attempt,
            st.lastError.orEmpty(),
        )
        else -> ""
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${server.config.name}: $msg",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onEdit) {
                Text(stringResource(R.string.action_edit))
            }
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun ServerFilterRow(
    servers: List<ServerStateSummary>,
    selectedServerId: String?,
    onSelectServer: (String?) -> Unit,
    onLongClickServer: (ServerStateSummary) -> Unit = {},
) {
    val astatColors = LocalAstatColors.current
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        item(key = "all") {
            ServerPill(
                label = stringResource(R.string.home_filter_all),
                selected = selectedServerId == null,
                statusDotColor = null,
                isHandshakeActive = false,
                onClick = { onSelectServer(null) },
            )
        }
        items(servers, key = { it.config.id }) { srv ->
            val dotColor = when (srv.connectionState) {
                is ConnectionState.Connected -> astatColors.onlineGreen
                is ConnectionState.Connecting,
                is ConnectionState.Authenticating,
                is ConnectionState.SyncingHistory,
                is ConnectionState.Reconnecting,
                -> astatColors.connectingAmber
                is ConnectionState.Error -> astatColors.errorRose
                is ConnectionState.Disconnected -> MaterialTheme.colorScheme.outline
            }
            val handshaking = srv.connectionState is ConnectionState.Connecting ||
                srv.connectionState is ConnectionState.Authenticating ||
                srv.connectionState is ConnectionState.SyncingHistory
            ServerPill(
                label = srv.config.name,
                selected = selectedServerId == srv.config.id,
                statusDotColor = dotColor,
                isHandshakeActive = handshaking,
                onClick = { onSelectServer(srv.config.id) },
                onLongClick = { onLongClickServer(srv) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServerPill(
    label: String,
    selected: Boolean,
    statusDotColor: Color?,
    isHandshakeActive: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val astatColors = LocalAstatColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = AstatMotion.enterTween(reduceMotion, 160),
        label = "server_pill_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.Transparent else astatColors.bubbleBorder,
        animationSpec = AstatMotion.enterTween(reduceMotion, 160),
        label = "server_pill_border",
    )

    val windowMetrics = LocalAstatWindowMetrics.current
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(0.5.dp, borderColor),
        tonalElevation = 0.dp,
        modifier = Modifier
            .heightIn(min = 32.dp)
            .widthIn(max = if (windowMetrics.isExtraSmallWidth) 148.dp else 200.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (onLongClick != null) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                } else {
                    null
                },
            )
            .statusAuroraBackground(
                enabled = isHandshakeActive,
                cornerRadius = 16.dp,
            ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (windowMetrics.isExtraSmallWidth) 10.dp else 13.dp,
                vertical = 5.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (statusDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusDotColor),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChatsTabList(
    channels: List<ChannelSummary>,
    selectedChannelId: String?,
    localNameOverrides: LocalNameOverrides = LocalNameOverrides(),
    zalgoFilterEnabled: Boolean = false,
    contentPadding: PaddingValues,
    onOpenChannel: (String) -> Unit,
    onLongClickChannel: (ChannelSummary) -> Unit = {},
) {
    if (channels.isEmpty()) {
        EmptyStateCard(
            title = stringResource(R.string.home_empty_chats_title),
            subtitle = stringResource(R.string.home_empty_chats_desc),
            contentPadding = contentPadding,
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        itemsIndexed(channels, key = { _, ch -> ch.id }) { index, channel ->
            ChannelSummaryRow(
                channel = channel,
                localNameOverrides = localNameOverrides,
                zalgoFilterEnabled = zalgoFilterEnabled,
                isLast = index == channels.lastIndex,
                isSelected = selectedChannelId != null && selectedChannelId == channel.id,
                onClick = { onOpenChannel(channel.id) },
                onLongClick = { onLongClickChannel(channel) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelSummaryRow(
    channel: ChannelSummary,
    localNameOverrides: LocalNameOverrides = LocalNameOverrides(),
    zalgoFilterEnabled: Boolean = false,
    isLast: Boolean,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val seed = remember(channel.id) { IrcTextFormatter.nickColorSeed(channel.target) }
    val displayTarget = remember(channel.id, channel.target, localNameOverrides, zalgoFilterEnabled) {
        val raw = localNameOverrides.channelDisplayName(channel.id, channel.target)
        if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(raw) else raw
    }
    val astatColors = LocalAstatColors.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val hasAlert = channel.mentionCount > 0 || channel.unreadCount > 0
    val selectedBg = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (astatColors.isDark) 0.14f else 0.09f)
    } else {
        Color.Transparent
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(selectedBg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (windowMetrics.isExtraSmallWidth) 12.dp else 16.dp,
                    vertical = if (windowMetrics.isShortHeight) 9.dp else 11.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isZncModule = channel.type == ChannelType.DIRECT_MESSAGE &&
                channel.target.startsWith("*") && channel.target.length > 1
            AstatAvatarBadge(
                label = displayTarget,
                colorSeed = seed,
                isChannel = channel.type == ChannelType.CHANNEL,
                showOnlineDot = channel.type == ChannelType.DIRECT_MESSAGE && !isZncModule,
                isSystemModule = isZncModule,
                size = if (windowMetrics.isExtraSmallWidth) 46.dp else 52.dp,
            )

            Spacer(modifier = Modifier.width(if (windowMetrics.isExtraSmallWidth) 11.dp else 14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = displayTarget,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (hasAlert) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isZncModule) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                            ) {
                                Text(
                                    text = "ZNC",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    if (channel.lastTimestampEpochMs > 0L) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatClockTime(channel.lastTimestampEpochMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = when {
                                channel.mentionCount > 0 -> astatColors.mentionAccent
                                channel.unreadCount > 0 -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val onSurface = MaterialTheme.colorScheme.onSurface
                    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
                    val previewAnnotated = remember(
                        channel.lastMessagePreview,
                        channel.lastSenderNick,
                        channel.serverId,
                        channel.serverName,
                        localNameOverrides,
                        zalgoFilterEnabled,
                        onSurface,
                        onSurfaceVariant,
                    ) {
                        val rawPreview = IrcTextFormatter.plainPreview(channel.lastMessagePreview)
                        val cleanPreview = if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(rawPreview) else rawPreview
                        val resolvedSender = if (channel.lastSenderNick.isNotBlank()) {
                            val aliased = localNameOverrides.nickDisplayName(channel.serverId, channel.lastSenderNick)
                            if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(aliased) else aliased
                        } else {
                            ""
                        }
                        buildAnnotatedString {
                            when {
                                cleanPreview.isBlank() -> withStyle(SpanStyle(color = onSurfaceVariant)) {
                                    append(channel.serverName)
                                }
                                resolvedSender.isNotBlank() -> {
                                    withStyle(SpanStyle(color = onSurface, fontWeight = FontWeight.Medium)) {
                                        append(resolvedSender)
                                        append(": ")
                                    }
                                    withStyle(SpanStyle(color = onSurfaceVariant)) {
                                        append(cleanPreview)
                                    }
                                }
                                else -> withStyle(SpanStyle(color = onSurfaceVariant)) {
                                    append(cleanPreview)
                                }
                            }
                        }
                    }
                    Text(
                        text = previewAnnotated,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (channel.mentionCount > 0) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                .clip(CircleShape)
                                .background(astatColors.mentionAccent)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "@${channel.mentionCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = Color(0xFF1A1100),
                                maxLines = 1,
                            )
                        }
                    } else if (channel.unreadCount > 0) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = channel.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (!isLast) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = astatColors.subtleDivider,
                modifier = Modifier.padding(start = 82.dp, end = 16.dp),
            )
        }
    }
}

@Composable
private fun MentionsTabList(
    mentions: List<MentionItem>,
    localNameOverrides: LocalNameOverrides = LocalNameOverrides(),
    zalgoFilterEnabled: Boolean = false,
    contentPadding: PaddingValues,
    onOpenMention: (MentionItem) -> Unit,
) {
    val astatColors = LocalAstatColors.current
    if (mentions.isEmpty()) {
        EmptyStateCard(
            title = stringResource(R.string.home_empty_mentions_title),
            subtitle = stringResource(R.string.home_empty_mentions_desc),
            contentPadding = contentPadding,
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        itemsIndexed(mentions, key = { _, item -> item.messageId }) { index, item ->
            val senderSeed = remember(item.senderNick) { IrcTextFormatter.nickColorSeed(item.senderNick) }
            val displaySender = remember(item.serverId, item.senderNick, localNameOverrides, zalgoFilterEnabled) {
                val raw = localNameOverrides.nickDisplayName(item.serverId, item.senderNick)
                if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(raw) else raw
            }
            val displayTarget = remember(item.serverId, item.target, localNameOverrides, zalgoFilterEnabled) {
                val chId = ChannelSummary.channelId(item.serverId, item.target)
                val raw = localNameOverrides.channelDisplayName(chId, item.target)
                if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(raw) else raw
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenMention(item) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(3.dp)
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(astatColors.mentionAccent),
                    )
                    AstatAvatarBadge(
                        label = displaySender,
                        colorSeed = senderSeed,
                        isChannel = false,
                        size = 44.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = displaySender,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "· $displayTarget",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.isDirectMessage) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.mentions_dm_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Text(
                                text = formatClockTime(item.timestampEpochMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = IrcTextFormatter.plainPreview(item.excerpt),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.serverName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (index < mentions.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = astatColors.subtleDivider,
                        modifier = Modifier.padding(start = 86.dp, end = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreTabContent(
    servers: List<ServerStateSummary>,
    selectedServerId: String?,
    directory: List<ChannelDirectoryEntry>,
    contentPadding: PaddingValues,
    onJoinChannel: (String, String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    var quickJoinText by rememberSaveable { mutableStateOf("") }
    val targetServer = servers.firstOrNull { it.config.id == selectedServerId } ?: servers.firstOrNull()
    val astatColors = LocalAstatColors.current
    val dedupedDirectory = remember(directory) {
        directory.distinctBy { ChannelSummary.channelId(it.serverId, it.channelName) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "quick_join") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.explore_quick_join_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    targetServer?.let { srv ->
                        Text(
                            text = stringResource(R.string.explore_target_network, srv.config.name),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = quickJoinText,
                            onValueChange = { quickJoinText = it },
                            placeholder = { Text(stringResource(R.string.explore_channel_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                val srv = targetServer ?: return@Button
                                onJoinChannel(srv.config.id, quickJoinText)
                                quickJoinText = ""
                            },
                            enabled = targetServer != null &&
                                ChannelSummary.normalizeChannelName(quickJoinText).isNotEmpty(),
                            shape = CircleShape,
                        ) {
                            Text(stringResource(R.string.explore_join_action))
                        }
                    }
                }
            }
        }

        item(key = "directory_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.explore_directory_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.explore_refresh),
                    )
                }
            }
        }

        itemsIndexed(
            items = dedupedDirectory,
            key = { _, entry -> ChannelSummary.channelId(entry.serverId, entry.channelName) },
        ) { index, entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (entry.isJoined) {
                            onOpenChannel(ChannelSummary.channelId(entry.serverId, entry.channelName))
                        } else {
                            onJoinChannel(entry.serverId, entry.channelName)
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val dirSeed = remember(entry.channelName) { IrcTextFormatter.nickColorSeed(entry.channelName) }
                    AstatAvatarBadge(
                        label = entry.channelName,
                        colorSeed = dirSeed,
                        isChannel = true,
                        size = 44.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.channelName,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (entry.topic.isNotBlank()) {
                            Text(
                                text = entry.topic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${entry.serverName} · ${stringResource(R.string.explore_members_count, entry.memberCount)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    if (entry.isJoined) {
                        FilledTonalButton(
                            onClick = {
                                onOpenChannel(ChannelSummary.channelId(entry.serverId, entry.channelName))
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                        ) {
                            Text(stringResource(R.string.explore_open_action))
                        }
                    } else {
                        Button(
                            onClick = {
                                onJoinChannel(entry.serverId, entry.channelName)
                            },
                            shape = CircleShape,
                        ) {
                            Text(stringResource(R.string.explore_join_action))
                        }
                    }
                }
                if (index < dedupedDirectory.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = astatColors.subtleDivider,
                        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    subtitle: String,
    contentPadding: PaddingValues,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val CLOCK_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun formatClockTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(CLOCK_FORMATTER)
