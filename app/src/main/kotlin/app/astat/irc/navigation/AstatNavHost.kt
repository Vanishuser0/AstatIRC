package app.astat.irc.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.feature.chat.ChatRoute
import app.astat.irc.feature.home.HomeRoute
import app.astat.irc.feature.settings.SettingsContent
import app.astat.irc.feature.settings.TranslatorSettingsRoute
import kotlinx.serialization.Serializable

@Serializable
data object HomeRouteDestination

@Serializable
data class ChatRouteDestination(val channelId: String)

@Serializable
data object TranslatorSettingsDestination

@Composable
fun AstatNavHost(
    pendingChannelId: String? = null,
    onConsumedChannelId: () -> Unit = {},
    pendingPrefillServer: IrcServerConfig? = null,
    onConsumedPrefill: () -> Unit = {},
) {
    val navController = rememberNavController()
    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(pendingChannelId) {
        val targetId = pendingChannelId ?: return@LaunchedEffect
        navController.navigate(ChatRouteDestination(targetId)) {
            launchSingleTop = true
        }
        onConsumedChannelId()
    }

    val enterSlideSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = if (reduceMotion) 0 else 240,
        easing = AstatMotion.EaseOut,
    )
    val exitSlideSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = if (reduceMotion) 0 else 200,
        easing = AstatMotion.EaseOut,
    )
    val fadeSpec = tween<Float>(
        durationMillis = if (reduceMotion) 0 else 180,
        easing = AstatMotion.EaseOut,
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        NavHost(
            navController = navController,
            startDestination = HomeRouteDestination,
            enterTransition = {
                if (reduceMotion) {
                    EnterTransition.None
                } else {
                    slideInHorizontally(enterSlideSpec) { fullWidth -> fullWidth } +
                        fadeIn(tween(160, easing = AstatMotion.EaseOut))
                }
            },
            exitTransition = {
                if (reduceMotion) {
                    ExitTransition.None
                } else {
                    slideOutHorizontally(enterSlideSpec) { fullWidth -> -(fullWidth * 0.20f).toInt() } +
                        fadeOut(fadeSpec, targetAlpha = 0.65f)
                }
            },
            popEnterTransition = {
                if (reduceMotion) {
                    EnterTransition.None
                } else {
                    slideInHorizontally(exitSlideSpec) { fullWidth -> -(fullWidth * 0.20f).toInt() } +
                        fadeIn(fadeSpec, initialAlpha = 0.65f)
                }
            },
            popExitTransition = {
                if (reduceMotion) {
                    ExitTransition.None
                } else {
                    slideOutHorizontally(exitSlideSpec) { fullWidth -> fullWidth } +
                        fadeOut(tween(160, easing = AstatMotion.EaseOut))
                }
            },
        ) {
            composable<HomeRouteDestination> {
                HomeRoute(
                    onOpenChannel = { channelId ->
                        navController.navigate(ChatRouteDestination(channelId)) {
                            launchSingleTop = true
                        }
                    },
                    settingsTabContent = { padding ->
                        SettingsContent(
                            contentPadding = padding,
                            onOpenTranslatorSettings = {
                                navController.navigate(TranslatorSettingsDestination) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    },
                    prefillServer = pendingPrefillServer,
                    onConsumedPrefill = onConsumedPrefill,
                )
            }

            composable<ChatRouteDestination> {
                ChatRoute(
                    onBack = { navController.popBackStack() },
                    onNavigateToChannel = { nextChannelId ->
                        navController.navigate(ChatRouteDestination(nextChannelId)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenTranslatorSettings = {
                        navController.navigate(TranslatorSettingsDestination) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable<TranslatorSettingsDestination> {
                TranslatorSettingsRoute(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
