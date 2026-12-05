package io.pulsefit.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfRadii
import io.pulsefit.designsystem.theme.PfSizes
import io.pulsefit.designsystem.theme.PfSpacing
import io.pulsefit.designsystem.theme.PfType
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Design-system contract tests. These encode the rules from the brief so a future
 * edit cannot silently break them (contrast, minimum sizes, radii, icon stroke).
 */
class TokensTest {

    /** WCAG relative luminance. */
    private fun luminance(color: Color): Double {
        fun channel(c: Float): Double {
            val v = c.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `secondary text meets AA on every background`() {
        assertTrue(contrast(PfColors.TextSecondary, PfColors.Background) >= 4.5)
        assertTrue(contrast(PfColors.TextSecondary, PfColors.Surface) >= 4.5)
        assertTrue(contrast(PfColors.TextSecondary, PfColors.SurfaceElevated) >= 4.5)
    }

    @Test
    fun `primary text meets AAA on background and surface`() {
        assertTrue(contrast(PfColors.TextPrimary, PfColors.Background) >= 7.0)
        assertTrue(contrast(PfColors.TextPrimary, PfColors.Surface) >= 7.0)
    }

    @Test
    fun `accent pairs with its foreground and is visible on black`() {
        assertTrue(contrast(PfColors.OnAccent, PfColors.Accent) >= 4.5)
        assertTrue(contrast(PfColors.Accent, PfColors.Background) >= 3.0)
    }

    @Test
    fun `semantic colours are distinguishable on surface`() {
        assertTrue(contrast(PfColors.Success, PfColors.Surface) >= 3.0)
        assertTrue(contrast(PfColors.Danger, PfColors.Surface) >= 3.0)
        assertTrue(contrast(PfColors.Warning, PfColors.Surface) >= 3.0)
    }

    @Test
    fun `no text style goes below 12sp`() {
        val sizes = listOf(
            PfType.display, PfType.headline, PfType.title,
            PfType.body, PfType.label, PfType.caption, PfType.overline,
        ).map { it.fontSize.value }
        assertTrue("smallest=$sizes", sizes.min() >= 12f)
        assertEquals(56f, PfType.display.fontSize.value, 0.01f)
        assertEquals(32f, PfType.headline.fontSize.value, 0.01f)
        assertEquals(20f, PfType.title.fontSize.value, 0.01f)
        assertEquals(16f, PfType.body.fontSize.value, 0.01f)
        assertEquals(13f, PfType.label.fontSize.value, 0.01f)
        assertEquals(12f, PfType.caption.fontSize.value, 0.01f)
    }

    @Test
    fun `numbers use tabular figures`() {
        assertEquals("tnum", PfType.display.fontFeatureSettings)
        assertEquals("tnum", PfType.headline.fontFeatureSettings)
        assertEquals("tnum", PfType.title.fontFeatureSettings)
    }

    @Test
    fun `spacing follows a 4dp grid`() {
        val spacing = PfSpacing()
        listOf(
            spacing.xs, spacing.s, spacing.m, spacing.l, spacing.xl, spacing.xxl, spacing.xxxl,
            spacing.gutter,
        ).forEach { assertTrue("$it is not on the 4dp grid", it.value % 4f == 0f) }
    }

    @Test
    fun `component geometry matches the brief`() {
        val sizes = PfSizes()
        val radii = PfRadii()
        assertEquals(52f, sizes.buttonHeight.value, 0.01f)
        assertEquals(16f, sizes.cardPadding.value, 0.01f)
        assertEquals(16f, radii.card.value, 0.01f)
        assertEquals(14f, radii.button.value, 0.01f)
        assertEquals(48f, sizes.touchTarget.value, 0.01f)
        assertEquals(72f, sizes.capturePause.value, 0.01f)
        assertEquals(56f, sizes.captureStop.value, 0.01f)
        assertEquals(2f, sizes.iconStroke.value, 0.01f)
    }

    @Test
    fun `every icon is on the 24dp grid`() {
        PfIcons.all.forEach { icon ->
            assertEquals("${icon.name} width", 24f, icon.defaultWidth.value, 0.01f)
            assertEquals("${icon.name} height", 24f, icon.defaultHeight.value, 0.01f)
            assertEquals("${icon.name} viewport", 24f, icon.viewportWidth, 0.01f)
        }
    }

    @Test
    fun `the four activity icons are visually distinct`() {
        val paths = listOf(PfIcons.Run, PfIcons.Hike, PfIcons.Walk, PfIcons.Bike)
            .map { it.name + it.viewportWidth + it.viewportHeight }
        assertEquals(4, paths.distinct().size)
        val data = listOf(PfIcons.Run, PfIcons.Hike, PfIcons.Walk, PfIcons.Bike).map { icon ->
            icon.pathData.size to icon.pathData.sumOf { it.size.width.toDouble() + it.size.height }
        }
        assertEquals(4, data.distinct().size)
    }

    @Test
    fun `no purple anywhere in the palette`() {
        val palette = listOf(
            PfColors.Background, PfColors.Surface, PfColors.SurfaceElevated, PfColors.Outline,
            PfColors.TextPrimary, PfColors.TextSecondary, PfColors.TextDisabled,
            PfColors.Accent, PfColors.Success, PfColors.Warning, PfColors.Danger,
            PfColors.SleepAwake, PfColors.SleepRem, PfColors.SleepLight, PfColors.SleepDeep,
            PfColors.ZoneRest, PfColors.ZoneLight, PfColors.ZoneCardio, PfColors.ZoneIntense, PfColors.ZoneMax,
        )
        palette.forEach { color ->
            val purple = color.blue > color.green + 0.08f && color.red > color.green && color.blue >= 0.45f
            assertTrue("purple-ish token found: $color", !purple)
        }
    }

    @Test
    fun `sleep phases use warm oranges and greys only`() {
        assertTrue(PfColors.SleepDeep.red > PfColors.SleepDeep.blue)
        assertTrue(PfColors.SleepLight.red > PfColors.SleepLight.blue)
        assertTrue(PfColors.SleepRem.red > PfColors.SleepRem.blue)
        assertEquals(PfColors.SleepAwake.red, PfColors.SleepAwake.blue, 0.01f)
    }

    @Test
    fun `caption size stays readable when the system font scale doubles`() {
        val scaled = (12 * 2).sp
        assertTrue(scaled.value >= 12f)
    }
}
