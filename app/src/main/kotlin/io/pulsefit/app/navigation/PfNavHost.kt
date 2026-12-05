package io.pulsefit.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideIntoContainer
import androidx.compose.animation.slideOutOfContainer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.pulsefit.designsystem.components.RootTab
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.feature.home.ActivityScreen
import io.pulsefit.feature.onboarding.OnboardingScreen
import io.pulsefit.feature.profile.AuthScreen
import io.pulsefit.feature.profile.NotificationsScreen
import io.pulsefit.feature.profile.SettingsScreen
import io.pulsefit.feature.sessions.RouteScreen
import io.pulsefit.feature.sessions.RunTrackingScreen
import io.pulsefit.feature.sessions.SessionDetailScreen
import io.pulsefit.feature.sessions.SessionsScreen
import io.pulsefit.feature.stats.AchievementsScreen
import io.pulsefit.feature.stats.DetailsScreen
import io.pulsefit.feature.stats.GoalsScreen
import io.pulsefit.feature.stats.HeartRateScreen
import io.pulsefit.feature.stats.SleepScreen
import io.pulsefit.feature.stats.SummaryScreen

/**
 * One NavHost for the whole app.
 *
 * Root destinations render inside the scaffold (bottom bar visible, content padded
 * by [rootContentPadding]); secondary destinations render full screen with only a
 * 48×48 back arrow. Transitions are short (250 ms) and directional, so predictive
 * back previews the correct parent screen.
 */
@Composable
fun PfNavHost(
    startOnboarding: Boolean,
    rootContentPadding: (PfDestination) -> PaddingValues,
    onRootTabChange: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val duration = PfThemeTokens.motion.long
    val backStackEntry by navController.currentBackStackEntryAsState()

    // Keep the single source of truth for the active tab in one place: the bar
    // reflects the current root destination, not a separate piece of state.
    LaunchedEffect(backStackEntry?.destination?.route) {
        val route = backStackEntry?.destination?.route ?: return@LaunchedEffect
        val tab = when {
            route.startsWith(ActivityRoute::class.qualifiedName.orEmpty()) -> RootTab.Activity
            route.startsWith(SummaryRoute::class.qualifiedName.orEmpty()) -> RootTab.Summary
            route.startsWith(SessionsRoute::class.qualifiedName.orEmpty()) -> RootTab.Sessions
            route.startsWith(SettingsRoute::class.qualifiedName.orEmpty()) -> RootTab.Settings
            else -> null
        }
        if (tab != null) onRootTabChange(tab)
    }

    NavHost(
        navController = navController,
        startDestination = if (startOnboarding) OnboardingRoute else ActivityRoute,
        modifier = modifier,
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(duration)) +
                fadeIn(tween(duration))
        },
        exitTransition = { fadeOut(tween(duration)) },
        popEnterTransition = { fadeIn(tween(duration)) },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(duration)) +
                fadeOut(tween(duration))
        },
    ) {
        composable<OnboardingRoute> {
            OnboardingScreen(
                onHealthConnectRequested = { },
                onFinished = {
                    navController.navigate(ActivityRoute) {
                        popUpTo(OnboardingRoute) { inclusive = true }
                    }
                },
            )
        }
        composable<ActivityRoute> {
            ActivityScreen(
                onStartSession = { navController.navigate(RunTrackingRoute) },
                onOpenSession = { id -> navController.navigate(SessionDetailRoute(id)) },
                contentPadding = rootContentPadding(ActivityRoute),
            )
        }
        composable<SummaryRoute> {
            SummaryScreen(
                onOpenDetails = { navController.navigate(DetailsRoute) },
                onOpenHeartRate = { navController.navigate(HeartRateRoute) },
                onOpenSleep = { navController.navigate(SleepRoute) },
                onOpenGoals = { navController.navigate(GoalsRoute) },
                onOpenAchievements = { navController.navigate(AchievementsRoute) },
                contentPadding = rootContentPadding(SummaryRoute),
            )
        }
        composable<SessionsRoute> {
            SessionsScreen(
                onOpenSession = { id -> navController.navigate(SessionDetailRoute(id)) },
                onStartSession = { navController.navigate(RunTrackingRoute) },
                contentPadding = rootContentPadding(SessionsRoute),
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onOpenNotifications = { navController.navigate(NotificationsRoute) },
                onOpenAccount = { navController.navigate(AuthRoute) },
                onSignedOut = {
                    navController.navigate(AuthRoute) {
                        popUpTo(SettingsRoute)
                    }
                },
                onAccountDeleted = {
                    navController.navigate(OnboardingRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                contentPadding = rootContentPadding(SettingsRoute),
            )
        }
        composable<DetailsRoute> { DetailsScreen(onBack = { navController.popBackStack() }) }
        composable<HeartRateRoute> { HeartRateScreen(onBack = { navController.popBackStack() }) }
        composable<SleepRoute> { SleepScreen(onBack = { navController.popBackStack() }) }
        composable<GoalsRoute> { GoalsScreen(onBack = { navController.popBackStack() }) }
        composable<AchievementsRoute> { AchievementsScreen(onBack = { navController.popBackStack() }) }
        composable<NotificationsRoute> {
            NotificationsScreen(
                onBack = { navController.popBackStack() },
                onRequestNotificationPermission = { },
            )
        }
        composable<RunTrackingRoute> {
            RunTrackingScreen(
                onBack = { navController.popBackStack() },
                onFinished = { id ->
                    navController.navigate(SessionDetailRoute(id)) {
                        popUpTo(ActivityRoute)
                    }
                },
            )
        }
        composable<SessionDetailRoute> {
            // The view model reads `sessionId` from the SavedStateHandle provided by
            // the typed route, so the screen stays argument-free and previewable.
            SessionDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenRoute = { sessionId -> navController.navigate(RouteMapRoute(sessionId)) },
            )
        }
        composable<RouteMapRoute> {
            RouteScreen(onBack = { navController.popBackStack() })
        }
        composable<AuthRoute> {
            AuthScreen(
                onBack = { navController.popBackStack() },
                onAuthenticated = { navController.popBackStack() },
                contentPadding = WindowInsets.safeDrawing
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    .asPaddingValues(),
            )
        }
    }
}
