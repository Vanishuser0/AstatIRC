package app.astat.irc.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.data.translate.TranslationEngine
import app.astat.irc.core.model.AccentPreset
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.LlmPreset
import app.astat.irc.core.model.LlmTestResult
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MessageLayoutMode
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
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: AstatRepository,
    private val translationEngine: TranslationEngine,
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
    ) { prefs, servers ->
        SettingsUiState(preferences = prefs, servers = servers)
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
