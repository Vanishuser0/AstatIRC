package app.astat.irc.feature.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.data.repository.SendActionResult
import app.astat.irc.core.data.translate.TranslationEngine
import app.astat.irc.core.data.translate.TranslationLanguageCatalog
import app.astat.irc.core.irc.filter.MessageFilterEngine
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.irc.format.PanguSpacing
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelRegexFilters
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChannelType
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.ConnectionState
import app.astat.irc.core.model.LocalNameOverrides
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.MessageTranslationState
import app.astat.irc.core.model.RegexFilterRule
import app.astat.irc.core.model.ServerStateSummary
import app.astat.irc.core.model.TopicEditBlockReason
import app.astat.irc.core.model.TopicPermissionChecker
import app.astat.irc.core.model.TranslationProvider
import app.astat.irc.core.model.TranslationStatus
import app.astat.irc.core.model.TypingUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

data class ChatUiState(
    val channelId: String = "",
    val channel: ChannelSummary? = null,
    val messages: ImmutableList<ChatMessage> = persistentListOf(),
    val filteredMessageCount: Int = 0,
    val members: ImmutableList<ChannelMember> = persistentListOf(),
    val typingUsers: ImmutableList<TypingUser> = persistentListOf(),
    val preferences: AppPreferences = AppPreferences(),
    val replyingTo: ChatMessage? = null,
    val unlockedMediaUrls: Set<String> = emptySet(),
    val myNick: String = "",
    val isConnected: Boolean = false,
    val topicEditBlockReason: TopicEditBlockReason? = TopicEditBlockReason.DISCONNECTED,
) {
    val canEditTopic: Boolean get() = topicEditBlockReason == null
}

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AstatRepository,
    private val translationEngine: TranslationEngine,
) : ViewModel() {

    val channelId: String = checkNotNull(savedStateHandle["channelId"])

    private val filterEngine = MessageFilterEngine()
    private val replyingTo = MutableStateFlow<ChatMessage?>(null)
    private val unlockedMediaUrls = MutableStateFlow<Set<String>>(emptySet())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _searchResults = MutableStateFlow<ImmutableList<ChatMessage>>(persistentListOf())
    val searchResults: StateFlow<ImmutableList<ChatMessage>> = _searchResults.asStateFlow()
    private val transientTranslations = MutableStateFlow<Map<String, MessageTranslationState>>(emptyMap())
    private val hiddenMessageTranslations = MutableStateFlow<Set<String>>(emptySet())
    private val activeAutoJobs = ConcurrentHashMap<String, Job>()
    private val _translatingMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val translatingMessageIds: StateFlow<Set<String>> = _translatingMessageIds.asStateFlow()
    private val _isAutoTranslating = MutableStateFlow(false)
    val isAutoTranslating: StateFlow<Boolean> = _isAutoTranslating.asStateFlow()
    private var lastAutoErrorNoticeMs: Long = 0L
    private val _isTranslatingDraft = MutableStateFlow(false)
    val isTranslatingDraft: StateFlow<Boolean> = _isTranslatingDraft.asStateFlow()
    private val _translatedTopic = MutableStateFlow<String?>(null)
    val translatedTopic: StateFlow<String?> = _translatedTopic.asStateFlow()
    private val _isTranslatingTopic = MutableStateFlow(false)
    val isTranslatingTopic: StateFlow<Boolean> = _isTranslatingTopic.asStateFlow()
    private val _translationNotice = MutableStateFlow<String?>(null)
    val translationNotice: StateFlow<String?> = _translationNotice.asStateFlow()

    private val _navigationActions = Channel<SendActionResult>(Channel.BUFFERED)
    val navigationActions: Flow<SendActionResult> = _navigationActions.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.markChannelRead(channelId)
            repository.recordRecentChannel(channelId)
        }
    }

    override fun onCleared() {
        cancelAutoTranslateJobs()
        repository.setActiveChannel(null)
        super.onCleared()
    }

    val uiState: StateFlow<ChatUiState> = combine(
        repository.observeChannel(channelId),
        repository.observeMessages(channelId),
        repository.observeChannelMembers(channelId),
        repository.observeTypingUsers(channelId),
        repository.observePreferences(),
        repository.observeServers(),
        replyingTo,
        unlockedMediaUrls,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val channel = args[0] as ChannelSummary?
        @Suppress("UNCHECKED_CAST")
        val messages = args[1] as ImmutableList<ChatMessage>
        @Suppress("UNCHECKED_CAST")
        val members = args[2] as ImmutableList<ChannelMember>
        @Suppress("UNCHECKED_CAST")
        val typing = args[3] as ImmutableList<TypingUser>
        val prefs = args[4] as AppPreferences
        @Suppress("UNCHECKED_CAST")
        val servers = args[5] as ImmutableList<ServerStateSummary>
        val reply = args[6] as ChatMessage?
        @Suppress("UNCHECKED_CAST")
        val unlocked = args[7] as Set<String>

        val serverId = channel?.serverId ?: channelId.substringBefore("::")
        val serverSummary = servers.firstOrNull { it.config.id == serverId }
        val myNick = serverSummary?.config?.nickname.orEmpty()
        val isConnected = serverSummary?.connectionState is ConnectionState.Connected ||
            serverSummary?.connectionState is ConnectionState.SyncingHistory
        val blockReason = TopicPermissionChecker.topicEditBlockReason(
            channel = channel,
            members = members,
            myNick = myNick,
            isConnected = isConnected,
        )

        val isDirectMessage = channel?.type == ChannelType.DIRECT_MESSAGE
        val visibleMessages = if (prefs.messageFilters.enabled) {
            filterEngine.filterMessages(
                channelId = channelId,
                isDirectMessage = isDirectMessage,
                messages = messages,
                prefs = prefs.messageFilters,
            ).toImmutableList()
        } else {
            messages
        }
        val filteredCount = (messages.size - visibleMessages.size).coerceAtLeast(0)

        ChatUiState(
            channelId = channelId,
            channel = channel,
            messages = visibleMessages,
            filteredMessageCount = filteredCount,
            members = members,
            typingUsers = typing,
            preferences = prefs,
            replyingTo = reply,
            unlockedMediaUrls = unlocked,
            myNick = myNick,
            isConnected = isConnected,
            topicEditBlockReason = blockReason,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ChatUiState(channelId = channelId),
    )

    val recentChannels: StateFlow<ImmutableList<ChannelSummary>> = combine(
        repository.observePreferences(),
        repository.observeChannels(),
    ) { prefs, allChannels ->
        val byId = allChannels.associateBy { it.id }
        prefs.recentChannelIds.mapNotNull { id -> byId[id] }.toImmutableList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = persistentListOf(),
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val persistedTranslations: Flow<Map<String, MessageTranslationState>> =
        uiState
            .map { it.preferences.translation.targetLanguageForChannel(channelId) }
            .distinctUntilChanged()
            .flatMapLatest { targetLang ->
                repository.observeChannelTranslations(channelId, targetLang)
            }

    val translations: StateFlow<Map<String, MessageTranslationState>> = combine(
        persistedTranslations,
        transientTranslations,
        hiddenMessageTranslations,
        uiState.map {
            val t = it.preferences.translation
            t.enabled && channelId in t.autoTranslateChannels
        }.distinctUntilChanged(),
    ) { persisted, transient, hidden, autoActive ->
        val merged = LinkedHashMap<String, MessageTranslationState>(persisted.size + transient.size)
        for ((id, state) in persisted) {
            if (id in hidden) continue
            if (!state.isManual && !autoActive) continue
            merged[id] = state
        }
        for ((id, state) in transient) {
            if (id in hidden) continue
            merged[id] = state
        }
        merged
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyMap(),
    )

    fun markRead() {
        viewModelScope.launch {
            repository.markChannelRead(channelId)
        }
    }

    fun sendMessage(text: String, panguOverride: Boolean? = null) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val applyPangu = panguOverride ?: uiState.value.preferences.panguOnSendEnabled
        val outgoingText = if (applyPangu) {
            PanguSpacing.formatOutgoingMessage(trimmed)
        } else {
            trimmed
        }
        val replyTarget = replyingTo.value
        replyingTo.value = null
        viewModelScope.launch {
            val result = repository.sendMessage(channelId, outgoingText, replyTarget)
            repository.notifyTyping(channelId, active = false)
            if (result != SendActionResult.Sent) {
                _navigationActions.send(result)
            }
        }
    }

    fun clearRecentChannels() {
        viewModelScope.launch {
            repository.clearRecentChannels()
        }
    }

    fun setChannelLocalAlias(alias: String) {
        val clean = alias.trim()
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updated = if (clean.isEmpty()) {
                    prefs.localNameOverrides.channelAliases - channelId
                } else {
                    prefs.localNameOverrides.channelAliases + (channelId to clean)
                }
                prefs.copy(
                    localNameOverrides = prefs.localNameOverrides.copy(channelAliases = updated),
                )
            }
        }
    }

    fun setNickLocalAlias(nick: String, alias: String) {
        val serverId = uiState.value.channel?.serverId ?: channelId.substringBefore("::")
        val key = LocalNameOverrides.nickKey(serverId, nick)
        val clean = alias.trim()
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updated = if (clean.isEmpty()) {
                    prefs.localNameOverrides.nickAliases - key
                } else {
                    prefs.localNameOverrides.nickAliases + (key to clean)
                }
                prefs.copy(
                    localNameOverrides = prefs.localNameOverrides.copy(nickAliases = updated),
                )
            }
        }
    }

    fun addSharedRegexFilter(pattern: String, caseInsensitive: Boolean = true) {
        val clean = pattern.trim()
        if (clean.isEmpty() || MessageFilterEngine.validateRegex(clean) != null) return
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val filters = prefs.messageFilters
                val nextShared = listOf(
                    RegexFilterRule(pattern = clean, caseInsensitive = caseInsensitive, enabled = true),
                ) + filters.sharedRules
                prefs.copy(
                    messageFilters = filters.copy(
                        enabled = true,
                        sharedRules = nextShared,
                    ),
                )
            }
        }
    }

    fun addChannelRegexFilter(pattern: String, caseInsensitive: Boolean = true) {
        val clean = pattern.trim()
        if (clean.isEmpty() || MessageFilterEngine.validateRegex(clean) != null) return
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val filters = prefs.messageFilters
                val existingEntry = filters.channelRules.firstOrNull { it.channelId == channelId }
                val newRule = RegexFilterRule(pattern = clean, caseInsensitive = caseInsensitive, enabled = true)
                val nextChannelRules = if (existingEntry != null) {
                    filters.channelRules.map { entry ->
                        if (entry.channelId == channelId) entry.copy(rules = listOf(newRule) + entry.rules) else entry
                    }
                } else {
                    filters.channelRules + ChannelRegexFilters(channelId = channelId, rules = listOf(newRule))
                }
                prefs.copy(
                    messageFilters = filters.copy(
                        enabled = true,
                        channelRules = nextChannelRules,
                    ),
                )
            }
        }
    }

    fun toggleShadowBanNick(nick: String) {
        val clean = nick.trim().lowercase()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val filters = prefs.messageFilters
                val exists = filters.isShadowBanned(clean)
                val nextNicks = if (exists) {
                    filters.shadowBannedNicks.filterNot { it.equals(clean, ignoreCase = true) }.toSet()
                } else {
                    filters.shadowBannedNicks + clean
                }
                prefs.copy(
                    messageFilters = filters.copy(
                        enabled = if (!exists) true else filters.enabled,
                        shadowBannedNicks = nextNicks,
                    ),
                )
            }
        }
    }

    fun toggleExcludeSharedFiltersForCurrentChannel() {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val filters = prefs.messageFilters
                val nextExcluded = if (channelId in filters.excludedChannelIds) {
                    filters.excludedChannelIds - channelId
                } else {
                    filters.excludedChannelIds + channelId
                }
                prefs.copy(messageFilters = filters.copy(excludedChannelIds = nextExcluded))
            }
        }
    }

    fun loadOlderMessages() {
        viewModelScope.launch {
            repository.loadOlderMessages(channelId)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repository.searchMessages(channelId, query)
        }
    }

    fun setTopic(topic: String) {
        viewModelScope.launch {
            repository.setTopic(channelId, topic)
        }
    }

    fun leaveOrCloseChannel(reason: String? = null) {
        viewModelScope.launch {
            repository.partChannel(channelId, reason)
            _navigationActions.send(SendActionResult.NavigateBack)
        }
    }

    fun joinAndOpenChannel(channelName: String) {
        val serverId = uiState.value.channel?.serverId ?: return
        val normalized = ChannelSummary.normalizeChannelName(channelName)
        if (normalized.isEmpty()) return
        viewModelScope.launch {
            repository.joinChannel(serverId, normalized)
            _navigationActions.send(
                SendActionResult.NavigateToChannel(ChannelSummary.channelId(serverId, normalized)),
            )
        }
    }

    fun observeServerLogs(serverId: String): Flow<ImmutableList<String>> =
        repository.observeServerLogs(serverId)

    fun setReplyTarget(message: ChatMessage?) {
        replyingTo.value = message
    }

    fun toggleReaction(targetMsgId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(channelId, targetMsgId, emoji)
        }
    }

    fun notifyTyping(active: Boolean) {
        viewModelScope.launch {
            repository.notifyTyping(channelId, active)
        }
    }

    fun unlockMediaUrl(url: String) {
        unlockedMediaUrls.update { it + url }
    }

    fun toggleLayoutMode() {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val next = if (prefs.messageLayoutMode == MessageLayoutMode.MODERN_BUBBLE) {
                    MessageLayoutMode.COMMUNITY_STREAM
                } else {
                    MessageLayoutMode.MODERN_BUBBLE
                }
                prefs.copy(messageLayoutMode = next)
            }
        }
    }

    suspend fun openDirectMessage(nick: String): String? {
        val serverId = uiState.value.channel?.serverId ?: return null
        return repository.openDirectMessage(serverId, nick)
    }

    fun translateMessage(
        message: ChatMessage,
        isManual: Boolean = true,
        providerOverride: TranslationProvider? = null,
    ) {
        val prefs = uiState.value.preferences.translation
        if (!prefs.enabled) return
        val plain = IrcTextFormatter.stripFormatting(message.rawContent).trim()
        if (plain.isEmpty()) return

        val targetLang = prefs.targetLanguageForChannel(channelId)
        if (message.id in _translatingMessageIds.value) return
        if (!isManual && activeAutoJobs.containsKey(message.id)) return

        hiddenMessageTranslations.update { it - message.id }
        transientTranslations.update { it - message.id }
        _translatingMessageIds.update { it + message.id }

        val effectiveProvider = providerOverride ?: prefs.provider
        val shouldAttachContext = effectiveProvider == TranslationProvider.LLM &&
            prefs.llmUseContext &&
            (isManual || prefs.llmUseContextInAutoTranslate)
        val contextBlock = if (shouldAttachContext) {
            buildStructuredLlmContext(message, prefs.llmContextSize)
        } else {
            null
        }
        val loadingLabel = providerOverride?.displayName() ?: prefs.providerDisplayTag()
        val job = viewModelScope.launch {
            try {
                val result = translationEngine.translate(
                    text = plain,
                    targetLang = targetLang,
                    prefs = prefs,
                    contextBlock = contextBlock,
                    providerOverride = providerOverride,
                    isManual = isManual,
                )
                result.onSuccess { (translated, providerLabel) ->
                    val successState = MessageTranslationState(
                        status = TranslationStatus.SUCCESS,
                        translatedText = translated,
                        providerLabel = providerLabel,
                        targetLang = targetLang,
                        isManual = isManual,
                    )
                    repository.saveMessageTranslation(channelId, message.id, successState)
                    transientTranslations.update { it - message.id }
                }.onFailure { err ->
                    val messageText = err.message ?: err::class.java.simpleName
                    if (isManual) {
                        transientTranslations.update { current ->
                            current + (
                                message.id to MessageTranslationState(
                                    status = TranslationStatus.ERROR,
                                    providerLabel = loadingLabel,
                                    targetLang = targetLang,
                                    isManual = true,
                                    errorMessage = messageText,
                                )
                                )
                        }
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastAutoErrorNoticeMs > 8_000L) {
                            lastAutoErrorNoticeMs = now
                            _translationNotice.value = messageText
                        }
                    }
                }
            } finally {
                _translatingMessageIds.update { it - message.id }
                if (!isManual) {
                    activeAutoJobs.remove(message.id)
                    _isAutoTranslating.value = activeAutoJobs.isNotEmpty()
                }
            }
        }
        if (!isManual) {
            activeAutoJobs.put(message.id, job)?.cancel()
            _isAutoTranslating.value = activeAutoJobs.isNotEmpty()
        }
    }

    fun clearMessageTranslation(messageId: String) {
        activeAutoJobs.remove(messageId)?.cancel()
        _translatingMessageIds.update { it - messageId }
        _isAutoTranslating.value = activeAutoJobs.isNotEmpty()
        transientTranslations.update { it - messageId }
        hiddenMessageTranslations.update { it + messageId }
        val targetLang = uiState.value.preferences.translation.targetLanguageForChannel(channelId)
        viewModelScope.launch {
            repository.deleteMessageTranslation(messageId, targetLang)
        }
    }

    fun triggerAutoTranslateForMessages(messages: List<ChatMessage>) {
        val prefs = uiState.value.preferences.translation
        if (!prefs.enabled || channelId !in prefs.autoTranslateChannels) return
        val targetLang = prefs.targetLanguageForChannel(channelId)
        val currentMap = translations.value
        val hidden = hiddenMessageTranslations.value

        messages.asSequence()
            .filter { msg ->
                !msg.isMine &&
                    msg.kind != MessageKind.SYSTEM &&
                    msg.kind != MessageKind.NOTICE &&
                    msg.id !in hidden
            }
            .filter { msg ->
                val state = currentMap[msg.id]
                state == null || (state.status == TranslationStatus.SUCCESS && !state.targetLang.equals(targetLang, ignoreCase = true))
            }
            .filter { msg ->
                val plain = IrcTextFormatter.stripFormatting(msg.rawContent)
                !TranslationLanguageCatalog.shouldSkipAutoTranslation(
                    text = plain,
                    targetLang = targetLang,
                    doNotTranslate = prefs.doNotTranslateLanguages,
                )
            }
            .forEach { msg ->
                translateMessage(msg, isManual = false)
            }
    }

    fun toggleAutoTranslateChannel() {
        val currentlyActive = channelId in uiState.value.preferences.translation.autoTranslateChannels
        if (currentlyActive) {
            cancelAutoTranslateJobs()
            // Remove any transient loading/error states for auto-translated items
            transientTranslations.update { map -> map.filterValues { it.isManual } }
        } else {
            hiddenMessageTranslations.value = emptySet()
        }
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val current = prefs.translation.autoTranslateChannels
                val nextChannels = if (channelId in current) current - channelId else current + channelId
                prefs.copy(
                    translation = prefs.translation.copy(
                        autoTranslateChannels = nextChannels,
                        dismissedAutoTranslateBannerChannels = prefs.translation.dismissedAutoTranslateBannerChannels - channelId,
                    ),
                )
            }
        }
    }

    fun dismissAutoTranslateBanner() {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                prefs.copy(
                    translation = prefs.translation.copy(
                        dismissedAutoTranslateBannerChannels = prefs.translation.dismissedAutoTranslateBannerChannels + channelId,
                    ),
                )
            }
        }
    }

    fun setChannelInputLanguage(langCode: String) {
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updatedMap = prefs.translation.perChannelInputLang + (channelId to langCode)
                prefs.copy(translation = prefs.translation.copy(perChannelInputLang = updatedMap))
            }
        }
    }

    fun setChannelTargetLanguage(langCode: String) {
        cancelAutoTranslateJobs()
        transientTranslations.value = emptyMap()
        hiddenMessageTranslations.value = emptySet()
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val updatedMap = if (langCode.isBlank()) {
                    prefs.translation.perChannelTargetLang - channelId
                } else {
                    prefs.translation.perChannelTargetLang + (channelId to langCode)
                }
                prefs.copy(translation = prefs.translation.copy(perChannelTargetLang = updatedMap))
            }
        }
    }

    fun setTranslationProvider(provider: TranslationProvider) {
        cancelAutoTranslateJobs()
        transientTranslations.value = emptyMap()
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                prefs.copy(translation = prefs.translation.copy(provider = provider))
            }
        }
    }

    fun translateTopic(topic: String) {
        val clean = IrcTextFormatter.stripFormatting(topic).trim()
        if (clean.isEmpty() || _isTranslatingTopic.value) return
        val prefs = uiState.value.preferences.translation
        val targetLang = prefs.targetLanguageForChannel(channelId)
        _isTranslatingTopic.value = true
        viewModelScope.launch {
            val result = translationEngine.translate(
                text = clean,
                targetLang = targetLang,
                prefs = prefs,
                isManual = true,
            )
            _isTranslatingTopic.value = false
            result.onSuccess { (translated, _) ->
                _translatedTopic.value = translated
            }.onFailure { err ->
                _translationNotice.value = err.message ?: err::class.java.simpleName
            }
        }
    }

    fun clearTranslatedTopic() {
        _translatedTopic.value = null
    }

    fun translateDraft(draft: String, onTranslated: (String) -> Unit) {
        val clean = draft.trim()
        if (clean.isEmpty() || _isTranslatingDraft.value) return
        val prefs = uiState.value.preferences.translation
        val targetLang = prefs.inputLanguageForChannel(channelId)
        _isTranslatingDraft.value = true
        viewModelScope.launch {
            val result = translationEngine.translate(
                text = clean,
                targetLang = targetLang,
                prefs = prefs,
                isManual = true,
            )
            _isTranslatingDraft.value = false
            result.onSuccess { (translated, _) ->
                if (translated.isNotBlank()) {
                    onTranslated(translated)
                }
            }.onFailure { err ->
                _translationNotice.value = err.message ?: err::class.java.simpleName
            }
        }
    }

    fun clearTranslationNotice() {
        _translationNotice.value = null
    }

    private fun cancelAutoTranslateJobs() {
        val cancelledIds = activeAutoJobs.keys.toSet()
        activeAutoJobs.values.forEach { it.cancel() }
        activeAutoJobs.clear()
        if (cancelledIds.isNotEmpty()) {
            _translatingMessageIds.update { it - cancelledIds }
        }
        _isAutoTranslating.value = false
    }

    /**
     * Ported from NagramX MessageTrans.kt `buildLlmContext`:
     * Combines channel title/topic + IRCv3 reply chain (oldest -> newest) + chronological nearby
     * context messages while deduplicating and skipping URL/symbol-only noise.
     */
    private fun buildStructuredLlmContext(target: ChatMessage, contextSize: Int): String? {
        val maxMessages = contextSize.coerceIn(1, 10)
        val msgs = uiState.value.messages
        val byMsgId = msgs.asSequence().filter { it.msgId.isNotBlank() }.associateBy { it.msgId }
        val byId = msgs.associateBy { it.id }
        val seenIds = HashSet<String>(maxMessages * 2)
        seenIds.add(target.id)

        fun cleanContextText(msg: ChatMessage): String? {
            if (msg.kind != MessageKind.CHAT && msg.kind != MessageKind.ACTION) return null
            if (!seenIds.add(msg.id)) return null
            val stripped = IrcTextFormatter.stripFormatting(msg.rawContent).trim()
            if (stripped.length < 2 || stripped.none { it.isLetter() }) return null
            return "${msg.senderNick}: ${stripped.take(220)}"
        }

        val replyChain = ArrayList<String>()
        var directReplyIncluded = false
        var cursorReply = target.replyTo
        while (cursorReply != null && replyChain.size < maxMessages) {
            val matched = cursorReply.messageId.takeIf { it.isNotBlank() }?.let { ref ->
                byMsgId[ref] ?: byId[ref]
            }
            if (matched != null) {
                val text = cleanContextText(matched)
                if (text != null) {
                    replyChain.add(text)
                    if (cursorReply == target.replyTo) directReplyIncluded = true
                }
                cursorReply = matched.replyTo
            } else {
                val excerpt = IrcTextFormatter.stripFormatting(cursorReply.excerpt).trim()
                if (excerpt.length >= 2 && excerpt.any { it.isLetter() }) {
                    val nick = cursorReply.senderNick.ifBlank { "user" }
                    replyChain.add("$nick: ${excerpt.take(220)}")
                    if (cursorReply == target.replyTo) directReplyIncluded = true
                }
                break
            }
        }
        replyChain.reverse()

        val chronological = ArrayList<String>()
        val targetIdx = msgs.indexOfFirst { it.id == target.id }
        if (targetIdx > 0) {
            val remaining = maxMessages - replyChain.size
            var idx = targetIdx - 1
            while (idx >= 0 && chronological.size < remaining) {
                cleanContextText(msgs[idx])?.let { chronological.add(it) }
                idx--
            }
            chronological.reverse()
        }

        if (replyChain.isEmpty() && chronological.isEmpty()) return null

        return buildString {
            val channel = uiState.value.channel
            if (channel != null) {
                append("Channel: ").append(channel.target)
                val topic = IrcTextFormatter.stripFormatting(channel.topic).trim().take(160)
                if (topic.isNotEmpty()) {
                    append(" — Topic: ").append(topic)
                }
                append("\n\n")
            }
            if (replyChain.isNotEmpty()) {
                append("Reply chain (oldest -> newest):\n")
                replyChain.forEachIndexed { i, line ->
                    append("R").append(i + 1).append(": ").append(line).append('\n')
                }
                if (directReplyIncluded) {
                    append("Message to translate replies to: R").append(replyChain.size).append('\n')
                }
                append('\n')
            }
            if (chronological.isNotEmpty()) {
                append("Recent channel messages (chronological):\n")
                chronological.forEachIndexed { i, line ->
                    append("C").append(i + 1).append(": ").append(line).append('\n')
                }
            }
        }.trim().takeIf { it.isNotEmpty() }
    }
}
