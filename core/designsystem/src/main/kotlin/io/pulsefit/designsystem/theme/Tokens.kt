package io.pulsefit.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

/**
 * PulseFit design tokens.
 *
 * Single source of truth for colour, typography, spacing, radius and elevation.
 * The very same values are published in `design/tokens.json`, which is what the
 * Figma library is generated from (see `scripts/check-token-parity.mjs`), so the
 * Compose theme and the design file cannot drift apart.
 */
object PfColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111111)
    val SurfaceElevated = Color(0xFF171717)
    val Outline = Color(0xFF2A2A2A)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA8A8A8)
    val TextDisabled = Color(0xFF6B6B6B)

    val Accent = Color(0xFFFF5A1F)
    val AccentPressed = Color(0xFFE04A12)
    val AccentDisabled = Color(0xFF4A2415)
    val OnAccent = Color(0xFF0A0A0A)

    val Success = Color(0xFF2ECC71)
    val Warning = Color(0xFFFFB020)
    val Danger = Color(0xFFFF3B30)

    // Tints used for surfaces derived from accents (quiet, never decorative).
    val AccentSurface = Color(0x1FFF5A1F)
    val DangerSurface = Color(0x1FFF3B30)
    val SuccessSurface = Color(0x1F2ECC71)
    val WarningSurface = Color(0x1FFFB020)

    /** Sleep phases: oranges + greys only (no purple anywhere in the product). */
    val SleepAwake = Color(0xFF6B6B6B)
    val SleepRem = Color(0xFFFFB020)
    val SleepLight = Color(0xFFFF8A50)
    val SleepDeep = Color(0xFFFF5A1F)

    /** Heart-rate zones, quiet → hot. */
    val ZoneRest = Color(0xFF4A4A4A)
    val ZoneLight = Color(0xFF8A4A31)
    val ZoneCardio = Color(0xFFC2552A)
    val ZoneIntense = Color(0xFFFF5A1F)
    val ZoneMax = Color(0xFFFF8A50)

    /** Chart furniture. */
    val ChartGrid = Color(0xFF222222)
    val ChartAxis = Color(0xFF3A3A3A)
    val ChartBarIdle = Color(0xFF3A2A22)
    val Scrim = Color(0xB3000000)
}

@Immutable
data class PfTypographyTokens(
    val display: Float = 56f,
    val headline: Float = 32f,
    val title: Float = 20f,
    val body: Float = 16f,
    val label: Float = 13f,
    val caption: Float = 12f,
) {
    val displaySp get() = display.sp
    val headlineSp get() = headline.sp
    val titleSp get() = title.sp
    val bodySp get() = body.sp
    val labelSp get() = label.sp
    val captionSp get() = caption.sp

    val numberWeight: FontWeight = FontWeight.SemiBold
    val titleWeight: FontWeight = FontWeight.Medium
    val bodyWeight: FontWeight = FontWeight.Normal
    val labelWeight: FontWeight = FontWeight.Medium
}

@Immutable
data class PfSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val s: Dp = 8.dp,
    val m: Dp = 12.dp,
    val l: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,
    /** Minimum touch target required by the accessibility spec. */
    val touchTarget: Dp = 48.dp,
    /** Screen gutter. */
    val gutter: Dp = 16.dp,
)

@Immutable
data class PfRadii(
    val card: Dp = 16.dp,
    val button: Dp = 14.dp,
    val sheet: Dp = 24.dp,
    val chip: Dp = 999.dp,
    val tile: Dp = 12.dp,
)

@Immutable
data class PfSizes(
    val buttonHeight: Dp = 52.dp,
    val cardPadding: Dp = 16.dp,
    val topBarHeight: Dp = 56.dp,
    val bottomBarHeight: Dp = 64.dp,
    val iconSize: Dp = 24.dp,
    val iconStroke: Dp = 2.dp,
    val ringStroke: Dp = 10.dp,
    val capturePause: Dp = 72.dp,
    val captureStop: Dp = 56.dp,
)

@Immutable
data class PfMotion(
    val short: Int = 150,
    val medium: Int = 200,
    val long: Int = 250,
)

/** Aggregated token holder exposed through [PfTheme]. */
@Immutable
data class PfTokens(
    val colors: PfColors = PfColors,
    val typography: PfTypographyTokens = PfTypographyTokens(),
    val spacing: PfSpacing = PfSpacing(),
    val radii: PfRadii = PfRadii(),
    val sizes: PfSizes = PfSizes(),
    val motion: PfMotion = PfMotion(),
)
