package app.astat.irc.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.model.AccentPreset
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.KeepAlivePolicy
import app.astat.irc.core.model.MediaPrivacyPolicy
import app.astat.irc.core.model.MessageLayoutMode
import app.astat.irc.core.model.ServerStateSummary
import app.astat.irc.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
) : ViewModel() {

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

    private fun update(transform: (AppPreferences) -> AppPreferences) {
        viewModelScope.launch { repository.updatePreferences(transform) }
    }
}
