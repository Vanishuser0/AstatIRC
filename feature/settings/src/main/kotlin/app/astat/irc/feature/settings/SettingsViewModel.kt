package app.astat.irc.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.data.translate.TranslationEngine
import app.astat.irc.core.irc.filter.MessageFilterEngine
import app.astat.irc.core.irc.net.HostAddressResolver
import app.astat.irc.core.model.AccentPreset
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ChannelRegexFilters
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.DnsResolverMode
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.LlmPreset
import app.astat.irc.core.model.LlmTestResult
import app.astat.irc.core.model.LocalNameOverrides
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MessageFilterPreferences
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.RegexFilterRule
import app.astat.irc.core.model.ServerStateSummary
import app.astat.irc.core.model.ThemeMode
import app.astat.irc.core.model.TranslationPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: AppPreferences = AppPreferences(),
    val servers: ImmutableList<ServerStateSummary> = persistentListOf(),
    val channels: ImmutableList<ChannelSummary> = persistentListOf(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: AstatRepository,
    private val translationEngine: TranslationEngine,
    private val hostAddressResolver: HostAddressResolver,
) : ViewModel() {

    private val _llmTestResult = MutableStateFlow<LlmTestResult?>(null)
    val llmTestResult: StateFlow<LlmTestResult?> = _llmTestResult.asStateFlow()

    private val _isTestingLlm = MutableStateFlow(false)
    val isTestingLlm: StateFlow<Boolean> = _isTestingLlm.asStateFlow()

    private val _fetchedLlmModels = MutableStateFlow<List<String>>(emptyList())
    val fetchedLlmModels: StateFlow<List<String>> = _fetchedLlmModels.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    private val _fetchModelsError = MutableStateFlow<String?>(null)
    val fetchModelsError: StateFlow<String?> = _fetchModelsError.asStateFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observePreferences(),
        repository.observeServers(),
        repository.observeChannels(),
    ) { prefs, servers, channels ->
        SettingsUiState(preferences = prefs, servers = servers, channels = channels)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(),
    )

    fun observeServerLogs(serverId: String): Flow<ImmutableList<String>> =
        repository.observeServerLogs(serverId)

    fun setThemeMode(mode: ThemeMode) {
        update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        update { it.copy(dynamicColorEnabled = enabled) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        update { it.copy(accentPreset = preset) }
    }

    fun setMessageLayoutMode(mode: MessageLayoutMode) {
        update { it.copy(messageLayoutMode = mode) }
    }

    fun setMediaPrivacyPolicy(policy: MediaPrivacyPolicy) {
        update { it.copy(mediaPrivacyPolicy = policy) }
    }

    fun setKeepAlivePolicy(policy: KeepAlivePolicy) {
        update { it.copy(keepAlivePolicy = policy) }
    }

    fun setReduceMotion(enabled: Boolean) {
        update { it.copy(reduceMotionOverride = enabled) }
    }

    fun setZalgoFilter(enabled: Boolean) {
        update { it.copy(zalgoFilterEnabled = enabled) }
    }

    fun setPanguOnSend(enabled: Boolean) {
        update { it.copy(panguOnSendEnabled = enabled) }
    }

    fun setHideKeyboardOnScroll(enabled: Boolean) {
        update { it.copy(hideKeyboardOnScroll = enabled) }
    }

    fun setConfirmBeforeOpenLink(enabled: Boolean) {
        update { it.copy(confirmBeforeOpenLink = enabled) }
    }

    fun setConfirmBeforeSendCommand(enabled: Boolean) {
        update { it.copy(confirmBeforeSendCommand = enabled) }
    }

    fun setComposerHintUseChannelName(enabled: Boolean) {
        update { it.copy(composerHintUseChannelName = enabled) }
    }

    fun setRememberClickedReplies(enabled: Boolean) {
        update { it.copy(rememberClickedReplies = enabled) }
    }

    fun setHarmonizeNickColors(enabled: Boolean) {
        update { it.copy(harmonizeNickColors = enabled) }
    }

    fun setDnsResolverMode(mode: DnsResolverMode) {
        hostAddressResolver.clearCache()
        update { it.copy(dnsResolverMode = mode) }
    }

    fun setCustomDohUrls(urls: String) {
        hostAddressResolver.clearCache()
        update { it.copy(customDohUrls = urls.trim()) }
    }

    fun setPreferIpv6(enabled: Boolean) {
        hostAddressResolver.clearCache()
        update { it.copy(preferIpv6 = enabled) }
    }

    fun clearAllLocalNameOverrides() {
        update { it.copy(localNameOverrides = LocalNameOverrides()) }
    }

    fun updateMessageFilters(transform: (MessageFilterPreferences) -> MessageFilterPreferences) {
        update { prefs -> prefs.copy(messageFilters = transform(prefs.messageFilters)) }
    }

    fun addSharedFilter(pattern: String, caseInsensitive: Boolean): Boolean {
        val clean = pattern.trim()
        if (MessageFilterEngine.validateRegex(clean) != null) return false
        updateMessageFilters { filters ->
            filters.copy(
                sharedRules = listOf(
                    RegexFilterRule(pattern = clean, caseInsensitive = caseInsensitive, enabled = true),
                ) + filters.sharedRules,
            )
        }
        return true
    }

    fun updateSharedFilter(ruleId: String, pattern: String, caseInsensitive: Boolean): Boolean {
        val clean = pattern.trim()
        if (MessageFilterEngine.validateRegex(clean) != null) return false
        updateMessageFilters { filters ->
            filters.copy(
                sharedRules = filters.sharedRules.map { rule ->
                    if (rule.id == ruleId) rule.copy(pattern = clean, caseInsensitive = caseInsensitive) else rule
                },
            )
        }
        return true
    }

    fun toggleSharedFilter(ruleId: String, enabled: Boolean) {
        updateMessageFilters { filters ->
            filters.copy(
                sharedRules = filters.sharedRules.map { rule ->
                    if (rule.id == ruleId) rule.copy(enabled = enabled) else rule
                },
            )
        }
    }

    fun removeSharedFilter(ruleId: String) {
        updateMessageFilters { filters ->
            filters.copy(sharedRules = filters.sharedRules.filterNot { it.id == ruleId })
        }
    }

    fun addChannelFilter(channelId: String, pattern: String, caseInsensitive: Boolean): Boolean {
        val clean = pattern.trim()
        if (MessageFilterEngine.validateRegex(clean) != null) return false
        updateMessageFilters { filters ->
            val newRule = RegexFilterRule(pattern = clean, caseInsensitive = caseInsensitive, enabled = true)
            val existing = filters.channelRules.firstOrNull { it.channelId == channelId }
            val next = if (existing != null) {
                filters.channelRules.map { entry ->
                    if (entry.channelId == channelId) entry.copy(rules = listOf(newRule) + entry.rules) else entry
                }
            } else {
                filters.channelRules + ChannelRegexFilters(channelId = channelId, rules = listOf(newRule))
            }
            filters.copy(channelRules = next)
        }
        return true
    }

    fun toggleChannelFilter(channelId: String, ruleId: String, enabled: Boolean) {
        updateMessageFilters { filters ->
            filters.copy(
                channelRules = filters.channelRules.map { entry ->
                    if (entry.channelId == channelId) {
                        entry.copy(
                            rules = entry.rules.map { r -> if (r.id == ruleId) r.copy(enabled = enabled) else r },
                        )
                    } else {
                        entry
                    }
                },
            )
        }
    }

    fun removeChannelFilter(channelId: String, ruleId: String) {
        updateMessageFilters { filters ->
            filters.copy(
                channelRules = filters.channelRules
                    .map { entry ->
                        if (entry.channelId == channelId) {
                            entry.copy(rules = entry.rules.filterNot { it.id == ruleId })
                        } else {
                            entry
                        }
                    }
                    .filter { it.rules.isNotEmpty() },
            )
        }
    }

    fun toggleChannelExcludeShared(channelId: String, excluded: Boolean) {
        updateMessageFilters { filters ->
            val next = if (excluded) {
                filters.excludedChannelIds + channelId
            } else {
                filters.excludedChannelIds - channelId
            }
            filters.copy(excludedChannelIds = next)
        }
    }

    fun addShadowBanNick(nick: String) {
        val clean = nick.trim().lowercase()
        if (clean.isEmpty()) return
        updateMessageFilters { filters ->
            filters.copy(shadowBannedNicks = filters.shadowBannedNicks + clean)
        }
    }

    fun removeShadowBanNick(nick: String) {
        updateMessageFilters { filters ->
            filters.copy(
                shadowBannedNicks = filters.shadowBannedNicks.filterNot { it.equals(nick, ignoreCase = true) }.toSet(),
            )
        }
    }

    fun clearAllFilters() {
        update { prefs ->
            prefs.copy(
                messageFilters = MessageFilterPreferences(enabled = prefs.messageFilters.enabled),
            )
        }
    }

    fun importFiltersJson(raw: String): Result<Int> {
        val parsed = MessageFilterPreferences.importJson(raw)
        return parsed.map { imported ->
            update { prefs -> prefs.copy(messageFilters = imported) }
            imported.activeRuleCount()
        }
    }

    fun setDefaultNickname(nick: String) {
        val clean = nick.trim().replace(" ", "")
        if (clean.isNotBlank()) {
            update { it.copy(defaultNickname = clean) }
        }
    }

    fun saveAndConnectServer(config: IrcServerConfig) {
        viewModelScope.launch { repository.addAndConnectServer(config) }
    }

    fun connectServer(serverId: String) {
        viewModelScope.launch { repository.connectServer(serverId) }
    }

    fun disconnectServer(serverId: String) {
        viewModelScope.launch { repository.disconnectServer(serverId) }
    }

    fun deleteServer(serverId: String) {
        viewModelScope.launch { repository.deleteServer(serverId) }
    }

    fun moveServerUp(serverId: String) {
        viewModelScope.launch { repository.moveServer(serverId, direction = -1) }
    }

    fun moveServerDown(serverId: String) {
        viewModelScope.launch { repository.moveServer(serverId, direction = 1) }
    }

    fun updateTranslation(transform: (TranslationPreferences) -> TranslationPreferences) {
        translationEngine.clearCache()
        update { prefs -> prefs.copy(translation = transform(prefs.translation)) }
    }

    fun applyLlmPreset(preset: LlmPreset) {
        updateTranslation { t -> t.copy(llmPreset = preset) }
    }

    fun fetchLlmModels() {
        if (_isFetchingModels.value) return
        val prefs = uiState.value.preferences.translation
        viewModelScope.launch {
            _isFetchingModels.value = true
            _fetchModelsError.value = null
            translationEngine.fetchLlmModels(
                preset = prefs.llmPreset,
                baseUrl = prefs.effectiveLlmBaseUrl(),
                apiKeyRaw = prefs.savedLlmApiKeys(),
            ).onSuccess { models ->
                _fetchedLlmModels.value = models
            }.onFailure { err ->
                _fetchModelsError.value = err.message ?: "Failed to fetch models"
            }
            _isFetchingModels.value = false
        }
    }

    fun clearFetchedModels() {
        _fetchedLlmModels.value = emptyList()
        _fetchModelsError.value = null
    }

    fun testLlmTranslation() {
        if (_isTestingLlm.value) return
        val prefs = uiState.value.preferences.translation
        viewModelScope.launch {
            _isTestingLlm.value = true
            _llmTestResult.value = null
            _llmTestResult.value = translationEngine.testLlmConnection(prefs)
            _isTestingLlm.value = false
        }
    }

    fun clearLlmTestResult() {
        _llmTestResult.value = null
    }

    fun clearTranslationCache() {
        translationEngine.clearCache()
        viewModelScope.launch {
            repository.clearAllMessageTranslations()
        }
    }

    private fun update(transform: (AppPreferences) -> AppPreferences) {
        viewModelScope.launch { repository.updatePreferences(transform) }
    }
}
