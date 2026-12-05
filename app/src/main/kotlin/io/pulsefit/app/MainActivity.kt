package io.pulsefit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint
import io.pulsefit.app.navigation.ActivityRoute
import io.pulsefit.app.navigation.PfDestination
import io.pulsefit.app.navigation.PfNavHost
import io.pulsefit.app.navigation.SettingsRoute
import io.pulsefit.app.navigation.SessionsRoute
import io.pulsefit.app.navigation.SummaryRoute
import io.pulsefit.app.navigation.rootTab
import io.pulsefit.designsystem.components.BottomNavBar
import io.pulsefit.designsystem.components.RootTab
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfTheme

/**
 * Single activity, edge to edge.
 *
 * Insets contract:
 *  - the status bar inset is applied once, at the top of the content column;
 *  - the navigation bar inset is consumed by [BottomNavBar] itself, so no screen
 *    has to guess it;
 *  - root screens receive content padding (top + bottom) for their lists, which is
 *    what keeps the bar visually detached from the last row — the mock's overlap
 *    bug cannot happen here because the bar is a layout sibling, not an overlay.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            PfTheme {
                PfApp()
            }
        }
    }
}

@Composable
private fun PfApp() {
    var selectedRoot by rememberSaveable { mutableStateOf(RootTab.Activity) }

    Scaffold(
        containerColor = PfColors.Background,
        // Insets are handled per surface so that secondary (full screen) screens can
        // use their own top bar padding without double counting.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            BottomNavBar(selected = selectedRoot, onSelect = { selectedRoot = it })
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .background(PfColors.Background)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            PfNavHost(
                startOnboarding = false,
                rootContentPadding = {
                    PaddingValues(
                        top = 20.dp,
                        bottom = 24.dp,
                    )
                },
                onRootTabChange = { tab ->
                    selectedRoot = tab
                },
            )
        }
    }
}

/** Kept for clarity: the four root tabs map 1:1 to the navigation destinations. */
internal fun PfDestination.isRoot(): Boolean = rootTab() != null

@Suppress("unused")
private val rootDestinations = listOf(ActivityRoute, SummaryRoute, SessionsRoute, SettingsRoute)
