package app.astat.irc.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.astat.irc.R
import app.astat.irc.core.designsystem.motion.AstatMotion
import app.astat.irc.core.designsystem.motion.LocalReduceMotion
import app.astat.irc.core.designsystem.theme.LocalAstatColors
import app.astat.irc.core.designsystem.theme.LocalAstatWindowMetrics
import app.astat.irc.core.designsystem.theme.ProvideAstatPaneMetrics
import app.astat.irc.core.model.IrcServerConfig
import app.astat.irc.feature.chat.ChatRoute
import app.astat.irc.feature.home.HomeRoute
import app.astat.irc.feature.settings.MessageFiltersRoute
import app.astat.irc.feature.settings.SettingsContent
import app.astat.irc.feature.settings.TranslatorSettingsRoute
import kotlinx.serialization.Serializable

@Serializable
data object HomeRouteDestination

@Serializable
data object EmptyDetailDestination

@Serializable
data class ChatRouteDestination(val channelId: String)

@Serializable
data class TranslatorSettingsDestination(val highlightKey: String? = null)

@Serializable
data class MessageFiltersDestination(val highlightKey: String? = null)

@Composable
fun AstatNavHost(
    pendingChannelId: String? = null,
    onConsumedChannelId: () -> Unit = {},
    pendingPrefillServer: IrcServerConfig? = null,
    onConsumedPrefill: () -> Unit = {},
) {
    val navController = rememberNavController()
    val detailNavController = rememberNavController()
    val reduceMotion = LocalReduceMotion.current
    val windowMetrics = LocalAstatWindowMetrics.current
    val astatColors = LocalAstatColors.current

    var activeSplitChannelId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingChannelId, windowMetrics.useDualPane) {
        val targetId = pendingChannelId ?: return@LaunchedEffect
        activeSplitChannelId = targetId
        if (windowMetrics.useDualPane) {
            detailNavController.navigate(ChatRouteDestination(targetId)) {
                popUpTo(EmptyDetailDestination) { inclusive = false }
                launchSingleTop = true
            }
        } else {
            navController.navigate(ChatRouteDestination(targetId)) {
                launchSingleTop = true
            }
        }
        onConsumedChannelId()
    }

    LaunchedEffect(windowMetrics.useDualPane) {
        if (windowMetrics.useDualPane) {
            val targetId = activeSplitChannelId
            if (targetId != null) {
                detailNavController.navigate(ChatRouteDestination(targetId)) {
                    popUpTo(EmptyDetailDestination) { inclusive = false }
                    launchSingleTop = true
                }
            } else {
                detailNavController.popBackStack(EmptyDetailDestination, inclusive = false)
            }
        } else if (activeSplitChannelId != null) {
            val currentRoute = navController.currentDestination?.route.orEmpty()
            if (!currentRoute.contains("ChatRouteDestination")) {
                navController.navigate(ChatRouteDestination(activeSplitChannelId!!)) {
                    launchSingleTop = true
                }
            }
        }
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
        if (windowMetrics.useDualPane) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val totalWidthDp = maxWidth.value.toInt().coerceAtLeast(840)
                val totalHeightDp = maxHeight.value.toInt().coerceAtLeast(440)
                val masterWidthDp = windowMetrics.dualPaneMasterWidthDp
                val detailWidthDp = (totalWidthDp - masterWidthDp).coerceAtLeast(360)

                val openSplitChannel: (String) -> Unit = { channelId ->
                    activeSplitChannelId = channelId
                    detailNavController.navigate(ChatRouteDestination(channelId)) {
                        popUpTo(EmptyDetailDestination) { inclusive = false }
                        launchSingleTop = true
                    }
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .width(masterWidthDp.dp)
                            .fillMaxHeight(),
                    ) {
                        ProvideAstatPaneMetrics(
                            paneWidthDp = masterWidthDp,
                            paneHeightDp = totalHeightDp,
                        ) {
                            HomeRoute(
                                onOpenChannel = openSplitChannel,
                                settingsTabContent = { padding ->
                                    SettingsContent(
                                        contentPadding = padding,
                                        onOpenTranslatorSettings = { key ->
                                            detailNavController.navigate(TranslatorSettingsDestination(key)) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onOpenMessageFilters = { key ->
                                            detailNavController.navigate(MessageFiltersDestination(key)) {
                                                launchSingleTop = true
                                            }
                                        },
                                    )
                                },
                                selectedChannelId = activeSplitChannelId,
                                prefillServer = pendingPrefillServer,
                                onConsumedPrefill = onConsumedPrefill,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .fillMaxHeight()
                            .background(astatColors.subtleDivider),
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        ProvideAstatPaneMetrics(
                            paneWidthDp = detailWidthDp,
                            paneHeightDp = totalHeightDp,
                        ) {
                            NavHost(
                                navController = detailNavController,
                                startDestination = EmptyDetailDestination,
                                enterTransition = {
                                    if (reduceMotion) EnterTransition.None else fadeIn(fadeSpec)
                                },
                                exitTransition = {
                                    if (reduceMotion) ExitTransition.None else fadeOut(fadeSpec)
                                },
                            ) {
                                composable<EmptyDetailDestination> {
                                    SplitDetailEmptyPane()
                                }

                                composable<ChatRouteDestination> {
                                    ChatRoute(
                                        onBack = {
                                            activeSplitChannelId = null
                                            detailNavController.popBackStack(EmptyDetailDestination, inclusive = false)
                                        },
                                        onNavigateToChannel = openSplitChannel,
                                        onOpenTranslatorSettings = {
                                            detailNavController.navigate(TranslatorSettingsDestination()) {
                                                launchSingleTop = true
                                            }
                                        },
                                        showBackButton = false,
                                    )
                                }

                                composable<TranslatorSettingsDestination> { entry ->
                                    val route = entry.toRoute<TranslatorSettingsDestination>()
                                    TranslatorSettingsRoute(
                                        onBack = { detailNavController.popBackStack() },
                                        highlightKey = route.highlightKey,
                                    )
                                }

                                composable<MessageFiltersDestination> { entry ->
                                    val route = entry.toRoute<MessageFiltersDestination>()
                                    MessageFiltersRoute(
                                        onBack = { detailNavController.popBackStack() },
                                        highlightKey = route.highlightKey,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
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
                            activeSplitChannelId = channelId
                            navController.navigate(ChatRouteDestination(channelId)) {
                                launchSingleTop = true
                            }
                        },
                        settingsTabContent = { padding ->
                            SettingsContent(
                                contentPadding = padding,
                                onOpenTranslatorSettings = { key ->
                                    navController.navigate(TranslatorSettingsDestination(key)) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenMessageFilters = { key ->
                                    navController.navigate(MessageFiltersDestination(key)) {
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
                        onBack = {
                            activeSplitChannelId = null
                            navController.popBackStack()
                        },
                        onNavigateToChannel = { nextChannelId ->
                            activeSplitChannelId = nextChannelId
                            navController.navigate(ChatRouteDestination(nextChannelId)) {
                                launchSingleTop = true
                            }
                        },
                        onOpenTranslatorSettings = {
                            navController.navigate(TranslatorSettingsDestination()) {
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable<TranslatorSettingsDestination> { entry ->
                    val route = entry.toRoute<TranslatorSettingsDestination>()
                    TranslatorSettingsRoute(
                        onBack = { navController.popBackStack() },
                        highlightKey = route.highlightKey,
                    )
                }

                composable<MessageFiltersDestination> { entry ->
                    val route = entry.toRoute<MessageFiltersDestination>()
                    MessageFiltersRoute(
                        onBack = { navController.popBackStack() },
                        highlightKey = route.highlightKey,
                    )
                }
            }
        }
    }
}

@Composable
private fun SplitDetailEmptyPane() {
    val astatColors = LocalAstatColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(astatColors.canvasSurface)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, astatColors.bubbleBorder),
            modifier = Modifier.widthIn(max = 380.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.split_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.split_empty_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
