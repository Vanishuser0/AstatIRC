package app.astat.irc.feature.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.data.repository.SendActionResult
import app.astat.irc.core.designsystem.component.GlassSurface
import app.astat.irc.core.designsystem.component.AstatAvatarBadge
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.nickAccentColor
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.BubbleGroupPosition
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.MediaAttachment
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MediaTrustLevel
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.ReactionCount
import app.astat.irc.core.model.TypingUser
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

private val QUICK_REACTIONS = listOf("👍", "❤️", "😂", "🎉", "👀", "🚀")
private val QUICK_SLASH_COMMANDS = listOf(
    "/me ",
    "/join #",
    "/part",
    "/nick ",
    "/whois ",
    "/topic ",
    "/kick ",
    "/msg ",
    "/notice ",
    "/away ",
    "/clear",
    "/quote ",
)

@Composable
fun ChatRoute(
    onBack: () -> Unit,
    onNavigateToChannel: (String) -> Unit,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current
    val hazeState = rememberHazeState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    var draftText by remember { mutableStateOf("") }
    var showMembersSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showConsoleDialog by remember { mutableStateOf(false) }
    var menuMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var inspectRawMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var fullScreenImageUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.navigationActions.collect { action ->
            when (action) {
                is SendActionResult.NavigateToChannel -> onNavigateToChannel(action.channelId)
                SendActionResult.NavigateBack -> onBack()
                SendActionResult.Sent -> Unit
            }
        }
    }

    val insertNickMention: (String) -> Unit = { nick ->
        val clean = nick.trim()
        if (clean.isNotEmpty()) {
            draftText = when {
                draftText.isBlank() -> "$clean: "
                draftText.endsWith(" ") -> "$draftText$clean "
                else -> "$draftText @$clean "
            }
        }
    }

    val channel = uiState.channel
    val channelTarget = channel?.target ?: uiState.channelId.substringAfter("::", "#chat")
    val isChannel = channel?.type != ChannelType.DIRECT_MESSAGE
    val avatarSeed = remember(uiState.channelId) { IrcTextFormatter.nickColorSeed(channelTarget) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current
    val hasTopicStrip = isChannel && !channel?.topic.isNullOrBlank()
    var topChromeHeightPx by remember { mutableIntStateOf(0) }
    val fallbackChromeHeight = if (hasTopicStrip) 114.dp else 72.dp
    val measuredChromeHeight = if (topChromeHeightPx > 0) {
        with(density) { topChromeHeightPx.toDp() }
    } else {
        fallbackChromeHeight
    }
    val topMessagePadding = statusBarTop + 8.dp + measuredChromeHeight + 8.dp

    // Scroll to latest message when new message arrives if near bottom
    val reversedMessages = remember(uiState.messages) { uiState.messages.asReversed() }
    var hasSettledInitialList by remember(uiState.channelId) { mutableStateOf(false) }
    var lastNewestMsgId by remember(uiState.channelId) { mutableStateOf<String?>(null) }
    val showScrollToBottom by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 2 }
    }

    val newestId = reversedMessages.firstOrNull()?.id
    LaunchedEffect(newestId) {
        viewModel.markRead()
        if (newestId != null) {
            if (!hasSettledInitialList) {
                listState.scrollToItem(0)
                hasSettledInitialList = true
            } else if (newestId != lastNewestMsgId && listState.firstVisibleItemIndex <= 2) {
                listState.animateScrollToItem(0)
            }
            lastNewestMsgId = newestId
        }
    }

    val autocompleteMembers = remember(draftText, uiState.members) {
        val lastToken = draftText.substringAfterLast(' ')
        if (lastToken.startsWith("/")) {
            emptyList()
        } else {
            val hasAt = lastToken.startsWith("@")
            val query = if (hasAt) lastToken.substring(1) else lastToken
            if (!hasAt && query.length < 2) {
                emptyList()
            } else {
                uiState.members
                    .filter { it.nick.startsWith(query, ignoreCase = true) }
                    .take(6)
            }
        }
    }

    val autocompleteCommands = remember(draftText) {
        if (!draftText.startsWith("/") || ' ' in draftText || draftText.startsWith("//")) {
            emptyList()
        } else {
            QUICK_SLASH_COMMANDS.filter { it.trim().startsWith(draftText.lowercase()) }
        }
    }

    val backdropBlur by animateDpAsState(
        targetValue = if (menuMessage != null) 14.dp else 0.dp,
        animationSpec = AstatMotion.effectsSpring(reduceMotion),
        label = "context_menu_blur",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Main chat scaffold (blurred only while context menu is open)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdropBlur > 0.dp) Modifier.blur(backdropBlur) else Modifier),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                        contentPadding = PaddingValues(
                            top = topMessagePadding,
                            bottom = 14.dp,
                            start = 12.dp,
                            end = 12.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (uiState.typingUsers.isNotEmpty()) {
                            item(key = "typing_indicator") {
                                TypingIndicatorRow(users = uiState.typingUsers)
                            }
                        }

                        itemsIndexed(
                            items = reversedMessages,
                            key = { _, msg -> msg.id },
                            contentType = { _, msg -> "${uiState.preferences.messageLayoutMode}_${msg.kind}" },
                        ) { index, message ->
                            val msgDate = remember(message.timestampEpochMs) {
                                Instant.ofEpochMilli(message.timestampEpochMs)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                            }
                            val olderMsgDate = reversedMessages.getOrNull(index + 1)?.let { older ->
                                Instant.ofEpochMilli(older.timestampEpochMs)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                            }
                            Column(
                                modifier = if (hasSettledInitialList) {
                                    Modifier.animateItem(
                                        fadeInSpec = AstatMotion.effectsSpring(reduceMotion),
                                        placementSpec = null,
                                    )
                                } else {
                                    Modifier
                                },
                            ) {
                                if (msgDate != olderMsgDate) {
                                    DateSeparatorPill(date = msgDate)
                                }
                                SwipeToReplyWrapper(
                                    onTriggerReply = { viewModel.setReplyTarget(message) },
                                ) {
                                    if (uiState.preferences.messageLayoutMode == MessageLayoutMode.MODERN_BUBBLE) {
                                        ModernBubbleRow(
                                            message = message,
                                            privacyPolicy = uiState.preferences.mediaPrivacyPolicy,
                                            unlockedUrls = uiState.unlockedMediaUrls,
                                            onUnlockMedia = viewModel::unlockMediaUrl,
                                            onOpenImage = { fullScreenImageUrl = it },
                                            onChannelClick = viewModel::joinAndOpenChannel,
                                            onNickClick = insertNickMention,
                                            onToggleReaction = { emoji ->
                                                viewModel.toggleReaction(message.msgId, emoji)
                                            },
                                            onLongPress = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuMessage = message
                                            },
                                        )
                                    } else {
                                        CommunityStreamRow(
                                            message = message,
                                            privacyPolicy = uiState.preferences.mediaPrivacyPolicy,
                                            unlockedUrls = uiState.unlockedMediaUrls,
                                            onUnlockMedia = viewModel::unlockMediaUrl,
                                            onOpenImage = { fullScreenImageUrl = it },
                                            onChannelClick = viewModel::joinAndOpenChannel,
                                            onNickClick = insertNickMention,
                                            onToggleReaction = { emoji ->
                                                viewModel.toggleReaction(message.msgId, emoji)
                                            },
                                            onLongPress = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuMessage = message
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        if (reversedMessages.isNotEmpty()) {
                            item(key = "load_older_history") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        onClick = viewModel::loadOlderMessages,
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.chat_load_older),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Scroll-to-Bottom Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollToBottom,
                        enter = scaleIn(
                            animationSpec = AstatMotion.enterTween(reduceMotion, 180),
                            initialScale = 0.88f,
                        ) + fadeIn(AstatMotion.enterTween(reduceMotion, 160)),
                        exit = scaleOut(
                            animationSpec = AstatMotion.exitTween(reduceMotion, 130),
                            targetScale = 0.88f,
                        ) + fadeOut(AstatMotion.exitTween(reduceMotion, 120)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp),
                    ) {
                        GlassSurface(
                            hazeState = hazeState,
                            shape = CircleShape,
                            elevation = 10.dp,
                            modifier = Modifier.clickable {
                                scope.launch { listState.animateScrollToItem(0) }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = stringResource(R.string.chat_scroll_bottom),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    // Unified Top Floating Glass Island (Header + Integrated Pinned Topic Strip)
                    val topIslandColors = LocalAstatColors.current
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = statusBarTop + 8.dp, start = 12.dp, end = 12.dp)
                            .onSizeChanged { topChromeHeightPx = it.height },
                    ) {
                        GlassSurface(
                            hazeState = hazeState,
                            shape = RoundedCornerShape(26.dp),
                            elevation = 10.dp,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.chat_back),
                                    )
                                }

                                AstatAvatarBadge(
                                    label = channelTarget,
                                    colorSeed = avatarSeed,
                                    isChannel = isChannel,
                                    showOnlineDot = !isChannel,
                                    size = 38.dp,
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = isChannel) { showTopicDialog = true }
                                        .padding(vertical = 2.dp),
                                ) {
                                    Text(
                                        text = channelTarget,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val memberCount = uiState.members.size.coerceAtLeast(channel?.memberCount ?: 0)
                                    val subtitle = when {
                                        isChannel && channel?.serverName?.isNotBlank() == true && memberCount > 0 ->
                                            stringResource(R.string.chat_members_summary, channel.serverName, memberCount)
                                        else -> channel?.serverName.orEmpty()
                                    }
                                    if (subtitle.isNotBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                            IconButton(onClick = viewModel::toggleLayoutMode) {
                                Icon(
                                    imageVector = if (uiState.preferences.messageLayoutMode == MessageLayoutMode.MODERN_BUBBLE) {
                                        Icons.Rounded.ViewStream
                                    } else {
                                        Icons.Rounded.ViewAgenda
                                    },
                                    contentDescription = stringResource(R.string.chat_toggle_layout),
                                )
                            }

                            if (isChannel) {
                                Surface(
                                    onClick = { showMembersSheet = true },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.5.dp, topIslandColors.bubbleBorder),
                                    modifier = Modifier.padding(end = 2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Group,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.chat_members_count,
                                                uiState.members.size.coerceAtLeast(channel?.memberCount ?: 0),
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                        )
                                    }
                                }
                            }

                            Box {
                                IconButton(onClick = { showMoreMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.chat_more_actions),
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                ) {
                                    if (isChannel) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_topic_title)) },
                                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                showTopicDialog = true
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.chat_search_title)) },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showSearchDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.chat_load_older)) },
                                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.loadOlderMessages()
                                        },
                                    )
                                    if (channel?.serverId != null) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_server_console)) },
                                            leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                showConsoleDialog = true
                                            },
                                        )
                                    }
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(
                                                    if (isChannel) R.string.chat_leave_channel else R.string.chat_close_dm,
                                                ),
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.leaveOrCloseChannel()
                                        },
                                    )
                                }
                            }
                        }

                                AnimatedVisibility(
                                    visible = hasTopicStrip,
                                    enter = expandVertically(AstatMotion.enterTween(reduceMotion, 190)) +
                                        fadeIn(AstatMotion.enterTween(reduceMotion, 160)),
                                    exit = shrinkVertically(AstatMotion.exitTween(reduceMotion, 140)) +
                                        fadeOut(AstatMotion.exitTween(reduceMotion, 110)),
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = topIslandColors.subtleDivider,
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                        )
                                        PinnedTopicStrip(
                                            topic = channel?.topic.orEmpty(),
                                            onClick = { showTopicDialog = true },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (autocompleteMembers.isNotEmpty() || autocompleteCommands.isNotEmpty()) {
                    val autoColors = LocalAstatColors.current
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(autocompleteCommands, key = { "cmd_$it" }) { cmd ->
                            Surface(
                                onClick = { draftText = cmd },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.5.dp, autoColors.bubbleBorder),
                            ) {
                                Text(
                                    text = cmd.trim(),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        items(autocompleteMembers, key = { "nick_${it.nick.lowercase()}" }) { member ->
                            Surface(
                                onClick = {
                                    val prefixLen = draftText.lastIndexOf(' ')
                                    val completed = if (prefixLen < 0) {
                                        "${member.nick}: "
                                    } else {
                                        "${draftText.substring(0, prefixLen + 1)}${member.nick} "
                                    }
                                    draftText = completed
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            ) {
                                Text(
                                    text = "${member.prefixSymbol}${member.nick}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Floating Glass Composer docked gracefully above IME & nav bar
                ChatComposerBar(
                    channelTarget = channelTarget,
                    draftText = draftText,
                    replyingTo = uiState.replyingTo,
                    hazeState = hazeState,
                    onDraftChanged = { next ->
                        draftText = next
                        viewModel.notifyTyping(next.isNotBlank())
                    },
                    onToggleSlash = {
                        draftText = when {
                            draftText == "/" -> ""
                            draftText.isBlank() -> "/"
                            draftText.startsWith("/") -> draftText
                            else -> "/$draftText"
                        }
                    },
                    onCancelReply = { viewModel.setReplyTarget(null) },
                    onSend = {
                        viewModel.sendMessage(draftText)
                        draftText = ""
                    },
                )
            }
        }

        // Long-press Backdrop Blur Context Overlay & Quick Reactions
        AnimatedVisibility(
            visible = menuMessage != null,
            enter = fadeIn(AstatMotion.enterTween(reduceMotion, 190)) +
                scaleIn(animationSpec = AstatMotion.enterTween(reduceMotion, 190), initialScale = 0.94f),
            exit = fadeOut(AstatMotion.exitTween(reduceMotion, 130)) +
                scaleOut(animationSpec = AstatMotion.exitTween(reduceMotion, 130), targetScale = 0.94f),
        ) {
            val targetMsg = menuMessage
            if (targetMsg != null) {
                MessageContextMenuOverlay(
                    message = targetMsg,
                    onDismiss = { menuMessage = null },
                    onReact = { emoji ->
                        viewModel.toggleReaction(targetMsg.msgId, emoji)
                        menuMessage = null
                    },
                    onReply = {
                        viewModel.setReplyTarget(targetMsg)
                        menuMessage = null
                    },
                    onCopy = {
                        clipboard.setText(AnnotatedString(IrcTextFormatter.stripFormatting(targetMsg.rawContent)))
                        menuMessage = null
                    },
                    onInspectRaw = {
                        inspectRawMessage = targetMsg
                        menuMessage = null
                    },
                )
            }
        }

        // Fullscreen pinch-to-zoom Image Viewer
        AnimatedVisibility(
            visible = fullScreenImageUrl != null,
            enter = fadeIn(AstatMotion.enterTween(reduceMotion, 200)) +
                scaleIn(initialScale = 0.94f, animationSpec = AstatMotion.enterTween(reduceMotion, 200)),
            exit = fadeOut(AstatMotion.exitTween(reduceMotion, 140)) +
                scaleOut(targetScale = 0.94f, animationSpec = AstatMotion.exitTween(reduceMotion, 140)),
        ) {
            fullScreenImageUrl?.let { url ->
                MediaViewerOverlay(
                    imageUrl = url,
                    onDismiss = { fullScreenImageUrl = null },
                )
            }
        }
    }

    if (showMembersSheet) {
        MembersSheet(
            members = uiState.members,
            onDismiss = { showMembersSheet = false },
            onStartDirectMessage = { nick ->
                showMembersSheet = false
                scope.launch {
                    val dmId = viewModel.openDirectMessage(nick)
                    if (dmId != null) onNavigateToChannel(dmId)
                }
            },
        )
    }

    inspectRawMessage?.let { rawMsg ->
        AlertDialog(
            onDismissRequest = { inspectRawMessage = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_raw_frame_title)) },
            text = {
                SelectionContainer {
                    Text(
                        text = rawMsg.rawIrcLine ?: "PRIVMSG ${rawMsg.target} :${rawMsg.rawContent}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectRawMessage = null }) {
                    Text(stringResource(R.string.chat_close))
                }
            },
        )
    }

    if (showTopicDialog) {
        var editableTopic by remember(channel?.topic) { mutableStateOf(channel?.topic.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showTopicDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_topic_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SelectionContainer {
                        Text(
                            text = channel?.topic?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.chat_topic_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (isChannel) {
                        OutlinedTextField(
                            value = editableTopic,
                            onValueChange = { editableTopic = it },
                            placeholder = { Text(stringResource(R.string.chat_topic_edit_hint)) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                if (isChannel) {
                    Button(
                        onClick = {
                            viewModel.setTopic(editableTopic)
                            showTopicDialog = false
                        },
                        enabled = editableTopic.isNotBlank() && editableTopic != channel?.topic.orEmpty(),
                    ) {
                        Text(stringResource(R.string.chat_topic_save))
                    }
                } else {
                    TextButton(onClick = { showTopicDialog = false }) {
                        Text(stringResource(R.string.chat_close))
                    }
                }
            },
            dismissButton = {
                if (isChannel) {
                    TextButton(onClick = { showTopicDialog = false }) {
                        Text(stringResource(R.string.chat_close))
                    }
                }
            },
        )
    }

    if (showSearchDialog) {
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_search_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = { Text(stringResource(R.string.chat_search_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (searchQuery.isNotBlank()) {
                        if (searchResults.isEmpty()) {
                            Text(
                                text = stringResource(R.string.chat_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(searchResults, key = { "search_${it.id}" }) { match ->
                                    Surface(
                                        onClick = {
                                            val idx = reversedMessages.indexOfFirst { it.id == match.id }
                                            if (idx >= 0) {
                                                scope.launch { listState.animateScrollToItem(idx) }
                                            }
                                            showSearchDialog = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = match.senderNick,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = formatMsgTime(match.timestampEpochMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = IrcTextFormatter.stripFormatting(match.rawContent),
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchDialog = false }) {
                    Text(stringResource(R.string.chat_close))
                }
            },
        )
    }

    if (showConsoleDialog) {
        val srvId = channel?.serverId
        if (srvId != null) {
            val serverLogs by viewModel.observeServerLogs(srvId)
                .collectAsStateWithLifecycle(initialValue = persistentListOf())
            AlertDialog(
                onDismissRequest = { showConsoleDialog = false },
                shape = RoundedCornerShape(26.dp),
                title = { Text(stringResource(R.string.chat_server_console)) },
                text = {
                    if (serverLogs.isEmpty()) {
                        Text(stringResource(R.string.chat_server_logs_empty))
                    } else {
                        SelectionContainer {
                            Text(
                                text = serverLogs.joinToString("\n"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 16.sp,
                                ),
                                modifier = Modifier
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState()),
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showConsoleDialog = false }) {
                        Text(stringResource(R.string.chat_close))
                    }
                },
            )
        }
    }
}

@Composable
private fun SwipeToReplyWrapper(
    onTriggerReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val thresholdPx = with(density) { 56.dp.toPx() }
    val dampingConstant = with(density) { 48.dp.toPx() }
    val offsetAnim = remember { Animatable(0f) }
    var rawDrag by remember { mutableFloatStateOf(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }

    val progress = (abs(offsetAnim.value) / thresholdPx).coerceIn(0f, 1.2f)
    val iconScale by animateFloatAsState(
        targetValue = if (progress >= 1f) 1.15f else progress.coerceIn(0f, 1f),
        animationSpec = AstatMotion.bouncySpring(reduceMotion),
        label = "reply_icon_scale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        rawDrag = 0f
                        triggeredHaptic = false
                    },
                    onDragEnd = {
                        val shouldReply = abs(offsetAnim.value) >= thresholdPx
                        if (shouldReply) onTriggerReply()
                        rawDrag = 0f
                        triggeredHaptic = false
                        scope.launch {
                            offsetAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = AstatMotion.spatialSpring(reduceMotion),
                            )
                        }
                    },
                    onDragCancel = {
                        rawDrag = 0f
                        triggeredHaptic = false
                        scope.launch {
                            offsetAnim.animateTo(0f, AstatMotion.spatialSpring(reduceMotion))
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        rawDrag = (rawDrag + dragAmount).coerceAtMost(0f)
                        val positivePull = -rawDrag
                        val damped = -dampingConstant * ln(1f + positivePull / dampingConstant)
                        if (abs(damped) >= thresholdPx && !triggeredHaptic) {
                            triggeredHaptic = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        scope.launch {
                            offsetAnim.snapTo(damped)
                        }
                    },
                )
            },
    ) {
        if (abs(offsetAnim.value) > 4f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                        alpha = progress.coerceIn(0f, 1f)
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Box(
            modifier = Modifier.offset { IntOffset(offsetAnim.value.roundToInt(), 0) },
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ModernBubbleRow(
    message: ChatMessage,
    privacyPolicy: MediaPrivacyPolicy,
    unlockedUrls: Set<String>,
    onUnlockMedia: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    onNickClick: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onLongPress: () -> Unit,
) {
    if (message.kind == MessageKind.SYSTEM || message.kind == MessageKind.NOTICE) {
        SystemNoticePill(message)
        return
    }

    val relayColors = LocalAstatColors.current
    val reduceMotion = LocalReduceMotion.current

    val isGroupedWithPrev = message.groupPosition == BubbleGroupPosition.MIDDLE ||
        message.groupPosition == BubbleGroupPosition.BOTTOM
    val isGroupedWithNext = message.groupPosition == BubbleGroupPosition.TOP ||
        message.groupPosition == BubbleGroupPosition.MIDDLE

    val topInner by animateDpAsState(
        targetValue = if (isGroupedWithPrev) 5.dp else 18.dp,
        animationSpec = AstatMotion.enterTween(reduceMotion, 160),
        label = "bubble_top_inner",
    )
    val bottomInner by animateDpAsState(
        targetValue = if (isGroupedWithNext) 5.dp else 6.dp,
        animationSpec = AstatMotion.enterTween(reduceMotion, 160),
        label = "bubble_bottom_inner",
    )

    val bubbleShape = if (message.isMine) {
        RoundedCornerShape(
            topStart = 18.dp,
            bottomStart = 18.dp,
            topEnd = topInner,
            bottomEnd = bottomInner,
        )
    } else {
        RoundedCornerShape(
            topStart = topInner,
            bottomStart = bottomInner,
            topEnd = 18.dp,
            bottomEnd = 18.dp,
        )
    }

    val containerColor = when {
        message.isMine -> Color.Transparent
        message.isMention -> relayColors.mentionContainer
        else -> relayColors.incomingBubble
    }
    val outgoingBrush = remember(relayColors.outgoingBubbleTop, relayColors.outgoingBubble) {
        Brush.verticalGradient(
            colors = listOf(relayColors.outgoingBubbleTop, relayColors.outgoingBubble),
        )
    }
    val textColor = when {
        message.isMine -> relayColors.outgoingOnBubble
        else -> relayColors.incomingOnBubble
    }
    val metaColor = if (message.isMine) {
        relayColors.outgoingSecondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderStroke = when {
        !message.isMine && message.isMention -> BorderStroke(1.dp, relayColors.mentionAccent.copy(alpha = 0.60f))
        !message.isMine -> BorderStroke(0.5.dp, relayColors.bubbleBorder)
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (isGroupedWithPrev) 1.5.dp else 9.dp,
                bottom = if (isGroupedWithNext) 1.5.dp else 2.dp,
            ),
        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!message.isMine) {
            if (!isGroupedWithNext) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onNickClick(message.senderNick) },
                ) {
                    AstatAvatarBadge(
                        label = message.senderNick,
                        colorSeed = message.senderColorSeed,
                        size = 32.dp,
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(32.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            horizontalAlignment = if (message.isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 318.dp),
        ) {
            Surface(
                shape = bubbleShape,
                color = containerColor,
                border = borderStroke,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .clip(bubbleShape)
                    .then(
                        if (message.isMine) Modifier.background(outgoingBrush) else Modifier,
                    )
                    .combinedClickable(
                        onClick = {},
                        onLongClick = onLongPress,
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (!message.isMine && !isGroupedWithPrev) {
                        Text(
                            text = message.senderNick,
                            style = MaterialTheme.typography.labelLarge,
                            color = nickAccentColor(message.senderColorSeed, relayColors.isDark),
                            modifier = Modifier.clickable { onNickClick(message.senderNick) },
                        )
                    }

                    message.replyTo?.let { reply ->
                        ReplyQuoteStrip(
                            senderNick = reply.senderNick.ifBlank { "..." },
                            excerpt = reply.excerpt,
                            isOutgoing = message.isMine,
                        )
                    }

                    if (message.kind == MessageKind.ACTION) {
                        Text(
                            text = "* ${message.senderNick} ${message.rawContent}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                            color = textColor,
                        )
                    } else {
                        MessageFormattedContent(
                            spans = message.formattedSpans,
                            textColor = textColor,
                            isOutgoingBubble = message.isMine,
                            onChannelClick = onChannelClick,
                        )
                    }

                    message.mediaAttachments.forEach { attachment ->
                        MediaAttachmentCard(
                            attachment = attachment,
                            privacyPolicy = privacyPolicy,
                            isUnlocked = attachment.url in unlockedUrls,
                            onUnlock = { onUnlockMedia(attachment.url) },
                            onOpenImage = { onOpenImage(attachment.url) },
                        )
                    }

                    if (message.reactions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            ReactionChipRow(
                                reactions = message.reactions,
                                isOutgoingBubble = message.isMine,
                                onToggle = onToggleReaction,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BubbleTimestampMeta(
                                epochMs = message.timestampEpochMs,
                                isOutgoing = message.isMine,
                                color = metaColor,
                            )
                        }
                    } else {
                        BubbleTimestampMeta(
                            epochMs = message.timestampEpochMs,
                            isOutgoing = message.isMine,
                            color = metaColor,
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommunityStreamRow(
    message: ChatMessage,
    privacyPolicy: MediaPrivacyPolicy,
    unlockedUrls: Set<String>,
    onUnlockMedia: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onChannelClick: (String) -> Unit,
    onNickClick: (String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onLongPress: () -> Unit,
) {
    if (message.kind == MessageKind.SYSTEM || message.kind == MessageKind.NOTICE) {
        SystemNoticePill(message)
        return
    }

    val relayColors = LocalAstatColors.current
    val showHeader = message.groupPosition == BubbleGroupPosition.SINGLE ||
        message.groupPosition == BubbleGroupPosition.TOP

    val bg = if (message.isMention) {
        relayColors.mentionContainer.copy(alpha = 0.65f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPress,
            )
            .padding(
                start = 8.dp,
                end = 8.dp,
                top = if (showHeader) 8.dp else 2.dp,
                bottom = 3.dp,
            ),
        verticalAlignment = Alignment.Top,
    ) {
        if (showHeader) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onNickClick(message.senderNick) },
            ) {
                AstatAvatarBadge(
                    label = message.senderNick,
                    colorSeed = message.senderColorSeed,
                    size = 36.dp,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(36.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showHeader) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = message.senderNick,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = nickAccentColor(message.senderColorSeed, relayColors.isDark),
                        modifier = Modifier.clickable { onNickClick(message.senderNick) },
                    )
                    Text(
                        text = formatMsgTime(message.timestampEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            message.replyTo?.let { reply ->
                ReplyQuoteStrip(
                    senderNick = reply.senderNick.ifBlank { "..." },
                    excerpt = reply.excerpt,
                    isOutgoing = false,
                )
            }

            if (message.kind == MessageKind.ACTION) {
                Text(
                    text = "* ${message.senderNick} ${message.rawContent}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                )
            } else {
                MessageFormattedContent(
                    spans = message.formattedSpans,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    isOutgoingBubble = false,
                    onChannelClick = onChannelClick,
                )
            }

            message.mediaAttachments.forEach { attachment ->
                MediaAttachmentCard(
                    attachment = attachment,
                    privacyPolicy = privacyPolicy,
                    isUnlocked = attachment.url in unlockedUrls,
                    onUnlock = { onUnlockMedia(attachment.url) },
                    onOpenImage = { onOpenImage(attachment.url) },
                )
            }

            if (message.reactions.isNotEmpty()) {
                ReactionChipRow(
                    reactions = message.reactions,
                    onToggle = onToggleReaction,
                )
            }
        }
    }
}

@Composable
private fun BubbleTimestampMeta(
    epochMs: Long,
    isOutgoing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = formatMsgTime(epochMs),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            ),
            color = color,
        )
        if (isOutgoing) {
            Icon(
                imageVector = Icons.Rounded.Done,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
private fun DateSeparatorPill(date: LocalDate) {
    val today = remember { LocalDate.now(ZoneId.systemDefault()) }
    val astatColors = LocalAstatColors.current
    val label = when (date) {
        today -> stringResource(R.string.chat_date_today)
        today.minusDays(1) -> stringResource(R.string.chat_date_yesterday)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun PinnedTopicStrip(
    topic: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = stringResource(R.string.chat_topic_label),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = IrcTextFormatter.plainPreview(topic),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SystemNoticePill(message: ChatMessage) {
    val astatColors = LocalAstatColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
            border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = astatColors.onlineGreen,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = message.rawContent,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReplyQuoteStrip(
    senderNick: String,
    excerpt: String,
    isOutgoing: Boolean,
) {
    val astatColors = LocalAstatColors.current
    val barColor = if (isOutgoing) {
        Color.White
    } else {
        MaterialTheme.colorScheme.primary
    }
    val bg = if (isOutgoing) {
        Color.White.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    }
    val excerptColor = if (isOutgoing) {
        astatColors.outgoingSecondary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(barColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = senderNick,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = barColor,
                maxLines = 1,
            )
            if (excerpt.isNotBlank()) {
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.labelSmall,
                    color = excerptColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MediaAttachmentCard(
    attachment: MediaAttachment,
    privacyPolicy: MediaPrivacyPolicy,
    isUnlocked: Boolean,
    onUnlock: () -> Unit,
    onOpenImage: () -> Unit,
) {
    val shouldLoad = isUnlocked || when (privacyPolicy) {
        MediaPrivacyPolicy.ALWAYS_AUTO -> true
        MediaPrivacyPolicy.TRUSTED_HTTPS_ONLY -> attachment.trustLevel == MediaTrustLevel.TRUSTED_HTTPS
        MediaPrivacyPolicy.MANUAL_CLICK_ONLY -> false
    }

    if (shouldLoad) {
        AsyncImage(
            model = attachment.url,
            contentDescription = attachment.host,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 210.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenImage),
        )
    } else {
        Surface(
            onClick = onUnlock,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chat_media_blocked_title),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = stringResource(R.string.chat_media_blocked_action, attachment.host),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReactionChipRow(
    reactions: List<ReactionCount>,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier,
    isOutgoingBubble: Boolean = false,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        reactions.forEach { reaction ->
            val bgColor = when {
                isOutgoingBubble && reaction.reactedByMe -> Color.White.copy(alpha = 0.34f)
                isOutgoingBubble -> Color.White.copy(alpha = 0.18f)
                reaction.reactedByMe -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
            }
            val border = when {
                isOutgoingBubble && reaction.reactedByMe -> BorderStroke(1.dp, Color.White.copy(alpha = 0.72f))
                !isOutgoingBubble && reaction.reactedByMe -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                else -> null
            }
            val contentColor = when {
                isOutgoingBubble -> Color.White
                reaction.reactedByMe -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                onClick = { onToggle(reaction.emoji) },
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = border,
            ) {
                Text(
                    text = "${reaction.emoji} ${reaction.count}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun TypingIndicatorRow(users: List<TypingUser>) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "typing_dots")

    val label = if (users.size == 1) {
        stringResource(R.string.chat_typing_one, users.first().nick)
    } else {
        stringResource(R.string.chat_typing_many, users.size)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { index ->
                    val offset by if (reduceMotion) {
                        remember { mutableFloatStateOf(0f) }
                    } else {
                        transition.animateFloat(
                            initialValue = 0f,
                            targetValue = -4f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 460, delayMillis = index * 130, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "dot_$index",
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .offset(y = offset.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChatComposerBar(
    channelTarget: String,
    draftText: String,
    replyingTo: ChatMessage?,
    hazeState: dev.chrisbanes.haze.HazeState,
    onDraftChanged: (String) -> Unit,
    onToggleSlash: () -> Unit,
    onCancelReply: () -> Unit,
    onSend: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val astatColors = LocalAstatColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Unified Bottom Floating Glass Island (Integrated Reply Strip + Composer Input)
        GlassSurface(
            hazeState = hazeState,
            shape = RoundedCornerShape(26.dp),
            elevation = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = replyingTo != null,
                    enter = expandVertically(AstatMotion.enterTween(reduceMotion, 190)) +
                        fadeIn(AstatMotion.enterTween(reduceMotion, 160)),
                    exit = shrinkVertically(AstatMotion.exitTween(reduceMotion, 140)) +
                        fadeOut(AstatMotion.exitTween(reduceMotion, 110)),
                ) {
                    replyingTo?.let { target ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.chat_replying_to, target.senderNick),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = IrcTextFormatter.stripFormatting(target.rawContent),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = onCancelReply, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.chat_cancel_reply),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = astatColors.subtleDivider,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                val slashActive = draftText.startsWith("/")
                val slashDesc = stringResource(R.string.chat_commands_shortcut)
                Surface(
                    onClick = onToggleSlash,
                    shape = CircleShape,
                    color = if (slashActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .semantics { contentDescription = slashDesc },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "/",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (slashActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                ) {
                    if (draftText.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_composer_hint, channelTarget),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = draftText,
                        onValueChange = onDraftChanged,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val canSend = draftText.isNotBlank()
                val sendScale by animateFloatAsState(
                    targetValue = if (canSend) 1f else 0.88f,
                    animationSpec = AstatMotion.snappySpring(reduceMotion),
                    label = "send_btn_scale",
                )
                Surface(
                    onClick = onSend,
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = sendScale
                            scaleY = sendScale
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.chat_send),
                            tint = if (canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MessageContextMenuOverlay(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onInspectRaw: () -> Unit,
) {
    val astatColors = LocalAstatColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.48f))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {}),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Quick reaction bar
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                tonalElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        Surface(
                            onClick = { onReact(emoji) },
                            shape = CircleShape,
                            color = Color.Transparent,
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 22.sp,
                                modifier = Modifier.padding(6.dp),
                            )
                        }
                    }
                }
            }

            // Highlighted message preview with partial text selection support
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = message.senderNick,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SelectionContainer {
                        Text(
                            text = IrcTextFormatter.stripFormatting(message.rawContent),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.chat_select_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Context actions
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    ContextActionRow(
                        icon = Icons.AutoMirrored.Rounded.Reply,
                        label = stringResource(R.string.chat_action_reply),
                        onClick = onReply,
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = astatColors.subtleDivider,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.chat_action_copy),
                        onClick = onCopy,
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = astatColors.subtleDivider,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.Code,
                        label = stringResource(R.string.chat_action_raw),
                        onClick = onInspectRaw,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

private val MSG_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun formatMsgTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(MSG_TIME_FORMATTER)
