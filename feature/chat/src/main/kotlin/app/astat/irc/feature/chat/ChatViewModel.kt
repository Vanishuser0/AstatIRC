package app.astat.irc.feature.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.data.repository.SendActionResult
import app.astat.irc.core.data.translate.TranslationEngine
import app.astat.irc.core.data.translate.TranslationLanguageCatalog
import app.astat.irc.core.irc.format.IrcTextFormatter
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ChannelMember
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.ChatMessage
import app.astat.irc.core.model.MessageKind
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.MessageTranslationState
import app.astat.irc.core.model.TranslationProvider
import app.astat.irc.core.model.TranslationStatus
import app.astat.irc.core.model.TypingUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val channelId: String = "",
    val channel: ChannelSummary? = null,
    val messages: ImmutableList<ChatMessage> = persistentListOf(),
    val members: ImmutableList<ChannelMember> = persistentListOf(),
    val typingUsers: ImmutableList<TypingUser> = persistentListOf(),
    val preferences: AppPreferences = AppPreferences(),
    val replyingTo: ChatMessage? = null,
    val unlockedMediaUrls: Set<String> = emptySet(),
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AstatRepository,
    private val translationEngine: TranslationEngine,
) : ViewModel() {

    val channelId: String = checkNotNull(savedStateHandle["channelId"])

    private val replyingTo = MutableStateFlow<ChatMessage?>(null)
    private val unlockedMediaUrls = MutableStateFlow<Set<String>>(emptySet())
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _searchResults = MutableStateFlow<ImmutableList<ChatMessage>>(persistentListOf())
    val searchResults: StateFlow<ImmutableList<ChatMessage>> = _searchResults.asStateFlow()
    private val _translations = MutableStateFlow<Map<String, MessageTranslationState>>(emptyMap())
    val translations: StateFlow<Map<String, MessageTranslationState>> = _translations.asStateFlow()
    private val _isTranslatingDraft = MutableStateFlow(false)
    val isTranslatingDraft: StateFlow<Boolean> = _isTranslatingDraft.asStateFlow()
    private val _translationNotice = MutableStateFlow<String?>(null)
    val translationNotice: StateFlow<String?> = _translationNotice.asStateFlow()

    private val _navigationActions = Channel<SendActionResult>(Channel.BUFFERED)
    val navigationActions: Flow<SendActionResult> = _navigationActions.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.markChannelRead(channelId)
        }
    }

    override fun onCleared() {
        repository.setActiveChannel(null)
        super.onCleared()
    }

    val uiState: StateFlow<ChatUiState> = combine(
        repository.observeChannel(channelId),
        repository.observeMessages(channelId),
        repository.observeChannelMembers(channelId),
        repository.observeTypingUsers(channelId),
        repository.observePreferences(),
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
        val reply = args[5] as ChatMessage?
        @Suppress("UNCHECKED_CAST")
        val unlocked = args[6] as Set<String>

        ChatUiState(
            channelId = channelId,
            channel = channel,
            messages = messages,
            members = members,
            typingUsers = typing,
            preferences = prefs,
            replyingTo = reply,
            unlockedMediaUrls = unlocked,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ChatUiState(channelId = channelId),
    )

    fun markRead() {
        viewModelScope.launch {
            repository.markChannelRead(channelId)
        }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val replyTarget = replyingTo.value
        replyingTo.value = null
        viewModelScope.launch {
            val result = repository.sendMessage(channelId, trimmed, replyTarget)
            repository.notifyTyping(channelId, active = false)
            if (result != SendActionResult.Sent) {
                _navigationActions.send(result)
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

    fun translateMessage(message: ChatMessage, isManual: Boolean = true) {
        val prefs = uiState.value.preferences.translation
        if (!prefs.enabled) return
        val plain = IrcTextFormatter.stripFormatting(message.rawContent).trim()
        if (plain.isEmpty()) return

        val targetLang = prefs.effectiveTargetLanguage()
        val existing = _translations.value[message.id]
        if (existing?.status == TranslationStatus.LOADING) return

        val contextLines = buildTranslationContext(message.id, prefs.llmContextSize)
        _translations.update { current ->
            current + (
                message.id to MessageTranslationState(
                    status = TranslationStatus.LOADING,
                    providerLabel = prefs.providerDisplayTag(),
                    targetLang = targetLang,
                    isManual = isManual,
                )
                )
        }
        viewModelScope.launch {
            val result = translationEngine.translate(
                text = plain,
                targetLang = targetLang,
                prefs = prefs,
                contextLines = contextLines,
            )
            result.onSuccess { (translated, providerLabel) ->
                _translations.update { current ->
                    current + (
                        message.id to MessageTranslationState(
                            status = TranslationStatus.SUCCESS,
                            translatedText = translated,
                            providerLabel = providerLabel,
                            targetLang = targetLang,
                            isManual = isManual,
                        )
                        )
                }
            }.onFailure { err ->
                _translations.update { current ->
                    current + (
                        message.id to MessageTranslationState(
                            status = TranslationStatus.ERROR,
                            providerLabel = prefs.providerDisplayTag(),
                            targetLang = targetLang,
                            isManual = isManual,
                            errorMessage = err.message ?: err::class.java.simpleName,
                        )
                        )
                }
            }
        }
    }

    fun clearMessageTranslation(messageId: String) {
        _translations.update { it - messageId }
    }

    fun triggerAutoTranslateForMessages(messages: List<ChatMessage>) {
        val prefs = uiState.value.preferences.translation
        if (!prefs.enabled || channelId !in prefs.autoTranslateChannels) return
        val targetLang = prefs.effectiveTargetLanguage()
        val currentMap = _translations.value

        messages.asSequence()
            .filter { msg ->
                !msg.isMine &&
                    msg.kind != MessageKind.SYSTEM &&
                    msg.kind != MessageKind.NOTICE
            }
            .filter { msg ->
                val state = currentMap[msg.id]
                state == null || (state.status == TranslationStatus.SUCCESS && state.targetLang != targetLang)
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
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val current = prefs.translation.autoTranslateChannels
                val nextChannels = if (channelId in current) current - channelId else current + channelId
                prefs.copy(translation = prefs.translation.copy(autoTranslateChannels = nextChannels))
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

    fun setGlobalTargetLanguage(langCode: String) {
        _translations.value = emptyMap()
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                prefs.copy(translation = prefs.translation.copy(targetLanguage = langCode))
            }
        }
    }

    fun setTranslationProvider(provider: TranslationProvider) {
        _translations.value = emptyMap()
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                prefs.copy(translation = prefs.translation.copy(provider = provider))
            }
        }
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

    private fun buildTranslationContext(messageId: String, contextSize: Int): List<String> {
        val msgs = uiState.value.messages
        val idx = msgs.indexOfFirst { it.id == messageId }
        if (idx <= 0) return emptyList()
        val fromIdx = (idx - contextSize.coerceIn(1, 10)).coerceAtLeast(0)
        return msgs.subList(fromIdx, idx)
            .filter { it.kind == MessageKind.CHAT || it.kind == MessageKind.ACTION }
            .map { msg ->
                val clean = IrcTextFormatter.stripFormatting(msg.rawContent).take(220)
                "${msg.senderNick}: $clean"
            }
    }
}
