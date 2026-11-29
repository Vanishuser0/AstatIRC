package app.astat.irc

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.astat.irc.core.data.repository.AstatRepository
import app.astat.irc.core.data.service.ChatNotificationHelper
import app.astat.irc.core.designsystem.theme.AstatTheme
import app.astat.irc.core.model.AppPreferences
import app.astat.irc.core.model.ChannelSummary
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.core.model.ThemeMode
import app.astat.irc.navigation.AstatNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toImmutableList
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var repository: AstatRepository

    private var pendingChannelId by mutableStateOf<String?>(null)
    private var pendingPrefillServer by mutableStateOf<IrcServerConfig?>(null)
    private var latestDefaultNick: String = "AstatUser"

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchIntent(intent)

        setContent {
            val preferences by repository.observePreferences()
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            latestDefaultNick = preferences.defaultNickname

            val isDark = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            AstatTheme(preferences = preferences) {
                AstatNavHost(
                    pendingChannelId = pendingChannelId,
                    onConsumedChannelId = { pendingChannelId = null },
                    pendingPrefillServer = pendingPrefillServer,
                    onConsumedPrefill = { pendingPrefillServer = null },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        repository.setAppForeground(true)
    }

    override fun onStop() {
        repository.setAppForeground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val channelId = intent.getStringExtra(ChatNotificationHelper.EXTRA_CHANNEL_ID)
        if (!channelId.isNullOrBlank()) {
            pendingChannelId = channelId
            intent.removeExtra(ChatNotificationHelper.EXTRA_CHANNEL_ID)
        }
        if (intent.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                parseIrcUri(uri, latestDefaultNick)?.let { cfg ->
                    pendingPrefillServer = cfg
                }
                intent.data = null
            }
        }
    }

    private fun parseIrcUri(uri: Uri, defaultNick: String): IrcServerConfig? {
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "irc" && scheme != "ircs") return null
        val host = uri.host?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val useTls = scheme == "ircs" || uri.port == 6697
        val port = uri.port.takeIf { it in 1..65535 } ?: if (useTls) 6697 else 6667
        val rawPath = uri.encodedPath?.trim('/')?.let(Uri::decode).orEmpty()
        val channels = rawPath.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ChannelSummary.normalizeChannelName(it) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .toImmutableList()
        return IrcServerConfig(
            id = UUID.randomUUID().toString(),
            name = host,
            host = host,
            port = port,
            useTls = useTls,
            nickname = defaultNick,
            username = defaultNick.lowercase(),
            realname = "AstatIRC User",
            autoJoinChannels = channels,
            createdAtEpochMs = System.currentTimeMillis(),
        )
    }
}
