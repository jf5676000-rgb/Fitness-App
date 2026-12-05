package io.pulsefit.app.navigation

import kotlinx.serialization.Serializable

/**
 * Typed navigation graph (Navigation Compose 2.8 + Kotlin serialization).
 *
 * Structure: one root per bottom-bar tab, and secondary destinations declared as
 * children so the predictive back gesture and the system back button always land
 * on the correct parent. Only the four roots show [io.pulsefit.designsystem.components.BottomNavBar].
 */
sealed interface PfDestination

// ------------------------------------------------------------------ roots
@Serializable
data object ActivityRoute : PfDestination

@Serializable
data object SummaryRoute : PfDestination

@Serializable
data object SessionsRoute : PfDestination

@Serializable
data object SettingsRoute : PfDestination

// -------------------------------------------------------------- secondary
@Serializable
data object DetailsRoute : PfDestination

@Serializable
data object HeartRateRoute : PfDestination

@Serializable
data object SleepRoute : PfDestination

@Serializable
data object GoalsRoute : PfDestination

@Serializable
data object AchievementsRoute : PfDestination

@Serializable
data object NotificationsRoute : PfDestination

@Serializable
data object RunTrackingRoute : PfDestination

@Serializable
data class SessionDetailRoute(val sessionId: String) : PfDestination

@Serializable
data class RouteMapRoute(val sessionId: String) : PfDestination

// ------------------------------------------------------------------ flow
@Serializable
data object OnboardingRoute : PfDestination

@Serializable
data object AuthRoute : PfDestination

/** Maps a destination to the root tab whose bar stays visible, if any. */
fun PfDestination.rootTab(): RootTabId? = when (this) {
    ActivityRoute -> RootTabId.Activity
    SummaryRoute -> RootTabId.Summary
    SessionsRoute -> RootTabId.Sessions
    SettingsRoute -> RootTabId.Settings
    else -> null
}

enum class RootTabId { Activity, Summary, Sessions, Settings }
