package app.relay.irc.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.relay.irc.core.designsystem.motion.LocalReduceMotion
import app.relay.irc.core.designsystem.motion.RelayMotion
import app.relay.irc.feature.chat.ChatRoute
import app.relay.irc.feature.home.HomeRoute
import app.relay.irc.feature.settings.SettingsContent
import kotlinx.serialization.Serializable

@Serializable
data object HomeRouteDestination

@Serializable
data class ChatRouteDestination(val channelId: String)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RelayNavHost() {
    val navController = rememberNavController()
    val reduceMotion = LocalReduceMotion.current

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = HomeRouteDestination,
            enterTransition = {
                fadeIn(RelayMotion.effectsSpring(reduceMotion)) +
                    slideInHorizontally(RelayMotion.spatialSpring(reduceMotion)) { it / 6 }
            },
            exitTransition = {
                fadeOut(RelayMotion.effectsSpring(reduceMotion)) +
                    slideOutHorizontally(RelayMotion.spatialSpring(reduceMotion)) { -it / 10 }
            },
            popEnterTransition = {
                fadeIn(RelayMotion.effectsSpring(reduceMotion)) +
                    slideInHorizontally(RelayMotion.spatialSpring(reduceMotion)) { -it / 10 }
            },
            popExitTransition = {
                fadeOut(RelayMotion.effectsSpring(reduceMotion)) +
                    slideOutHorizontally(RelayMotion.spatialSpring(reduceMotion)) { it / 6 }
            },
        ) {
            composable<HomeRouteDestination> {
                HomeRoute(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                    onOpenChannel = { channelId ->
                        navController.navigate(ChatRouteDestination(channelId)) {
                            launchSingleTop = true
                        }
                    },
                    settingsTabContent = { padding ->
                        SettingsContent(contentPadding = padding)
                    },
                )
            }

            composable<ChatRouteDestination> {
                ChatRoute(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                    onBack = { navController.popBackStack() },
                    onNavigateToChannel = { nextChannelId ->
                        navController.navigate(ChatRouteDestination(nextChannelId)) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
    }
}
