package io.pulsefit.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.pulsefit.designsystem.R
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Root destinations shown in the single bottom bar, in product order.
 * Labels are resource ids so they stay translated and never truncated: French
 * "Accueil" is fully readable at 12sp (the mock had it clipped).
 */
enum class RootTab(val labelRes: Int, val icon: ImageVector) {
    Activity(R.string.nav_home, PfIcons.Home),
    Summary(R.string.nav_summary, PfIcons.Stats),
    Sessions(R.string.nav_sessions, PfIcons.Sessions),
    Settings(R.string.nav_settings, PfIcons.Settings),
}

/**
 * One bottom bar, identical on all four root screens, 64dp tall plus the
 * navigation bar inset. It never overlaps content: root screens reserve
 * [barHeight] + inset at the end of their scrollable area, and the bar is a real
 * layout sibling of the content column, not an overlay.
 */
@Composable
fun BottomNavBar(
    selected: RootTab,
    onSelect: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PfColors.Surface)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(PfColors.Outline))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RootTab.entries.forEach { tab ->
                val active = tab == selected
                val tint by animateColorAsState(
                    targetValue = if (active) PfColors.Accent else PfColors.TextSecondary,
                    animationSpec = tween(PfThemeTokens.motion.short),
                    label = "tabTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                        .semantics {
                            stateDescription = if (active) "Onglet actif" else "Onglet inactif"
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(tab.labelRes),
                        style = PfType.caption,
                        color = tint,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Height reserved by root screens below their content. */
val BottomBarContentHeight = 65.dp
