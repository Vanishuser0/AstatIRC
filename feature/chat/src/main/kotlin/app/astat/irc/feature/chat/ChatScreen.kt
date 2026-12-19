package app.astat.irc.feature.chat

import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.data.repository.SendActionResult
import app.astat.irc.core.data.translate.TranslationLanguageCatalog
import app.astat.irc.core.designsystem.component.GlassSurface
import app.astat.irc.core.designsystem.component.AstatAvatarBadge
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.designsystem.theme.themedNickAccentColor
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.format.PanguSpacing
import app.astat.irc.core.irc.format.ZalgoSanitizer
import app.astat.irc.core.model.BilingualDisplayMode
import app.astat.irc.core.model.BubbleGroupPosition
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.LocalNameOverrides
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.FormattedSpan
import app.astat.irc.core.model.MediaAttachment
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MediaTrustLevel
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.MessageTranslationState
import app.astat.irc.core.model.ReactionCount
import app.astat.irc.core.model.TopicEditBlockReason
import app.astat.irc.core.model.TranslationProvider
import app.astat.irc.core.model.TranslationStatus
import app.astat.irc.core.model.TypingUser
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.roundToInt

private val QUICK_REACTIONS = listOf("👍", "❤️", "🔥", "🎉", "👀", "🚀")

private enum class SlashCommandCategory(@StringRes val labelRes: Int) {
    ALL(R.string.chat_cmd_cat_all),
    CHANNEL(R.string.chat_cmd_cat_channel),
    USER(R.string.chat_cmd_cat_user),
    PROTOCOL(R.string.chat_cmd_cat_protocol),
}

private data class SlashCommandSpec(
    val command: String,
    val insertText: String,
    val syntaxLabel: String,
    @StringRes val descriptionRes: Int,
    val category: SlashCommandCategory,
)

