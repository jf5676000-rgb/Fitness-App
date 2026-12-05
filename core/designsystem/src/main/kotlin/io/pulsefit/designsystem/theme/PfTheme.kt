package io.pulsefit.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.pulsefit.designsystem.R

/**
 * The product ships a single, deliberately dark identity. `followSystem` only
 * exists so the "Apparence" setting can pin the theme; there is no light palette
 * by design (deep black + orange is the brand), the switch is documented in ADR-004.
 */
enum class PfThemeMode { AlwaysDark, FollowSystem }

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/**
 * Typography: Space Grotesk for everything the eye reads as "product"
 * (headings, numbers), Inter for dense body copy and labels. Numbers use
 * tabular figures so counters do not jitter while animating.
 */
object PfType {
    val display = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.SemiBold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum",
    )
    val headline = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum",
    )
    val title = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = "tnum",
    )
    val body = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontFeatureSettings = "tnum",
    )
    val label = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum",
    )
    val caption = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
    )
    /** All-caps micro label used for section headers ("ACTIVITÉ"). Never below 12sp. */
    val overline = caption.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold)
    val number = display.copy(textDirection = TextDirection.Content)
}

private val LocalPfTokens = staticCompositionLocalOf { PfTokens() }

val PfThemeTokens: PfTokens
    @Composable @ReadOnlyComposable get() = LocalPfTokens.current

private val PfColorScheme = darkColorScheme(
    primary = PfColors.Accent,
    onPrimary = PfColors.OnAccent,
    primaryContainer = PfColors.AccentSurface,
    onPrimaryContainer = PfColors.Accent,
    secondary = PfColors.TextSecondary,
    onSecondary = PfColors.Background,
    background = PfColors.Background,
    onBackground = PfColors.TextPrimary,
    surface = PfColors.Surface,
    onSurface = PfColors.TextPrimary,
    surfaceVariant = PfColors.SurfaceElevated,
    onSurfaceVariant = PfColors.TextSecondary,
    surfaceContainer = PfColors.Surface,
    surfaceContainerHigh = PfColors.SurfaceElevated,
    outline = PfColors.Outline,
    outlineVariant = PfColors.Outline,
    error = PfColors.Danger,
    onError = PfColors.TextPrimary,
    scrim = PfColors.Scrim,
)

private val PfShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp2()),
    small = RoundedCornerShape(12.dp2()),
    medium = RoundedCornerShape(14.dp2()),
    large = RoundedCornerShape(16.dp2()),
    extraLarge = RoundedCornerShape(24.dp2()),
)

internal fun Int.dp2() = androidx.compose.ui.unit.Dp(this.toFloat())

@Composable
fun PfTheme(
    mode: PfThemeMode = PfThemeMode.AlwaysDark,
    content: @Composable () -> Unit,
) {
    val tokens = PfTokens()
    // Both branches resolve to the same palette on purpose: the product has no
    // light theme. Keeping the call makes the intent explicit and testable.
    val scheme = if (mode == PfThemeMode.AlwaysDark || isSystemInDarkTheme()) {
        PfColorScheme
    } else {
        lightColorScheme(
            primary = PfColors.Accent,
            onPrimary = PfColors.OnAccent,
            background = PfColors.Background,
            onBackground = PfColors.TextPrimary,
            surface = PfColors.Surface,
            onSurface = PfColors.TextPrimary,
        )
    }
    CompositionLocalProvider(LocalPfTokens provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MaterialTheme.typography.run {
                copy(
                    displayLarge = PfType.display,
                    headlineLarge = PfType.headline,
                    headlineSmall = PfType.title,
                    titleMedium = PfType.title,
                    bodyLarge = PfType.body,
                    bodyMedium = PfType.body,
                    labelLarge = PfType.label,
                    labelSmall = PfType.caption,
                )
            },
            shapes = PfShapes,
            content = content,
        )
    }
}

/**
 * Guards the "no text below 12sp" rule at runtime for previews/tests that build
 * typography scales dynamically (e.g. user font scaling up to 200%).
 */
fun TextStyle.withMinimumSize(minSp: Float = 12f): TextStyle =
    if (fontSize.value < minSp) copy(fontSize = minSp.sp) else this

/** Convenience for layout tests: scalable forced density without touching the device. */
fun scaledDensity(base: Density, scale: Float = 2f) = Density(base.density, base.fontScale * scale)