private val QUICK_SLASH_COMMAND_SPECS = listOf(
    SlashCommandSpec("/whois", "/whois ", "/whois <nick>", R.string.chat_cmd_desc_whois, SlashCommandCategory.USER),
    SlashCommandSpec("/me", "/me ", "/me <action>", R.string.chat_cmd_desc_me, SlashCommandCategory.USER),
    SlashCommandSpec("/join", "/join #", "/join <#channel>", R.string.chat_cmd_desc_join, SlashCommandCategory.CHANNEL),
    SlashCommandSpec("/topic", "/topic ", "/topic [text]", R.string.chat_cmd_desc_topic, SlashCommandCategory.CHANNEL),
    SlashCommandSpec("/nick", "/nick ", "/nick <new_nick>", R.string.chat_cmd_desc_nick, SlashCommandCategory.USER),
    SlashCommandSpec("/part", "/part", "/part [reason]", R.string.chat_cmd_desc_part, SlashCommandCategory.CHANNEL),
    SlashCommandSpec("/msg", "/msg ", "/msg <nick> <text>", R.string.chat_cmd_desc_msg, SlashCommandCategory.USER),
    SlashCommandSpec("/notice", "/notice ", "/notice <target> <text>", R.string.chat_cmd_desc_notice, SlashCommandCategory.PROTOCOL),
    SlashCommandSpec("/kick", "/kick ", "/kick <nick> [reason]", R.string.chat_cmd_desc_kick, SlashCommandCategory.CHANNEL),
    SlashCommandSpec("/away", "/away ", "/away [reason]", R.string.chat_cmd_desc_away, SlashCommandCategory.USER),
    SlashCommandSpec("/clear", "/clear", "/clear", R.string.chat_cmd_desc_clear, SlashCommandCategory.CHANNEL),
    SlashCommandSpec("/quote", "/quote ", "/quote <raw>", R.string.chat_cmd_desc_quote, SlashCommandCategory.PROTOCOL),
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatRoute(
    onBack: () -> Unit,
    onNavigateToChannel: (String) -> Unit,
    onOpenTranslatorSettings: () -> Unit = {},
    showBackButton: Boolean = true,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val translations by viewModel.translations.collectAsStateWithLifecycle()
    val translatingMessageIds by viewModel.translatingMessageIds.collectAsStateWithLifecycle()
    val isAutoTranslating by viewModel.isAutoTranslating.collectAsStateWithLifecycle()
    val isTranslatingDraft by viewModel.isTranslatingDraft.collectAsStateWithLifecycle()
    val translatedTopic by viewModel.translatedTopic.collectAsStateWithLifecycle()
    val isTranslatingTopic by viewModel.isTranslatingTopic.collectAsStateWithLifecycle()
    val translationNotice by viewModel.translationNotice.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current
    val hazeState = rememberHazeState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var draftText by remember { mutableStateOf("") }
    var lastOriginalDraft by remember { mutableStateOf<String?>(null) }
    var showMembersSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showRecentChannelsPopover by remember { mutableStateOf(false) }
    var showTopicDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showConsoleDialog by remember { mutableStateOf(false) }
    var showTargetLangDialog by remember { mutableStateOf(false) }
    var showInputLangDialog by remember { mutableStateOf(false) }
    var showProviderDialog by remember { mutableStateOf(false) }
    var showJumpToDateDialog by remember { mutableStateOf(false) }
    var showChannelAliasDialog by remember { mutableStateOf(false) }
    var editingNickAliasTarget by remember { mutableStateOf<String?>(null) }
    var pendingExternalLinkUrl by remember { mutableStateOf<String?>(null) }
    var pendingSlashCommand by remember { mutableStateOf<Pair<String, Boolean?>?>(null) }
    var selectedMessageIds by remember(uiState.channelId) { mutableStateOf<Set<String>>(emptySet()) }
    var replyJumpStack by remember(uiState.channelId) { mutableStateOf<List<String>>(emptyList()) }
    var retranslateProviderMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var menuMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var inspectRawMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var fullScreenImageUrl by remember { mutableStateOf<String?>(null) }

    val prefs = uiState.preferences
    val zalgoEnabled = prefs.zalgoFilterEnabled
    val localAliases = prefs.localNameOverrides
    val inSelectionMode = selectedMessageIds.isNotEmpty()

    val translationPrefs = uiState.preferences.translation
    val channelTargetLang = translationPrefs.targetLanguageForChannel(uiState.channelId)
    val autoTranslateEnabled = translationPrefs.enabled && uiState.channelId in translationPrefs.autoTranslateChannels
    val showForeignChannelPrompt = remember(
        uiState.messages,
        translationPrefs.enabled,
        autoTranslateEnabled,
        translationPrefs.dismissedAutoTranslateBannerChannels,
        channelTargetLang,
        translationPrefs.doNotTranslateLanguages,
    ) {
        if (!translationPrefs.enabled || autoTranslateEnabled) return@remember false
        if (uiState.channelId in translationPrefs.dismissedAutoTranslateBannerChannels) return@remember false
        val recentForeignCandidates = uiState.messages
            .takeLast(20)
            .filter { !it.isMine && (it.kind == MessageKind.CHAT || it.kind == MessageKind.ACTION) }
            .map { IrcTextFormatter.stripFormatting(it.rawContent) }
        TranslationLanguageCatalog.hasTranslatableForeignMessages(
            messages = recentForeignCandidates,
            targetLang = channelTargetLang,
            doNotTranslate = translationPrefs.doNotTranslateLanguages,
        )
    }

    LaunchedEffect(translationNotice) {
        val msg = translationNotice ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearTranslationNotice()
    }

    // Dynamic viewport-aware auto-translation: translates live bottom messages AND older messages as user scrolls up
    LaunchedEffect(
        uiState.messages,
        autoTranslateEnabled,
        translationPrefs.provider,
        channelTargetLang,
        translationPrefs.doNotTranslateLanguages,
    ) {
        if (!autoTranslateEnabled || uiState.messages.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.mapNotNull { it.key as? String }
        }.distinctUntilChanged().collect { visibleKeys ->
            delay(100L)
            val msgs = uiState.messages
            if (visibleKeys.isEmpty()) {
                viewModel.triggerAutoTranslateForMessages(msgs.takeLast(16))
            } else {
                val visibleKeySet = visibleKeys.toHashSet()
                var minIdx = Int.MAX_VALUE
                var maxIdx = -1
                msgs.forEachIndexed { idx, msg ->
                    if (msg.id in visibleKeySet) {
                        if (idx < minIdx) minIdx = idx
                        if (idx > maxIdx) maxIdx = idx
                    }
                }
                val slice = if (maxIdx >= minIdx) {
                    val start = (minIdx - 5).coerceAtLeast(0)
                    val end = (maxIdx + 5).coerceAtMost(msgs.lastIndex)
                    msgs.subList(start, end + 1)
                } else {
                    msgs.takeLast(16)
                }
                viewModel.triggerAutoTranslateForMessages(slice)
            }
        }
    }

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
    val serverId = channel?.serverId ?: uiState.channelId.substringBefore("::")
    val channelTarget = channel?.target ?: uiState.channelId.substringAfter("::", "#chat")
    val channelLocalAlias = localAliases.channelAliasOrNull(uiState.channelId)
    val channelDisplayTitle = remember(channelTarget, channelLocalAlias, zalgoEnabled) {
        val raw = channelLocalAlias ?: channelTarget
        if (zalgoEnabled) ZalgoSanitizer.sanitize(raw) else raw
    }
    val isChannel = channel?.type != ChannelType.DIRECT_MESSAGE
    val avatarSeed = remember(uiState.channelId) { IrcTextFormatter.nickColorSeed(channelTarget) }

    val handleOpenExternalUrl: (String) -> Unit = { url ->
        if (prefs.confirmBeforeOpenLink) {
            pendingExternalLinkUrl = url
        } else {
            runCatching { uriHandler.openUri(url) }
        }
    }

    val dispatchOutgoingText: (String, Boolean?) -> Unit = { rawText, panguOverride ->
        val trimmed = rawText.trim()
        if (trimmed.isNotEmpty()) {
            val isSlashCmd = trimmed.startsWith("/") && !trimmed.startsWith("//")
            if (isSlashCmd && prefs.confirmBeforeSendCommand) {
                pendingSlashCommand = trimmed to panguOverride
            } else {
                viewModel.sendMessage(trimmed, panguOverride = panguOverride)
                draftText = ""
                lastOriginalDraft = null
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val tightHeader = windowMetrics.isTightHeader
    val outerHorizontalPadding = windowMetrics.horizontalOuterPaddingDp.dp
    val hasTopicStrip = isChannel && !channel?.topic.isNullOrBlank()
    var topChromeHeightPx by remember { mutableIntStateOf(0) }
    val fallbackChromeHeight = if (hasTopicStrip) 114.dp else 72.dp
    val measuredChromeHeight = if (topChromeHeightPx > 0) {
        with(density) { topChromeHeightPx.toDp() }
    } else {
        fallbackChromeHeight
    }
    val topMessagePadding = statusBarTop + (if (windowMetrics.isShortHeight) 4.dp else 8.dp) + measuredChromeHeight + 8.dp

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
            val query = draftText.lowercase()
            QUICK_SLASH_COMMAND_SPECS.filter { it.command.startsWith(query) }
        }
    }

    val hasTypingHeader = uiState.typingUsers.isNotEmpty()
    val topVisibleDate by remember(reversedMessages, hasTypingHeader) {
        derivedStateOf {
            if (reversedMessages.size < 2) return@derivedStateOf null
            val indexOffset = if (hasTypingHeader) 1 else 0
            val topVisibleMessage = listState.layoutInfo.visibleItemsInfo
                .asReversed()
                .firstNotNullOfOrNull { item ->
                    reversedMessages.getOrNull(item.index - indexOffset)
                }
            topVisibleMessage?.let { msg ->
                Instant.ofEpochMilli(msg.timestampEpochMs)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }
        }
    }
    var lastFloatingDate by remember(uiState.channelId) { mutableStateOf<LocalDate?>(null) }
    var showFloatingDate by remember(uiState.channelId) { mutableStateOf(false) }

    LaunchedEffect(topVisibleDate) {
        if (topVisibleDate != null) {
            lastFloatingDate = topVisibleDate
        }
    }

    LaunchedEffect(listState.isScrollInProgress, topVisibleDate) {
        if (listState.isScrollInProgress && topVisibleDate != null) {
            showFloatingDate = true
        } else if (showFloatingDate) {
            delay(AstatMotion.FLOATING_DATE_HOLD_MS)
            showFloatingDate = false
        }
    }

    // Hide Keyboard on Scroll (NagramX HideKeyboardOnChatScroll)
    LaunchedEffect(listState.isScrollInProgress, prefs.hideKeyboardOnScroll) {
        if (listState.isScrollInProgress && prefs.hideKeyboardOnScroll) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    val jumpToRepliedMessage: (ChatMessage) -> Unit = { sourceMessage ->
        val refId = sourceMessage.replyTo?.messageId?.trim().orEmpty()
        if (refId.isNotEmpty()) {
            val targetIdx = reversedMessages.indexOfFirst { it.msgId == refId || it.id == refId }
            if (targetIdx >= 0) {
                if (prefs.rememberClickedReplies) {
                    replyJumpStack = (replyJumpStack + sourceMessage.id).takeLast(20)
                }
                val offset = if (hasTypingHeader) 1 else 0
                scope.launch {
                    listState.animateScrollToItem(targetIdx + offset)
                }
            }
        }
    }

    val canSelectBetween = remember(selectedMessageIds, reversedMessages) {
        if (selectedMessageIds.size < 2) return@remember false
        var minIdx = Int.MAX_VALUE
        var maxIdx = -1
        reversedMessages.forEachIndexed { idx, msg ->
            if (msg.id in selectedMessageIds) {
                if (idx < minIdx) minIdx = idx
                if (idx > maxIdx) maxIdx = idx
            }
        }
        maxIdx - minIdx + 1 > selectedMessageIds.size
    }

    val selectBetweenRange: () -> Unit = {
        var minIdx = Int.MAX_VALUE
        var maxIdx = -1
        reversedMessages.forEachIndexed { idx, msg ->
            if (msg.id in selectedMessageIds) {
                if (idx < minIdx) minIdx = idx
                if (idx > maxIdx) maxIdx = idx
            }
        }
        if (maxIdx >= minIdx) {
            val rangeIds = (minIdx..maxIdx)
                .mapNotNull { idx -> reversedMessages.getOrNull(idx) }
                .filter { it.kind != MessageKind.SYSTEM && it.kind != MessageKind.NOTICE }
                .map { it.id }
                .toSet()
            selectedMessageIds = selectedMessageIds + rangeIds
        }
    }

    val copySelectedMessages: () -> Unit = {
        val chosen = uiState.messages.filter { it.id in selectedMessageIds }
        if (chosen.isNotEmpty()) {
            val formatted = chosen.joinToString("\n") { msg ->
                val time = formatMsgTime(msg.timestampEpochMs)
                val body = IrcTextFormatter.stripFormatting(msg.rawContent)
                "[$time] <${msg.senderNick}> $body"
            }
            clipboard.setText(AnnotatedString(formatted))
            Toast.makeText(
                context,
                resources.getString(R.string.chat_selection_copied, chosen.size),
                Toast.LENGTH_SHORT,
            ).show()
            selectedMessageIds = emptySet()
        }
    }

    val backdropBlur by animateDpAsState(
        targetValue = if (menuMessage != null) 14.dp else 0.dp,
        animationSpec = AstatMotion.telegramTween(reduceMotion),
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
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .hazeSource(state = hazeState),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            top = topMessagePadding,
                            bottom = 14.dp,
                            start = outerHorizontalPadding,
                            end = outerHorizontalPadding,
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
                                        fadeInSpec = AstatMotion.telegramTween(reduceMotion),
                                        placementSpec = null,
                                    )
                                } else {
                                    Modifier
                                },
                            ) {
                                if (msgDate != olderMsgDate) {
                                    DateSeparatorPill(date = msgDate)
                                }
                                val isSelected = message.id in selectedMessageIds
                                val toggleSelect = {
                                    selectedMessageIds = if (isSelected) {
                                        selectedMessageIds - message.id
                                    } else {
                                        selectedMessageIds + message.id
                                    }
                                }
                                val senderLocalAlias = localAliases.nickAliasOrNull(serverId, message.senderNick)
                                SwipeToReplyWrapper(
                                    onTriggerReply = {
                                        if (!inSelectionMode) viewModel.setReplyTarget(message)
                                    },
                                ) {
                                    if (uiState.preferences.messageLayoutMode == MessageLayoutMode.MODERN_BUBBLE) {
                                        ModernBubbleRow(
                                            message = message,
                                            localNickAlias = senderLocalAlias,
                                            zalgoFilterEnabled = zalgoEnabled,
                                            inSelectionMode = inSelectionMode,
                                            isSelected = isSelected,
                                            privacyPolicy = uiState.preferences.mediaPrivacyPolicy,
                                            unlockedUrls = uiState.unlockedMediaUrls,
                                            translationState = translations[message.id],
                                            isTranslating = message.id in translatingMessageIds,
                                            bilingualMode = translationPrefs.bilingualMode,
                                            keepMarkdown = translationPrefs.keepMarkdownFormatting,
                                            onRetryTranslate = { viewModel.translateMessage(message, isManual = true) },
                                            onUnlockMedia = viewModel::unlockMediaUrl,
                                            onOpenImage = { fullScreenImageUrl = it },
                                            onOpenUrl = handleOpenExternalUrl,
                                            onChannelClick = viewModel::joinAndOpenChannel,
                                            onNickClick = insertNickMention,
                                            onReplyClick = { jumpToRepliedMessage(message) },
                                            onToggleReaction = { emoji ->
                                                viewModel.toggleReaction(message.msgId, emoji)
                                            },
                                            onClickInSelection = toggleSelect,
                                            onLongPress = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (inSelectionMode) {
                                                    toggleSelect()
                                                } else {
                                                    menuMessage = message
                                                }
                                            },
                                        )
                                    } else {
                                        CommunityStreamRow(
                                            message = message,
                                            localNickAlias = senderLocalAlias,
                                            zalgoFilterEnabled = zalgoEnabled,
                                            inSelectionMode = inSelectionMode,
                                            isSelected = isSelected,
                                            privacyPolicy = uiState.preferences.mediaPrivacyPolicy,
                                            unlockedUrls = uiState.unlockedMediaUrls,
                                            translationState = translations[message.id],
                                            isTranslating = message.id in translatingMessageIds,
                                            bilingualMode = translationPrefs.bilingualMode,
                                            keepMarkdown = translationPrefs.keepMarkdownFormatting,
                                            onRetryTranslate = { viewModel.translateMessage(message, isManual = true) },
                                            onUnlockMedia = viewModel::unlockMediaUrl,
                                            onOpenImage = { fullScreenImageUrl = it },
                                            onOpenUrl = handleOpenExternalUrl,
                                            onChannelClick = viewModel::joinAndOpenChannel,
                                            onNickClick = insertNickMention,
                                            onReplyClick = { jumpToRepliedMessage(message) },
                                            onToggleReaction = { emoji ->
                                                viewModel.toggleReaction(message.msgId, emoji)
                                            },
                                            onClickInSelection = toggleSelect,
                                            onLongPress = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (inSelectionMode) {
                                                    toggleSelect()
                                                } else {
                                                    menuMessage = message
                                                }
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

                    // Floating Bottom-End Pills: Reply Jump-Back Stack + Scroll-to-Bottom
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = replyJumpStack.isNotEmpty(),
                            enter = scaleIn(
                                animationSpec = AstatMotion.telegramTween(reduceMotion),
                                initialScale = 0.88f,
                            ) + fadeIn(AstatMotion.telegramTween(reduceMotion, 180)),
                            exit = scaleOut(
                                animationSpec = AstatMotion.telegramTween(reduceMotion, 160),
                                targetScale = 0.88f,
                            ) + fadeOut(AstatMotion.telegramTween(reduceMotion, 140)),
                        ) {
                            GlassSurface(
                                hazeState = hazeState,
                                shape = CircleShape,
                                elevation = 10.dp,
                                modifier = Modifier.clickable {
                                    val targetId = replyJumpStack.lastOrNull()
                                    replyJumpStack = replyJumpStack.dropLast(1)
                                    if (targetId != null) {
                                        val idx = reversedMessages.indexOfFirst { it.id == targetId }
                                        if (idx >= 0) {
                                            val offset = if (hasTypingHeader) 1 else 0
                                            scope.launch { listState.animateScrollToItem(idx + offset) }
                                        }
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (replyJumpStack.size > 1) {
                                            stringResource(R.string.chat_reply_jump_back, replyJumpStack.size)
                                        } else {
                                            stringResource(R.string.chat_reply_jump_back_single)
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showScrollToBottom,
                            enter = scaleIn(
                                animationSpec = AstatMotion.telegramTween(reduceMotion),
                                initialScale = 0.88f,
                            ) + fadeIn(AstatMotion.telegramTween(reduceMotion, 180)),
                            exit = scaleOut(
                                animationSpec = AstatMotion.telegramTween(reduceMotion, 160),
                                targetScale = 0.88f,
                            ) + fadeOut(AstatMotion.telegramTween(reduceMotion, 140)),
                        ) {
                            GlassSurface(
                                hazeState = hazeState,
                                shape = CircleShape,
                                elevation = 10.dp,
                                modifier = Modifier.clickable {
                                    replyJumpStack = emptyList()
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
                    }

                    // Telegram-style Sticky Floating Date Pill (150ms fade-in, 1000ms post-scroll hold)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showFloatingDate && lastFloatingDate != null,
                        enter = fadeIn(AstatMotion.floatingDateTween(reduceMotion)),
                        exit = fadeOut(AstatMotion.floatingDateTween(reduceMotion)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = topMessagePadding - 4.dp),
                    ) {
                        lastFloatingDate?.let { date ->
                            FloatingDatePill(
                                date = date,
                                hazeState = hazeState,
                            )
                        }
                    }

                    // Unified Top Floating Glass Island (Header + Integrated Pinned Topic Strip + Optional Auto-Translate Strip)
                    val topIslandColors = LocalAstatColors.current
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                            .fillMaxWidth()
                            .padding(
                                top = statusBarTop + (if (windowMetrics.isShortHeight) 4.dp else 8.dp),
                                start = outerHorizontalPadding,
                                end = outerHorizontalPadding,
                            )
                            .onSizeChanged { topChromeHeightPx = it.height },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                        .padding(
                                            horizontal = if (tightHeader) 4.dp else 6.dp,
                                            vertical = if (windowMetrics.isShortHeight) 4.dp else 6.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                if (showBackButton) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (tightHeader) 36.dp else 44.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                onClick = {
                                                    if (inSelectionMode) {
                                                        selectedMessageIds = emptySet()
                                                    } else {
                                                        onBack()
                                                    }
                                                },
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showRecentChannelsPopover = !showRecentChannelsPopover
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.chat_back),
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(6.dp))
                                }

                                val isZncModuleTarget = !isChannel && channelTarget.startsWith("*") && channelTarget.length > 1
                                AstatAvatarBadge(
                                    label = channelDisplayTitle,
                                    colorSeed = avatarSeed,
                                    isChannel = isChannel,
                                    showOnlineDot = !isChannel && !isZncModuleTarget,
                                    isSystemModule = isZncModuleTarget,
                                    size = if (tightHeader) 32.dp else 38.dp,
                                )

                                Spacer(modifier = Modifier.width(if (tightHeader) 7.dp else 10.dp))

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = if (tightHeader) 72.dp else 96.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = isChannel) { showTopicDialog = true }
                                        .padding(vertical = 2.dp),
                                ) {
                                    Text(
                                        text = channelDisplayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val memberCount = uiState.members.size.coerceAtLeast(channel?.memberCount ?: 0)
                                    val baseSubtitle = when {
                                        isChannel && channel?.serverName?.isNotBlank() == true && memberCount > 0 ->
                                            stringResource(R.string.chat_members_summary, channel.serverName, memberCount)
                                        else -> channel?.serverName.orEmpty()
                                    }
                                    val subtitle = buildList {
                                        if (!channelLocalAlias.isNullOrBlank()) add(channelTarget)
                                        if (baseSubtitle.isNotBlank()) add(baseSubtitle)
                                        if (uiState.filteredMessageCount > 0) {
                                            add(stringResource(R.string.chat_filtered_notice, uiState.filteredMessageCount))
                                        }
                                    }.joinToString(" · ")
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

                            if (!tightHeader) {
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
                                        modifier = Modifier.padding(
                                            horizontal = if (tightHeader) 7.dp else 10.dp,
                                            vertical = if (tightHeader) 4.dp else 5.dp,
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(if (tightHeader) 3.dp else 5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Group,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(if (tightHeader) 13.dp else 15.dp),
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.chat_members_count,
                                                uiState.members.size.coerceAtLeast(channel?.memberCount ?: 0),
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = if (tightHeader) 12.sp else 13.sp,
                                            ),
                                        )
                                    }
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = if (tightHeader) Modifier.size(36.dp) else Modifier,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.chat_more_actions),
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                ) {
                                    if (tightHeader) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_toggle_layout)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (uiState.preferences.messageLayoutMode == MessageLayoutMode.MODERN_BUBBLE) {
                                                        Icons.Rounded.ViewStream
                                                    } else {
                                                        Icons.Rounded.ViewAgenda
                                                    },
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.toggleLayoutMode()
                                            },
                                        )
                                    }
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
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.chat_menu_to_beginning)) },
                                        leadingIcon = { Icon(Icons.Rounded.FirstPage, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.loadOlderMessages()
                                            if (reversedMessages.isNotEmpty()) {
                                                val offset = if (hasTypingHeader) 1 else 0
                                                scope.launch {
                                                    listState.animateScrollToItem(reversedMessages.lastIndex + offset)
                                                }
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.chat_menu_jump_to_date)) },
                                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showJumpToDateDialog = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.chat_menu_local_alias)) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showChannelAliasDialog = true
                                        },
                                    )
                                    val sharedFiltersExcluded = prefs.messageFilters.isChannelExcluded(uiState.channelId)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                stringResource(
                                                    if (sharedFiltersExcluded) {
                                                        R.string.chat_menu_include_shared_filters
                                                    } else {
                                                        R.string.chat_menu_exclude_shared_filters
                                                    },
                                                ),
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Rounded.FilterAlt, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.toggleExcludeSharedFiltersForCurrentChannel()
                                        },
                                    )
                                    if (translationPrefs.enabled) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_translate_toggle)) },
                                            leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                                            trailingIcon = if (autoTranslateEnabled) {
                                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.toggleAutoTranslateChannel()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.chat_translate_settings)) },
                                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenTranslatorSettings()
                                            },
                                        )
                                    }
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
                                    enter = expandVertically(AstatMotion.telegramTween(reduceMotion)) +
                                        fadeIn(AstatMotion.telegramTween(reduceMotion, 200)),
                                    exit = shrinkVertically(AstatMotion.telegramTween(reduceMotion, 180)) +
                                        fadeOut(AstatMotion.telegramTween(reduceMotion, 140)),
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

                        // Multi-select Range Action Bar (with Select Between + Copy)
                        AnimatedVisibility(
                            visible = inSelectionMode,
                            enter = expandVertically(AstatMotion.telegramTween(reduceMotion)) +
                                fadeIn(AstatMotion.telegramTween(reduceMotion, 180)),
                            exit = shrinkVertically(AstatMotion.telegramTween(reduceMotion, 160)) +
                                fadeOut(AstatMotion.telegramTween(reduceMotion, 130)),
                        ) {
                            GlassSurface(
                                hazeState = hazeState,
                                shape = RoundedCornerShape(22.dp),
                                elevation = 8.dp,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.chat_selection_count, selectedMessageIds.size),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (canSelectBetween) {
                                        FilledTonalButton(
                                            onClick = selectBetweenRange,
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 34.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SelectAll,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.chat_selection_select_between),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = copySelectedMessages,
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.chat_selection_copy),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                    }
                                    IconButton(
                                        onClick = { selectedMessageIds = emptySet() },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.chat_selection_close),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Long-Press Back Button Recent Channels Frosted Popover (NagramX BackButtonMenuRecent)
                        AnimatedVisibility(
                            visible = showRecentChannelsPopover,
                            enter = expandVertically(AstatMotion.telegramTween(reduceMotion)) +
                                fadeIn(AstatMotion.telegramTween(reduceMotion, 180)),
                            exit = shrinkVertically(AstatMotion.telegramTween(reduceMotion, 160)) +
                                fadeOut(AstatMotion.telegramTween(reduceMotion, 130)),
                        ) {
                            RecentChannelsPopover(
                                currentChannelId = uiState.channelId,
                                recentChannels = recentChannels,
                                localNameOverrides = localAliases,
                                zalgoFilterEnabled = zalgoEnabled,
                                hazeState = hazeState,
                                onSelectChannel = { targetId ->
                                    showRecentChannelsPopover = false
                                    if (targetId != uiState.channelId) {
                                        onNavigateToChannel(targetId)
                                    }
                                },
                                onClear = {
                                    viewModel.clearRecentChannels()
                                    showRecentChannelsPopover = false
                                },
                                onDismiss = { showRecentChannelsPopover = false },
                            )
                        }

                        // Auto-translate floating banner (or smart foreign-channel prompt) docked underneath top glass island
                        AnimatedVisibility(
                            visible = autoTranslateEnabled || showForeignChannelPrompt,
                            enter = expandVertically(AstatMotion.telegramTween(reduceMotion)) +
                                fadeIn(AstatMotion.telegramTween(reduceMotion, 180)),
                            exit = shrinkVertically(AstatMotion.telegramTween(reduceMotion, 160)) +
                                fadeOut(AstatMotion.telegramTween(reduceMotion, 140)),
                        ) {
                            AutoTranslateBannerStrip(
                                isActive = autoTranslateEnabled,
                                isTranslating = isAutoTranslating,
                                targetLangName = TranslationLanguageCatalog.displayNameForCode(channelTargetLang),
                                providerLabel = translationPrefs.providerDisplayTag(),
                                hazeState = hazeState,
                                onEnableAutoTranslate = viewModel::toggleAutoTranslateChannel,
                                onDismissPrompt = viewModel::dismissAutoTranslateBanner,
                                onPickProvider = { showProviderDialog = true },
                                onPickTargetLang = { showTargetLangDialog = true },
                                onTurnOff = viewModel::toggleAutoTranslateChannel,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = autocompleteCommands.isNotEmpty(),
                    enter = expandVertically(AstatMotion.telegramTween(reduceMotion)) +
                        fadeIn(AstatMotion.telegramTween(reduceMotion, 200)),
                    exit = shrinkVertically(AstatMotion.telegramTween(reduceMotion, 180)) +
                        fadeOut(AstatMotion.telegramTween(reduceMotion, 140)),
                ) {
                    SlashCommandGlassDrawer(
                        commands = autocompleteCommands,
                        showCategoryTabs = draftText == "/",
                        hazeState = hazeState,
                        onSelectCommand = { spec -> draftText = spec.insertText },
                    )
                }

                if (autocompleteMembers.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = windowMetrics.maxContentWidthDp.dp)
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        contentPadding = PaddingValues(horizontal = outerHorizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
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
                    channelTarget = channelDisplayTitle,
                    useChannelNameHint = prefs.composerHintUseChannelName,
                    panguEnabled = prefs.panguOnSendEnabled,
                    draftText = draftText,
                    replyingTo = uiState.replyingTo,
                    hazeState = hazeState,
                    translateEnabled = translationPrefs.enabled,
                    inputTranslateLang = translationPrefs.inputLanguageForChannel(uiState.channelId),
                    isTranslatingDraft = isTranslatingDraft,
                    canUndoDraft = lastOriginalDraft != null,
                    onDraftChanged = { next ->
                        draftText = next
                        lastOriginalDraft = null
                        viewModel.notifyTyping(next.isNotBlank())
                    },
                    onToggleSlash = {
                        lastOriginalDraft = null
                        draftText = when {
                            draftText == "/" -> ""
                            draftText.isBlank() -> "/"
                            draftText.startsWith("/") -> draftText
                            else -> "/$draftText"
                        }
                    },
                    onTranslateDraft = {
                        val originalBefore = draftText
                        viewModel.translateDraft(originalBefore) { translated ->
                            if (translated != originalBefore) {
                                lastOriginalDraft = originalBefore
                                draftText = translated
                            }
                        }
                    },
                    onUndoDraft = {
                        lastOriginalDraft?.let { orig ->
                            draftText = orig
                            lastOriginalDraft = null
                        }
                    },
                    onPickInputLang = { showInputLangDialog = true },
                    onCancelReply = { viewModel.setReplyTarget(null) },
                    onSend = { panguOverride ->
                        dispatchOutgoingText(draftText, panguOverride)
                    },
                )
            }
        }

        // Long-press Scrim Focus Overlay & Anchored Quick Reactions / Menu
        AnimatedVisibility(
            visible = menuMessage != null,
            enter = fadeIn(AstatMotion.telegramTween(reduceMotion)) +
                scaleIn(animationSpec = AstatMotion.telegramTween(reduceMotion), initialScale = 0.94f),
            exit = fadeOut(AstatMotion.telegramTween(reduceMotion, AstatMotion.SCRIM_DISMISS_DURATION_MS)) +
                scaleOut(
                    animationSpec = AstatMotion.telegramTween(reduceMotion, AstatMotion.SCRIM_DISMISS_DURATION_MS),
                    targetScale = 0.94f,
                ),
        ) {
            val targetMsg = menuMessage
            if (targetMsg != null) {
                val msgTranslation = translations[targetMsg.id]
                val hasTranslation = msgTranslation?.status == TranslationStatus.SUCCESS
                val showAiTranslate = translationPrefs.enabled &&
                    translationPrefs.isLlmConfigured() &&
                    translationPrefs.provider != TranslationProvider.LLM
                val isSenderShadowBanned = prefs.messageFilters.isShadowBanned(targetMsg.senderNick)
                MessageContextMenuOverlay(
                    message = targetMsg,
                    localNickAlias = localAliases.nickAliasOrNull(serverId, targetMsg.senderNick),
                    zalgoFilterEnabled = zalgoEnabled,
                    isShadowBanned = isSenderShadowBanned,
                    translateEnabled = translationPrefs.enabled,
                    hasTranslation = hasTranslation,
                    showAiTranslate = showAiTranslate,
                    aiPresetName = translationPrefs.llmPreset.displayName,
                    onDismiss = { menuMessage = null },
                    onReact = { emoji ->
                        viewModel.toggleReaction(targetMsg.msgId, emoji)
                        menuMessage = null
                    },
                    onReply = {
                        viewModel.setReplyTarget(targetMsg)
                        menuMessage = null
                    },
                    onSelect = {
                        selectedMessageIds = selectedMessageIds + targetMsg.id
                        menuMessage = null
                    },
                    onTranslateToggle = {
                        if (hasTranslation) {
                            viewModel.clearMessageTranslation(targetMsg.id)
                        } else {
                            viewModel.translateMessage(targetMsg, isManual = true)
                        }
                        menuMessage = null
                    },
                    onAiTranslate = {
                        viewModel.translateMessage(
                            message = targetMsg,
                            isManual = true,
                            providerOverride = TranslationProvider.LLM,
                        )
                        menuMessage = null
                    },
                    onTranslateWithOtherProvider = {
                        retranslateProviderMessage = targetMsg
                        menuMessage = null
                    },
                    onCopyTranslation = {
                        msgTranslation?.translatedText?.takeIf { it.isNotBlank() }?.let { translated ->
                            clipboard.setText(AnnotatedString(translated))
                        }
                        menuMessage = null
                    },
                    onCopy = {
                        clipboard.setText(AnnotatedString(IrcTextFormatter.stripFormatting(targetMsg.rawContent)))
                        menuMessage = null
                    },
                    onMention = {
                        insertNickMention(targetMsg.senderNick)
                        menuMessage = null
                    },
                    onSetLocalAlias = {
                        editingNickAliasTarget = targetMsg.senderNick
                        menuMessage = null
                    },
                    onAddToFilter = {
                        val plain = IrcTextFormatter.stripFormatting(targetMsg.rawContent).trim()
                        if (plain.isNotEmpty()) {
                            viewModel.addSharedRegexFilter(Regex.escape(plain.take(80)))
                            Toast.makeText(
                                context,
                                resources.getString(R.string.chat_filter_added),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        menuMessage = null
                    },
                    onToggleShadowBan = {
                        val wasBanned = prefs.messageFilters.isShadowBanned(targetMsg.senderNick)
                        viewModel.toggleShadowBanNick(targetMsg.senderNick)
                        Toast.makeText(
                            context,
                            resources.getString(
                                if (wasBanned) R.string.chat_shadowban_removed else R.string.chat_shadowban_added,
                                targetMsg.senderNick,
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                        menuMessage = null
                    },
                    onWhois = {
                        val nick = targetMsg.senderNick.trim()
                        if (nick.isNotEmpty()) {
                            dispatchOutgoingText("/whois $nick", false)
                        }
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
            serverId = serverId,
            localNameOverrides = localAliases,
            zalgoFilterEnabled = zalgoEnabled,
            onDismiss = { showMembersSheet = false },
            onStartDirectMessage = { nick ->
                showMembersSheet = false
                scope.launch {
                    val dmId = viewModel.openDirectMessage(nick)
                    if (dmId != null) onNavigateToChannel(dmId)
                }
            },
            onEditNickAlias = { nick ->
                showMembersSheet = false
                editingNickAliasTarget = nick
            },
        )
    }

    inspectRawMessage?.let { rawMsg ->
        MessageDetailsSheet(
            message = rawMsg,
            serverName = channel?.serverName.orEmpty(),
            channelTarget = channelTarget,
            localNickAlias = localAliases.nickAliasOrNull(serverId, rawMsg.senderNick),
            isShadowBanned = prefs.messageFilters.isShadowBanned(rawMsg.senderNick),
            onDismiss = { inspectRawMessage = null },
            onAddToFilter = { msg ->
                val plain = IrcTextFormatter.stripFormatting(msg.rawContent).trim()
                if (plain.isNotEmpty()) {
                    viewModel.addSharedRegexFilter(Regex.escape(plain.take(80)))
                    Toast.makeText(
                        context,
                        resources.getString(R.string.chat_filter_added),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onToggleShadowBan = { nick ->
                val wasBanned = prefs.messageFilters.isShadowBanned(nick)
                viewModel.toggleShadowBanNick(nick)
                Toast.makeText(
                    context,
                    resources.getString(
                        if (wasBanned) R.string.chat_shadowban_removed else R.string.chat_shadowban_added,
                        nick,
                    ),
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }

    // Jump to Date Picker Dialog
    if (showJumpToDateDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showJumpToDateDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showJumpToDateDialog = false
                        val selectedMs = datePickerState.selectedDateMillis ?: return@TextButton
                        val targetDate = Instant.ofEpochMilli(selectedMs)
                            .atZone(ZoneId.of("UTC"))
                            .toLocalDate()
                        val targetStartMs = targetDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val firstOnOrAfter = uiState.messages.firstOrNull { it.timestampEpochMs >= targetStartMs }
                        if (firstOnOrAfter != null) {
                            val revIdx = reversedMessages.indexOfFirst { it.id == firstOnOrAfter.id }
                            if (revIdx >= 0) {
                                val offset = if (hasTypingHeader) 1 else 0
                                scope.launch { listState.animateScrollToItem(revIdx + offset) }
                            }
                        } else {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.chat_jump_date_not_found),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Text(stringResource(R.string.chat_jump_date_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpToDateDialog = false }) {
                    Text(stringResource(R.string.chat_close))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Local Channel Alias Dialog
    if (showChannelAliasDialog) {
        var aliasDraft by remember(channelLocalAlias) { mutableStateOf(channelLocalAlias.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showChannelAliasDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_local_alias_channel_title)) },
            text = {
                OutlinedTextField(
                    value = aliasDraft,
                    onValueChange = { aliasDraft = it },
                    placeholder = { Text(stringResource(R.string.chat_local_alias_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setChannelLocalAlias(aliasDraft)
                        showChannelAliasDialog = false
                    },
                ) {
                    Text(stringResource(R.string.chat_topic_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showChannelAliasDialog = false }) {
                    Text(stringResource(R.string.chat_close))
                }
            },
        )
    }

    // Local Nick Alias Dialog
    editingNickAliasTarget?.let { targetNick ->
        val existingAlias = localAliases.nickAliasOrNull(serverId, targetNick).orEmpty()
        var aliasDraft by remember(targetNick, existingAlias) { mutableStateOf(existingAlias) }
        AlertDialog(
            onDismissRequest = { editingNickAliasTarget = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_local_alias_nick_title, targetNick)) },
            text = {
                OutlinedTextField(
                    value = aliasDraft,
                    onValueChange = { aliasDraft = it },
                    placeholder = { Text(stringResource(R.string.chat_local_alias_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setNickLocalAlias(targetNick, aliasDraft)
                        editingNickAliasTarget = null
                    },
                ) {
                    Text(stringResource(R.string.chat_topic_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNickAliasTarget = null }) {
                    Text(stringResource(R.string.chat_close))
                }
            },
        )
    }

    // Confirm Before Open External Link Dialog
    pendingExternalLinkUrl?.let { targetUrl ->
        val parsedHost = remember(targetUrl) {
            runCatching { java.net.URI(targetUrl).host.orEmpty() }.getOrDefault("")
        }
        AlertDialog(
            onDismissRequest = { pendingExternalLinkUrl = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_confirm_link_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (parsedHost.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = stringResource(R.string.chat_confirm_link_host, parsedHost),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    SelectionContainer {
                        Text(
                            text = targetUrl,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExternalLinkUrl = null
                        runCatching { uriHandler.openUri(targetUrl) }
                    },
                ) {
                    Text(stringResource(R.string.chat_confirm_link_open))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(targetUrl))
                            pendingExternalLinkUrl = null
                        },
                    ) {
                        Text(stringResource(R.string.chat_confirm_link_copy))
                    }
                    TextButton(onClick = { pendingExternalLinkUrl = null }) {
                        Text(stringResource(R.string.chat_close))
                    }
                }
            },
        )
    }

    // Confirm Before Send Slash Command Dialog
    pendingSlashCommand?.let { (cmdText, panguOverride) ->
        AlertDialog(
            onDismissRequest = { pendingSlashCommand = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_confirm_cmd_title)) },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LocalAstatColors.current.canvasSurface,
                    border = BorderStroke(0.5.dp, LocalAstatColors.current.bubbleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = cmdText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(12.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingSlashCommand = null
                        viewModel.sendMessage(cmdText, panguOverride = panguOverride)
                        draftText = ""
                        lastOriginalDraft = null
                    },
                ) {
                    Text(stringResource(R.string.chat_confirm_cmd_send))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSlashCommand = null }) {
                    Text(stringResource(R.string.chat_close))
                }
            },
        )
    }

    if (showTopicDialog) {
        var editableTopic by remember(channel?.topic) { mutableStateOf(channel?.topic.orEmpty()) }
        val currentTopicText = channel?.topic.orEmpty()
        val canEditTopic = uiState.canEditTopic
        val lockReasonRes = when (uiState.topicEditBlockReason) {
            TopicEditBlockReason.DISCONNECTED -> R.string.chat_topic_locked_offline
            TopicEditBlockReason.NOT_JOINED -> R.string.chat_topic_locked_not_joined
            TopicEditBlockReason.TOPIC_LOCKED_NEEDS_OP -> R.string.chat_topic_locked_op_only
            TopicEditBlockReason.NOT_A_CHANNEL, null -> null
        }
        AlertDialog(
            onDismissRequest = {
                showTopicDialog = false
                viewModel.clearTranslatedTopic()
            },
            shape = RoundedCornerShape(26.dp),
            title = { Text(stringResource(R.string.chat_topic_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = windowMetrics.maxDialogHeightDp.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = currentTopicText.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.chat_topic_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (translationPrefs.enabled && currentTopicText.isNotBlank()) {
                        if (translatedTopic != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = translatedTopic.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        } else {
                            TextButton(
                                onClick = { viewModel.translateTopic(currentTopicText) },
                                enabled = !isTranslatingTopic,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                if (isTranslatingTopic) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 1.6.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.chat_translating))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.chat_topic_translate))
                                }
                            }
                        }
                    }
                    if (canEditTopic) {
                        OutlinedTextField(
                            value = editableTopic,
                            onValueChange = { editableTopic = it },
                            placeholder = { Text(stringResource(R.string.chat_topic_edit_hint)) },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (isChannel && lockReasonRes != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, LocalAstatColors.current.bubbleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = stringResource(lockReasonRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (canEditTopic) {
                    Button(
                        onClick = {
                            viewModel.setTopic(editableTopic)
                            showTopicDialog = false
                            viewModel.clearTranslatedTopic()
                        },
                        enabled = editableTopic.isNotBlank() && editableTopic != channel?.topic.orEmpty(),
                    ) {
                        Text(stringResource(R.string.chat_topic_save))
                    }
                } else {
                    TextButton(
                        onClick = {
                            showTopicDialog = false
                            viewModel.clearTranslatedTopic()
                        },
                    ) {
                        Text(stringResource(R.string.chat_close))
                    }
                }
            },
            dismissButton = if (canEditTopic) {
                {
                    TextButton(
                        onClick = {
                            showTopicDialog = false
                            viewModel.clearTranslatedTopic()
                        },
                    ) {
                        Text(stringResource(R.string.chat_close))
                    }
                }
            } else {
                null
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
                                    .heightIn(max = minOf(280, windowMetrics.maxDialogHeightDp).dp),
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
                                    .heightIn(max = windowMetrics.maxDialogHeightDp.dp)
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

    if (showTargetLangDialog) {
        TranslationLanguagePickerDialog(
            title = stringResource(R.string.chat_translate_target_title),
            selectedCode = translationPrefs.perChannelTargetLang[uiState.channelId].orEmpty(),
            includeSystemDefault = true,
            preferredCodes = translationPrefs.preferredTargetLanguages,
            onSelect = { code ->
                viewModel.setChannelTargetLanguage(code)
                showTargetLangDialog = false
            },
            onDismiss = { showTargetLangDialog = false },
        )
    }

    if (showInputLangDialog) {
        TranslationLanguagePickerDialog(
            title = stringResource(R.string.chat_translate_input_title),
            selectedCode = translationPrefs.inputLanguageForChannel(uiState.channelId),
            includeSystemDefault = false,
            preferredCodes = translationPrefs.preferredTargetLanguages,
            onSelect = { code ->
                viewModel.setChannelInputLanguage(code)
                showInputLangDialog = false
            },
            onDismiss = { showInputLangDialog = false },
        )
    }

    if (showProviderDialog) {
        TranslationProviderPickerDialog(
            selectedProvider = translationPrefs.provider,
            onSelect = { provider ->
                viewModel.setTranslationProvider(provider)
                showProviderDialog = false
            },
            onDismiss = { showProviderDialog = false },
        )
    }

    retranslateProviderMessage?.let { targetMsg ->
        TranslationProviderPickerDialog(
            selectedProvider = translationPrefs.provider,
            onSelect = { provider ->
                viewModel.translateMessage(
                    message = targetMsg,
                    isManual = true,
                    providerOverride = provider,
                )
                retranslateProviderMessage = null
            },
            onDismiss = { retranslateProviderMessage = null },
        )
    }
}

@Composable
private fun AutoTranslateBannerStrip(
    isActive: Boolean,
    isTranslating: Boolean,
    targetLangName: String,
    providerLabel: String,
    hazeState: dev.chrisbanes.haze.HazeState,
    onEnableAutoTranslate: () -> Unit,
    onDismissPrompt: () -> Unit,
    onPickProvider: () -> Unit,
    onPickTargetLang: () -> Unit,
    onTurnOff: () -> Unit,
) {
    GlassSurface(
        hazeState = hazeState,
        shape = RoundedCornerShape(16.dp),
        elevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        if (isActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isTranslating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 1.8.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.chat_auto_translate_banner, targetLangName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPickTargetLang)
                        .padding(vertical = 4.dp),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                        .clickable(onClick = onPickProvider)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = providerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                    )
                }
                Text(
                    text = stringResource(R.string.chat_auto_translate_off),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTurnOff)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clickable(onClick = onEnableAutoTranslate)
                    .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.chat_auto_translate_prompt, targetLangName),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismissPrompt),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.chat_auto_translate_dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TranslationLanguagePickerDialog(
    title: String,
    selectedCode: String,
    includeSystemDefault: Boolean,
    preferredCodes: List<String> = emptyList(),
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            val dialogMetrics = LocalAstatWindowMetrics.current
            Column(
                modifier = Modifier
                    .heightIn(max = dialogMetrics.maxDialogHeightDp.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (preferredCodes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        preferredCodes.distinct().forEach { code ->
                            val isSelected = selectedCode.equals(code, ignoreCase = true)
                            Surface(
                                onClick = { onSelect(code) },
                                shape = CircleShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                                },
                            ) {
                                Text(
                                    text = TranslationLanguageCatalog.shortBadgeCode(code),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = LocalAstatColors.current.subtleDivider,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                if (includeSystemDefault) {
                    LanguageOptionRow(
                        label = stringResource(R.string.chat_lang_system_default),
                        selected = selectedCode.isBlank(),
                        onClick = { onSelect("") },
                    )
                }
                TranslationLanguageCatalog.languages.forEach { lang ->
                    LanguageOptionRow(
                        label = "${lang.nativeName} · ${lang.englishName}",
                        selected = selectedCode.equals(lang.code, ignoreCase = true),
                        onClick = { onSelect(lang.code) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.chat_close))
            }
        },
    )
}

@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            Color.Transparent
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TranslationProviderPickerDialog(
    selectedProvider: TranslationProvider,
    onSelect: (TranslationProvider) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_translate_provider_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TranslationProvider.entries.forEach { provider ->
                    LanguageOptionRow(
                        label = provider.displayName(),
                        selected = provider == selectedProvider,
                        onClick = { onSelect(provider) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.chat_close))
            }
        },
    )
}

@Composable
private fun SwipeToReplyWrapper(
    onTriggerReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnTriggerReply by rememberUpdatedState(onTriggerReply)

    val showIconPx = with(density) { 20.dp.toPx() }
    val thresholdPx = with(density) { 50.dp.toPx() }
    val maxSwipePx = with(density) { 80.dp.toPx() }
    val dragSlopPx = with(density) { 12.dp.toPx() }

    val offsetAnim = remember { Animatable(0f) }
    val outerRingAnim = remember { Animatable(0f) }
    var triggeredHaptic by remember { mutableStateOf(false) }
    var thresholdReached by remember { mutableStateOf(false) }

    val absOffset = abs(offsetAnim.value)
    val indicatorVisible = absOffset >= showIconPx
    val visibilityProgress by animateFloatAsState(
        targetValue = if (indicatorVisible) 1f else 0f,
        animationSpec = AstatMotion.effectsSpring(reduceMotion),
        label = "reply_visibility",
    )
    val fillScale by animateFloatAsState(
        targetValue = if (thresholdReached) 1.06f else 0f,
        animationSpec = AstatMotion.replyTriggerSpring(reduceMotion),
        label = "reply_fill_scale",
    )
    val arcProgress = ((absOffset - showIconPx) / (thresholdPx - showIconPx)).coerceIn(0f, 1f)

    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    var totalDx = 0f
                    var totalDy = 0f
                    var rawDragX = 0f
                    var lockedHorizontal = false
                    var yieldedVertical = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                if (lockedHorizontal && abs(offsetAnim.value) >= thresholdPx) {
                                    currentOnTriggerReply()
                                }
                                break
                            }

                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (!lockedHorizontal && !yieldedVertical) {
                                // Telegram direction lock: |dx| > 3 * |dy| prevents accidental swipes during vertical scroll
                                if (totalDx <= -dragSlopPx && abs(totalDx) > abs(totalDy) * 3f) {
                                    lockedHorizontal = true
                                    rawDragX = 0f
                                } else if (abs(totalDy) > dragSlopPx || totalDx > dragSlopPx) {
                                    yieldedVertical = true
                                }
                            }

                            if (lockedHorizontal) {
                                change.consume()
                                rawDragX = (rawDragX + delta.x).coerceAtMost(0f)
                                val pull = abs(rawDragX)
                                val dampedPull = if (pull <= thresholdPx) {
                                    -pull
                                } else {
                                    val excess = pull - thresholdPx
                                    val maxExcess = maxSwipePx - thresholdPx
                                    -(thresholdPx + maxExcess * (excess / (excess + maxExcess)))
                                }

                                val reached = abs(dampedPull) >= thresholdPx
                                if (reached && !triggeredHaptic) {
                                    triggeredHaptic = true
                                    thresholdReached = true
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    scope.launch {
                                        outerRingAnim.snapTo(0f)
                                        outerRingAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = AstatMotion.replyRingSpring(reduceMotion),
                                        )
                                    }
                                } else if (!reached && triggeredHaptic) {
                                    triggeredHaptic = false
                                    thresholdReached = false
                                }

                                scope.launch {
                                    offsetAnim.snapTo(dampedPull)
                                }
                            }
                        }
                    } finally {
                        if (lockedHorizontal || offsetAnim.value != 0f) {
                            triggeredHaptic = false
                            thresholdReached = false
                            scope.launch {
                                offsetAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = AstatMotion.swipeResetTween(reduceMotion),
                                )
                            }
                        }
                    }
                }
            },
    ) {
        if (visibilityProgress > 0.01f || absOffset > 2f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                val outerRingProgress = outerRingAnim.value
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseRadius = 16.dp.toPx()
                    val strokePx = 2.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)

                    if (visibilityProgress > 0.01f) {
                        val radius = baseRadius * visibilityProgress
                        // Subtle translucent base badge
                        drawCircle(
                            color = surfaceColor.copy(alpha = 0.78f * visibilityProgress),
                            radius = radius,
                            center = center,
                        )

                        // Stage 2 (20dp -> 50dp): live 0..360 degree progress arc
                        if (fillScale < 0.05f && arcProgress > 0f) {
                            val inset = strokePx / 2f
                            val arcRadius = (radius - inset).coerceAtLeast(1f)
                            drawArc(
                                color = primaryColor.copy(alpha = visibilityProgress),
                                startAngle = -90f,
                                sweepAngle = 360f * arcProgress,
                                useCenter = false,
                                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                                size = Size(arcRadius * 2f, arcRadius * 2f),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }

                    // Stage 3 (>= 50dp): bouncy solid cobalt fill + expanding confirmation ripple ring
                    if (fillScale > 0.01f) {
                        drawCircle(
                            color = primaryColor,
                            radius = baseRadius * fillScale,
                            center = center,
                        )
                    }

                    if (thresholdReached && outerRingProgress in 0.01f..0.99f) {
                        val outRadius = baseRadius * (1f + 0.65f * outerRingProgress)
                        val ringStroke = (strokePx * (1f - outerRingProgress)).coerceAtLeast(0.5f)
                        drawCircle(
                            color = primaryColor.copy(alpha = (1f - outerRingProgress) * 0.8f),
                            radius = outRadius,
                            center = center,
                            style = Stroke(width = ringStroke),
                        )
                    }
                }

                val iconScale = if (fillScale > 0.05f) fillScale else visibilityProgress
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = if (fillScale > 0.45f) onPrimaryColor else onSurfaceColor,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                            alpha = visibilityProgress.coerceIn(0f, 1f)
                        },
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
    localNickAlias: String? = null,
    zalgoFilterEnabled: Boolean = false,
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    privacyPolicy: MediaPrivacyPolicy,
    unlockedUrls: Set<String>,
    translationState: MessageTranslationState?,
    isTranslating: Boolean,
    bilingualMode: BilingualDisplayMode,
    keepMarkdown: Boolean,
    onRetryTranslate: () -> Unit,
    onUnlockMedia: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenUrl: ((String) -> Unit)? = null,
    onChannelClick: (String) -> Unit,
    onNickClick: (String) -> Unit,
    onReplyClick: () -> Unit = {},
    onToggleReaction: (String) -> Unit,
    onClickInSelection: () -> Unit = {},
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
        animationSpec = AstatMotion.telegramTween(reduceMotion, 220),
        label = "bubble_top_inner",
    )
    val bottomInner by animateDpAsState(
        targetValue = if (isGroupedWithNext) 5.dp else 6.dp,
        animationSpec = AstatMotion.telegramTween(reduceMotion, 220),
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
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        !message.isMine && message.isMention -> BorderStroke(1.dp, relayColors.mentionAccent.copy(alpha = 0.60f))
        !message.isMine -> BorderStroke(0.5.dp, relayColors.bubbleBorder)
        else -> null
    }
    val displayNick = remember(message.senderNick, localNickAlias, zalgoFilterEnabled) {
        val raw = localNickAlias?.takeIf { it.isNotBlank() } ?: message.senderNick
        if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(raw) else raw
    }
    val selectionBg = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (relayColors.isDark) 0.14f else 0.08f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(selectionBg)
            .then(
                if (inSelectionMode) {
                    Modifier.clickable(onClick = onClickInSelection)
                } else {
                    Modifier
                },
            )
            .padding(
                start = if (inSelectionMode) 4.dp else 0.dp,
                end = if (inSelectionMode) 4.dp else 0.dp,
                top = if (isGroupedWithPrev) 1.5.dp else 9.dp,
                bottom = if (isGroupedWithNext) 1.5.dp else 2.dp,
            ),
        horizontalArrangement = if (message.isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (inSelectionMode) {
            Box(
                modifier = Modifier
                    .padding(end = 6.dp, bottom = 6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(20.dp),
                    ) {}
                }
            }
        }
        if (!message.isMine) {
            if (!isGroupedWithNext) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            if (inSelectionMode) onClickInSelection() else onNickClick(message.senderNick)
                        },
                ) {
                    AstatAvatarBadge(
                        label = displayNick,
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
            modifier = Modifier.widthIn(max = LocalAstatWindowMetrics.current.maxBubbleWidthDp.dp),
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
                        onClick = { if (inSelectionMode) onClickInSelection() },
                        onLongClick = onLongPress,
                    ),
            ) {
                val hasSuccessTranslation = translationState?.status == TranslationStatus.SUCCESS &&
                    !translationState.translatedText.isNullOrBlank()
                val translatedSpans = remember(translationState?.translatedText, keepMarkdown) {
                    val body = translationState?.translatedText.orEmpty()
                    if (body.isBlank()) persistentListOf() else IrcTextFormatter.formatTranslated(body, keepMarkdown)
                }
                val showOriginal = !hasSuccessTranslation || when (bilingualMode) {
                    BilingualDisplayMode.REPLACE -> false
                    BilingualDisplayMode.MANUAL_ONLY -> translationState?.isManual == true
                    BilingualDisplayMode.ALWAYS -> true
                }
                val inlineTranslationOnly = !showOriginal && hasSuccessTranslation
                val hasTranslationBelow = translationState != null && showOriginal
                val noExtras = message.mediaAttachments.isEmpty() && message.reactions.isEmpty()
                val canInlineOriginalTime = noExtras && !hasTranslationBelow && !inlineTranslationOnly &&
                    (message.kind == MessageKind.ACTION || canInlineTimestampInFormattedContent(message.formattedSpans))
                val canInlineTranslatedTime = noExtras &&
                    (inlineTranslationOnly || (hasTranslationBelow && hasSuccessTranslation)) &&
                    canInlineTimestampInFormattedContent(translatedSpans)
                val hasInlineTimestamp = canInlineOriginalTime || canInlineTranslatedTime

                CompactBubbleColumn(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalSpacingPx = with(LocalDensity.current) { 4.dp.roundToPx() },
                ) {
                    if (!message.isMine && !isGroupedWithPrev) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable {
                                if (inSelectionMode) onClickInSelection() else onNickClick(message.senderNick)
                            },
                        ) {
                            Text(
                                text = displayNick,
                                style = MaterialTheme.typography.labelLarge,
                                color = themedNickAccentColor(message.senderColorSeed),
                            )
                            if (!localNickAlias.isNullOrBlank()) {
                                Text(
                                    text = "@${message.senderNick}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    message.replyTo?.let { reply ->
                        val replyExcerpt = remember(reply.excerpt, zalgoFilterEnabled) {
                            if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(reply.excerpt) else reply.excerpt
                        }
                        ReplyQuoteStrip(
                            senderNick = reply.senderNick.ifBlank { "..." },
                            excerpt = replyExcerpt,
                            isOutgoing = message.isMine,
                            onClick = if (inSelectionMode) onClickInSelection else onReplyClick,
                        )
                    }

                    if (showOriginal) {
                        TranslationShimmerOverlay(
                            active = isTranslating,
                            accentColor = if (message.isMine) Color.White else MaterialTheme.colorScheme.primary,
                            reduceMotion = reduceMotion,
                        ) {
                            if (message.kind == MessageKind.ACTION) {
                                val actionAnnotated = remember(displayNick, message.rawContent, zalgoFilterEnabled) {
                                    val body = if (zalgoFilterEnabled) {
                                        ZalgoSanitizer.sanitize(message.rawContent)
                                    } else {
                                        message.rawContent
                                    }
                                    AnnotatedString("* $displayNick $body")
                                }
                                val actionStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontStyle = FontStyle.Italic,
                                    color = textColor,
                                )
                                if (canInlineOriginalTime) {
                                    InlineTimestampTextLayout(
                                        text = actionAnnotated,
                                        textStyle = actionStyle,
                                        timestamp = {
                                            BubbleTimestampMeta(
                                                epochMs = message.timestampEpochMs,
                                                isOutgoing = message.isMine,
                                                color = metaColor,
                                            )
                                        },
                                    )
                                } else {
                                    Text(
                                        text = actionAnnotated,
                                        style = actionStyle,
                                    )
                                }
                            } else {
                                MessageFormattedContent(
                                    spans = message.formattedSpans,
                                    textColor = textColor,
                                    isOutgoingBubble = message.isMine,
                                    onChannelClick = onChannelClick,
                                    onOpenUrl = onOpenUrl,
                                    zalgoFilterEnabled = zalgoFilterEnabled,
                                    inlineTrailingTimestamp = if (canInlineOriginalTime) {
                                        {
                                            BubbleTimestampMeta(
                                                epochMs = message.timestampEpochMs,
                                                isOutgoing = message.isMine,
                                                color = metaColor,
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }

                    if (translationState != null && translationState.status != TranslationStatus.LOADING) {
                        BubbleTranslationBlock(
                            state = translationState,
                            translatedSpans = translatedSpans,
                            isReplacedMode = inlineTranslationOnly,
                            isOutgoingBubble = message.isMine,
                            textColor = textColor,
                            metaColor = metaColor,
                            accentColor = if (message.isMine) relayColors.outgoingSecondary else MaterialTheme.colorScheme.primary,
                            dividerColor = if (message.isMine) relayColors.outgoingSecondary.copy(alpha = 0.28f) else relayColors.subtleDivider,
                            onChannelClick = onChannelClick,
                            onOpenUrl = onOpenUrl,
                            zalgoFilterEnabled = zalgoFilterEnabled,
                            inlineTrailingTimestamp = if (canInlineTranslatedTime) {
                                {
                                    BubbleTimestampMeta(
                                        epochMs = message.timestampEpochMs,
                                        isOutgoing = message.isMine,
                                        color = metaColor,
                                    )
                                }
                            } else {
                                null
                            },
                            onRetry = onRetryTranslate,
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

                    if (!hasInlineTimestamp) {
                        if (message.reactions.isNotEmpty()) {
                            Row(
                                modifier = Modifier.padding(top = 2.dp),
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
                            Box(contentAlignment = Alignment.CenterEnd) {
                                BubbleTimestampMeta(
                                    epochMs = message.timestampEpochMs,
                                    isOutgoing = message.isMine,
                                    color = metaColor,
                                )
                            }
                        }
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
    localNickAlias: String? = null,
    zalgoFilterEnabled: Boolean = false,
    inSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    privacyPolicy: MediaPrivacyPolicy,
    unlockedUrls: Set<String>,
    translationState: MessageTranslationState?,
    isTranslating: Boolean,
    bilingualMode: BilingualDisplayMode,
    keepMarkdown: Boolean,
    onRetryTranslate: () -> Unit,
    onUnlockMedia: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenUrl: ((String) -> Unit)? = null,
    onChannelClick: (String) -> Unit,
    onNickClick: (String) -> Unit,
    onReplyClick: () -> Unit = {},
    onToggleReaction: (String) -> Unit,
    onClickInSelection: () -> Unit = {},
    onLongPress: () -> Unit,
) {
    if (message.kind == MessageKind.SYSTEM || message.kind == MessageKind.NOTICE) {
        SystemNoticePill(message)
        return
    }

    val relayColors = LocalAstatColors.current
    val showHeader = message.groupPosition == BubbleGroupPosition.SINGLE ||
        message.groupPosition == BubbleGroupPosition.TOP
    val displayNick = remember(message.senderNick, localNickAlias, zalgoFilterEnabled) {
        val raw = localNickAlias?.takeIf { it.isNotBlank() } ?: message.senderNick
        if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(raw) else raw
    }

    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (relayColors.isDark) 0.16f else 0.10f)
        message.isMention -> relayColors.mentionContainer.copy(alpha = 0.65f)
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .combinedClickable(
                onClick = { if (inSelectionMode) onClickInSelection() },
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
        if (inSelectionMode) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp, top = 6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(20.dp),
                    ) {}
                }
            }
        }
        if (showHeader) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        if (inSelectionMode) onClickInSelection() else onNickClick(message.senderNick)
                    },
            ) {
                AstatAvatarBadge(
                    label = displayNick,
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
                        text = displayNick,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = themedNickAccentColor(message.senderColorSeed),
                        modifier = Modifier.clickable {
                            if (inSelectionMode) onClickInSelection() else onNickClick(message.senderNick)
                        },
                    )
                    if (!localNickAlias.isNullOrBlank()) {
                        Text(
                            text = "@${message.senderNick}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = formatMsgTime(message.timestampEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            message.replyTo?.let { reply ->
                val replyExcerpt = remember(reply.excerpt, zalgoFilterEnabled) {
                    if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(reply.excerpt) else reply.excerpt
                }
                ReplyQuoteStrip(
                    senderNick = reply.senderNick.ifBlank { "..." },
                    excerpt = replyExcerpt,
                    isOutgoing = false,
                    onClick = if (inSelectionMode) onClickInSelection else onReplyClick,
                )
            }

            val hasSuccessTranslation = translationState?.status == TranslationStatus.SUCCESS &&
                !translationState.translatedText.isNullOrBlank()
            val showOriginal = !hasSuccessTranslation || when (bilingualMode) {
                BilingualDisplayMode.REPLACE -> false
                BilingualDisplayMode.MANUAL_ONLY -> translationState?.isManual == true
                BilingualDisplayMode.ALWAYS -> true
            }

            if (showOriginal) {
                TranslationShimmerOverlay(
                    active = isTranslating,
                    accentColor = MaterialTheme.colorScheme.primary,
                    reduceMotion = LocalReduceMotion.current,
                ) {
                    if (message.kind == MessageKind.ACTION) {
                        val actionBody = if (zalgoFilterEnabled) {
                            ZalgoSanitizer.sanitize(message.rawContent)
                        } else {
                            message.rawContent
                        }
                        Text(
                            text = "* $displayNick $actionBody",
                            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        )
                    } else {
                        MessageFormattedContent(
                            spans = message.formattedSpans,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            isOutgoingBubble = false,
                            onChannelClick = onChannelClick,
                            onOpenUrl = onOpenUrl,
                            zalgoFilterEnabled = zalgoFilterEnabled,
                        )
                    }
                }
            }

            if (translationState != null && translationState.status != TranslationStatus.LOADING) {
                val streamTranslatedSpans = remember(translationState.translatedText, keepMarkdown) {
                    val body = translationState.translatedText.orEmpty()
                    if (body.isBlank()) persistentListOf() else IrcTextFormatter.formatTranslated(body, keepMarkdown)
                }
                BubbleTranslationBlock(
                    state = translationState,
                    translatedSpans = streamTranslatedSpans,
                    isReplacedMode = !showOriginal,
                    isOutgoingBubble = false,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    metaColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    accentColor = MaterialTheme.colorScheme.primary,
                    dividerColor = relayColors.subtleDivider,
                    onChannelClick = onChannelClick,
                    onOpenUrl = onOpenUrl,
                    zalgoFilterEnabled = zalgoFilterEnabled,
                    inlineTrailingTimestamp = null,
                    onRetry = onRetryTranslate,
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
private fun CompactBubbleColumn(
    verticalSpacingPx: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = content,
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(0, 0) {}
        }
        val childConstraints = Constraints(
            minWidth = 0,
            maxWidth = constraints.maxWidth,
            minHeight = 0,
            maxHeight = constraints.maxHeight,
        )
        val placeables = ArrayList<androidx.compose.ui.layout.Placeable>(measurables.size)
        var maxChildWidth = 0
        for (i in 0 until measurables.lastIndex) {
            val p = measurables[i].measure(childConstraints)
            placeables.add(p)
            if (p.width > maxChildWidth) maxChildWidth = p.width
        }
        // Pass the widest preceding child (e.g., senderNick or ReplyQuoteStrip) as minWidth
        // to the final child (InlineTimestampTextLayout / footer) so timestamps always pin
        // flush to the exact bottom-right corner of the bubble without ever stretching to maxWidth.
        val lastPlaceable = measurables.last().measure(
            Constraints(
                minWidth = maxChildWidth.coerceAtMost(constraints.maxWidth),
                maxWidth = constraints.maxWidth,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            ),
        )
        placeables.add(lastPlaceable)
        if (lastPlaceable.width > maxChildWidth) maxChildWidth = lastPlaceable.width

        val totalWidth = maxChildWidth.coerceIn(constraints.minWidth, constraints.maxWidth)
        val totalHeight = (
            placeables.sumOf { it.height } +
                verticalSpacingPx * (placeables.size - 1).coerceAtLeast(0)
            ).coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(totalWidth, totalHeight) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(0, y)
                y += placeable.height + verticalSpacingPx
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
private fun formatDateLabel(date: LocalDate): String {
    val today = remember { LocalDate.now(ZoneId.systemDefault()) }
    return when (date) {
        today -> stringResource(R.string.chat_date_today)
        today.minusDays(1) -> stringResource(R.string.chat_date_yesterday)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

@Composable
private fun DateSeparatorPill(date: LocalDate) {
    val astatColors = LocalAstatColors.current
    val label = formatDateLabel(date)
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
private fun FloatingDatePill(
    date: LocalDate,
    hazeState: dev.chrisbanes.haze.HazeState,
) {
    val label = formatDateLabel(date)
    GlassSurface(
        hazeState = hazeState,
        shape = CircleShape,
        elevation = 6.dp,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun SlashCommandGlassDrawer(
    commands: List<SlashCommandSpec>,
    showCategoryTabs: Boolean,
    hazeState: dev.chrisbanes.haze.HazeState,
    onSelectCommand: (SlashCommandSpec) -> Unit,
) {
    val astatColors = LocalAstatColors.current
    var selectedCategory by remember(showCategoryTabs) {
        mutableStateOf(SlashCommandCategory.ALL)
    }
    val visibleCommands = remember(commands, selectedCategory, showCategoryTabs) {
        if (!showCategoryTabs || selectedCategory == SlashCommandCategory.ALL) {
            commands
        } else {
            commands.filter { it.category == selectedCategory }
        }
    }

    val drawerMetrics = LocalAstatWindowMetrics.current
    Box(
        modifier = Modifier
            .widthIn(max = drawerMetrics.maxContentWidthDp.dp)
            .fillMaxWidth()
            .padding(
                start = drawerMetrics.horizontalOuterPaddingDp.dp,
                end = drawerMetrics.horizontalOuterPaddingDp.dp,
                bottom = 4.dp,
            ),
    ) {
        GlassSurface(
            hazeState = hazeState,
            shape = RoundedCornerShape(22.dp),
            elevation = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.chat_commands_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                    ) {
                        Text(
                            text = stringResource(R.string.chat_commands_hint),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                if (showCategoryTabs) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(SlashCommandCategory.entries, key = { it.name }) { category ->
                            val selected = category == selectedCategory
                            Surface(
                                onClick = { selectedCategory = category },
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = if (selected) null else BorderStroke(0.5.dp, astatColors.bubbleBorder),
                            ) {
                                Text(
                                    text = stringResource(category.labelRes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = astatColors.subtleDivider,
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = minOf(224, (drawerMetrics.screenHeightDp * 0.34f).toInt().coerceAtLeast(136)).dp),
                ) {
                    itemsIndexed(visibleCommands, key = { _, spec -> spec.command }) { index, spec ->
                        val isTopMatch = index == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isTopMatch) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .clickable { onSelectCommand(spec) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isTopMatch) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (isTopMatch) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        } else {
                                            astatColors.bubbleBorder
                                        },
                                    ),
                                ) {
                                    Text(
                                        text = spec.syntaxLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = if (isTopMatch) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(spec.descriptionRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (index < visibleCommands.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = astatColors.subtleDivider,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                    }
                }
            }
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
    onClick: (() -> Unit)? = null,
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
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 5.dp),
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

/**
 * Telegram / NagramX-style zero-height-shift translation shimmer drawn directly over the
 * original message text (`ChatMessageCell.java` LoadingDrawable: 5dp rounded highlight,
 * 5% -> 18% accent sweep, 350ms EASE_OUT_QUINT fade).
 */
private val EASE_OUT_QUINT = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
private fun TranslationShimmerOverlay(
    active: Boolean,
    accentColor: Color,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val fadeAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 350,
            easing = EASE_OUT_QUINT,
        ),
        label = "translation_shimmer_alpha",
    )
    val sweepFraction = if ((active || fadeAlpha > 0.01f) && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "translation_shimmer_wave")
        val progress by infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "translation_shimmer_sweep",
        )
        progress
    } else {
        0.5f
    }

    Box(
        modifier = if (fadeAlpha > 0.01f) {
            Modifier.drawWithContent {
                drawContent()
                val radiusPx = 5.dp.toPx()
                val corner = CornerRadius(radiusPx, radiusPx)
                val bandWidth = (size.width * 0.65f).coerceAtLeast(48.dp.toPx())
                val centerX = size.width * sweepFraction
                val brush = if (reduceMotion) {
                    SolidColor(accentColor.copy(alpha = 0.12f * fadeAlpha))
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.05f * fadeAlpha),
                            accentColor.copy(alpha = 0.22f * fadeAlpha),
                            accentColor.copy(alpha = 0.05f * fadeAlpha),
                        ),
                        start = Offset(centerX - bandWidth, 0f),
                        end = Offset(centerX + bandWidth, size.height * 0.25f),
                    )
                }
                drawRoundRect(
                    brush = brush,
                    cornerRadius = corner,
                )
            }
        } else {
            Modifier
        },
    ) {
        content()
    }
}

@Composable
private fun BubbleTranslationBlock(
    state: MessageTranslationState,
    translatedSpans: ImmutableList<FormattedSpan>,
    isReplacedMode: Boolean,
    isOutgoingBubble: Boolean,
    textColor: Color,
    metaColor: Color,
    accentColor: Color,
    dividerColor: Color,
    onChannelClick: (String) -> Unit,
    onOpenUrl: ((String) -> Unit)? = null,
    zalgoFilterEnabled: Boolean = false,
    inlineTrailingTimestamp: (@Composable () -> Unit)?,
    onRetry: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (!isReplacedMode) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = dividerColor,
                modifier = Modifier.padding(vertical = 2.dp),
            )
        }
        when (state.status) {
            TranslationStatus.LOADING -> Unit
            TranslationStatus.ERROR -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = state.errorMessage ?: "Translation failed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = stringResource(R.string.chat_translate_retry),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            TranslationStatus.SUCCESS -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = stringResource(R.string.chat_translated_by, state.providerLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor,
                    )
                }
                if (translatedSpans.isNotEmpty()) {
                    MessageFormattedContent(
                        spans = translatedSpans,
                        textColor = textColor,
                        isOutgoingBubble = isOutgoingBubble,
                        onChannelClick = onChannelClick,
                        onOpenUrl = onOpenUrl,
                        zalgoFilterEnabled = zalgoFilterEnabled,
                        inlineTrailingTimestamp = inlineTrailingTimestamp,
                    )
                } else {
                    val body = state.translatedText.orEmpty()
                    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor)
                    if (inlineTrailingTimestamp != null) {
                        InlineTimestampTextLayout(
                            text = AnnotatedString(body),
                            textStyle = bodyStyle,
                            timestamp = inlineTrailingTimestamp,
                        )
                    } else {
                        Text(
                            text = body,
                            style = bodyStyle,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatComposerBar(
    channelTarget: String,
    useChannelNameHint: Boolean = true,
    panguEnabled: Boolean = false,
    draftText: String,
    replyingTo: ChatMessage?,
    hazeState: dev.chrisbanes.haze.HazeState,
    translateEnabled: Boolean = false,
    inputTranslateLang: String = "en",
    isTranslatingDraft: Boolean = false,
    canUndoDraft: Boolean = false,
    onDraftChanged: (String) -> Unit,
    onToggleSlash: () -> Unit,
    onTranslateDraft: () -> Unit = {},
    onUndoDraft: () -> Unit = {},
    onPickInputLang: () -> Unit = {},
    onCancelReply: () -> Unit,
    onSend: (Boolean?) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val astatColors = LocalAstatColors.current
    val windowMetrics = LocalAstatWindowMetrics.current
    var showSendOptionsMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .widthIn(max = windowMetrics.maxContentWidthDp.dp)
            .fillMaxWidth()
            .padding(
                horizontal = windowMetrics.horizontalOuterPaddingDp.dp,
                vertical = if (windowMetrics.isShortHeight) 4.dp else 8.dp,
            ),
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
                    enter = expandVertically(AstatMotion.telegramTween(reduceMotion)) +
                        fadeIn(AstatMotion.telegramTween(reduceMotion, 200)),
                    exit = shrinkVertically(AstatMotion.telegramTween(reduceMotion, 180)) +
                        fadeOut(AstatMotion.telegramTween(reduceMotion, 140)),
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
                            text = if (useChannelNameHint) {
                                stringResource(R.string.chat_input_hint_channel, channelTarget)
                            } else {
                                stringResource(R.string.chat_composer_hint_generic)
                            },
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

                if (translateEnabled) {
                    if (canUndoDraft) {
                        Surface(
                            onClick = onUndoDraft,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = stringResource(R.string.chat_translate_draft_undo),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = !isTranslatingDraft,
                                onClick = onTranslateDraft,
                                onLongClick = onPickInputLang,
                            ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isTranslatingDraft) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.6.dp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = stringResource(R.string.chat_translate_draft_desc),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.chat_translate_draft_pill,
                                    TranslationLanguageCatalog.shortBadgeCode(inputTranslateLang),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                val canSend = draftText.isNotBlank()
                val sendScale by animateFloatAsState(
                    targetValue = if (canSend) 1f else 0.88f,
                    animationSpec = AstatMotion.snappySpring(reduceMotion),
                    label = "send_btn_scale",
                )
                Box {
                    Surface(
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
                            }
                            .clip(CircleShape)
                            .combinedClickable(
                                enabled = canSend,
                                onClick = { onSend(null) },
                                onLongClick = { showSendOptionsMenu = true },
                            ),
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
                    DropdownMenu(
                        expanded = showSendOptionsMenu,
                        onDismissRequest = { showSendOptionsMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(
                                        if (panguEnabled) R.string.chat_pangu_send_without else R.string.chat_pangu_send_with,
                                    ),
                                )
                            },
                            onClick = {
                                showSendOptionsMenu = false
                                onSend(!panguEnabled)
                            },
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
    localNickAlias: String? = null,
    zalgoFilterEnabled: Boolean = false,
    isShadowBanned: Boolean = false,
    translateEnabled: Boolean,
    hasTranslation: Boolean,
    showAiTranslate: Boolean = false,
    aiPresetName: String = "",
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onSelect: () -> Unit = {},
    onTranslateToggle: () -> Unit,
    onAiTranslate: () -> Unit = {},
    onTranslateWithOtherProvider: () -> Unit = {},
    onCopyTranslation: () -> Unit = {},
    onCopy: () -> Unit,
    onMention: () -> Unit,
    onSetLocalAlias: () -> Unit = {},
    onAddToFilter: () -> Unit = {},
    onToggleShadowBan: () -> Unit = {},
    onWhois: () -> Unit,
    onInspectRaw: () -> Unit,
) {
    val astatColors = LocalAstatColors.current
    val bubbleAlignment = if (message.isMine) Alignment.End else Alignment.Start
    val outgoingBrush = remember(astatColors.outgoingBubbleTop, astatColors.outgoingBubble) {
        Brush.verticalGradient(
            colors = listOf(astatColors.outgoingBubbleTop, astatColors.outgoingBubble),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(horizontal = 18.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = bubbleAlignment,
        ) {
            // Floating Quick-Reaction Pill Bar anchored above the focused bubble
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                shadowElevation = 10.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        val reactedByMe = message.reactions.any { it.emoji == emoji && it.reactedByMe }
                        Surface(
                            onClick = { onReact(emoji) },
                            shape = CircleShape,
                            color = if (reactedByMe) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 21.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Sharp Focused Message Bubble with partial text selection support
            val bubbleShape = RoundedCornerShape(20.dp)
            val overlayMetrics = LocalAstatWindowMetrics.current
            Surface(
                shape = bubbleShape,
                color = if (message.isMine) Color.Transparent else astatColors.incomingBubble,
                border = if (message.isMine) null else BorderStroke(0.5.dp, astatColors.bubbleBorder),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .widthIn(max = overlayMetrics.maxFocusBubbleWidthDp.dp)
                    .fillMaxWidth()
                    .clip(bubbleShape)
                    .then(if (message.isMine) Modifier.background(outgoingBrush) else Modifier),
            ) {
                val primaryTextColor = if (message.isMine) astatColors.outgoingOnBubble else astatColors.incomingOnBubble
                val secondaryTextColor = if (message.isMine) astatColors.outgoingSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val senderLabel = remember(message.senderNick, localNickAlias, zalgoFilterEnabled) {
                            val base = if (!localNickAlias.isNullOrBlank()) {
                                "$localNickAlias (@${message.senderNick})"
                            } else {
                                message.senderNick
                            }
                            if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(base) else base
                        }
                        Text(
                            text = senderLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (message.isMine) {
                                astatColors.outgoingOnBubble
                            } else {
                                themedNickAccentColor(message.senderColorSeed)
                            },
                        )
                        Text(
                            text = formatMsgTime(message.timestampEpochMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = secondaryTextColor,
                        )
                    }

                    message.replyTo?.let { reply ->
                        ReplyQuoteStrip(
                            senderNick = reply.senderNick.ifBlank { "..." },
                            excerpt = if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(reply.excerpt) else reply.excerpt,
                            isOutgoing = message.isMine,
                        )
                    }

                    SelectionContainer {
                        val strippedBody = remember(message.rawContent, zalgoFilterEnabled) {
                            val plain = IrcTextFormatter.stripFormatting(message.rawContent)
                            if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(plain) else plain
                        }
                        Text(
                            text = strippedBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryTextColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = minOf(200, (overlayMetrics.maxDialogHeightDp * 0.55f).toInt().coerceAtLeast(110)).dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }

                    Text(
                        text = stringResource(R.string.chat_select_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                    )
                }
            }

            // Anchored Compact Glass Context Menu (aligned to bubble side)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
                shadowElevation = 12.dp,
                modifier = Modifier.widthIn(
                    min = minOf(232, overlayMetrics.maxContextMenuWidthDp).dp,
                    max = overlayMetrics.maxContextMenuWidthDp.dp,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    ContextActionRow(
                        icon = Icons.AutoMirrored.Rounded.Reply,
                        label = stringResource(R.string.chat_action_reply),
                        onClick = onReply,
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.SelectAll,
                        label = stringResource(R.string.chat_action_select),
                        onClick = onSelect,
                    )
                    if (translateEnabled) {
                        ContextActionRow(
                            icon = Icons.Rounded.Translate,
                            label = stringResource(
                                if (hasTranslation) R.string.chat_action_show_original else R.string.chat_action_translate,
                            ),
                            onClick = onTranslateToggle,
                        )
                        if (showAiTranslate) {
                            ContextActionRow(
                                icon = Icons.Rounded.AutoAwesome,
                                label = stringResource(R.string.chat_action_translate_ai, aiPresetName),
                                onClick = onAiTranslate,
                            )
                        }
                        if (hasTranslation) {
                            ContextActionRow(
                                icon = Icons.Rounded.SwapHoriz,
                                label = stringResource(R.string.chat_action_translate_other_engine),
                                onClick = onTranslateWithOtherProvider,
                            )
                            ContextActionRow(
                                icon = Icons.Rounded.ContentCopy,
                                label = stringResource(R.string.chat_action_copy_translation),
                                onClick = onCopyTranslation,
                            )
                        }
                    }
                    ContextActionRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.chat_action_copy),
                        onClick = onCopy,
                    )
                    if (!message.isMine && message.senderNick.isNotBlank()) {
                        ContextActionRow(
                            icon = Icons.Rounded.AlternateEmail,
                            label = stringResource(R.string.chat_action_mention, message.senderNick),
                            onClick = onMention,
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = astatColors.subtleDivider,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    if (message.senderNick.isNotBlank()) {
                        ContextActionRow(
                            icon = Icons.Rounded.Edit,
                            label = stringResource(R.string.chat_action_set_local_name),
                            onClick = onSetLocalAlias,
                        )
                        ContextActionRow(
                            icon = Icons.Rounded.Person,
                            label = stringResource(R.string.chat_action_whois, message.senderNick),
                            onClick = onWhois,
                        )
                    }
                    ContextActionRow(
                        icon = Icons.Rounded.FilterAlt,
                        label = stringResource(R.string.chat_action_add_filter),
                        onClick = onAddToFilter,
                    )
                    if (!message.isMine && message.senderNick.isNotBlank()) {
                        ContextActionRow(
                            icon = Icons.Rounded.Block,
                            label = stringResource(
                                if (isShadowBanned) R.string.chat_action_unshadowban else R.string.chat_action_shadowban,
                                message.senderNick,
                            ),
                            onClick = onToggleShadowBan,
                        )
                    }
                    ContextActionRow(
                        icon = Icons.Rounded.Info,
                        label = stringResource(R.string.chat_action_message_details),
                        onClick = onInspectRaw,
                    )
                }
            }

            // Compact IRCv3 Telemetry Strip below context menu
            val shortMsgId = message.msgId.takeIf { it.isNotBlank() }?.let { id ->
                if (id.length > 12) "${id.take(5)}…${id.takeLast(4)}" else id
            }
            val telemetryText = if (shortMsgId != null) {
                "msgid: $shortMsgId · ${formatMsgTimeWithSeconds(message.timestampEpochMs)}"
            } else {
                formatMsgTimeWithSeconds(message.timestampEpochMs)
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
            ) {
                Text(
                    text = telemetryText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val MSG_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val MSG_TIME_SECONDS_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

private fun formatMsgTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(MSG_TIME_FORMATTER)

private fun formatMsgTimeWithSeconds(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .format(MSG_TIME_SECONDS_FORMATTER)

@Composable
private fun RecentChannelsPopover(
    currentChannelId: String,
    recentChannels: List<ChannelSummary>,
    localNameOverrides: LocalNameOverrides,
    zalgoFilterEnabled: Boolean,
    hazeState: dev.chrisbanes.haze.HazeState,
    onSelectChannel: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val astatColors = LocalAstatColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        contentAlignment = Alignment.TopStart,
    ) {
        GlassSurface(
            hazeState = hazeState,
            shape = RoundedCornerShape(22.dp),
            elevation = 10.dp,
            modifier = Modifier.widthIn(min = 240.dp, max = 330.dp),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.chat_recent_channels_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (recentChannels.isNotEmpty()) {
                            TextButton(
                                onClick = onClear,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_recent_channels_clear),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.chat_close),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = astatColors.subtleDivider,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                if (recentChannels.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chat_recent_channels_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        recentChannels.forEach { channel ->
                            val isCurrent = channel.id == currentChannelId
                            val rawTitle = localNameOverrides.channelDisplayName(channel.id, channel.target)
                            val title = if (zalgoFilterEnabled) ZalgoSanitizer.sanitize(rawTitle) else rawTitle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isCurrent) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable { onSelectChannel(channel.id) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AstatAvatarBadge(
                                    label = title,
                                    colorSeed = channel.target.lowercase().hashCode(),
                                    size = 30.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = channel.serverName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (channel.unreadCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = channel.unreadCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                } else if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
