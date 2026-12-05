package io.pulsefit.designsystem.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.pulsefit.designsystem.theme.InterFamily
import io.pulsefit.designsystem.theme.PfColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * All product charts are hand-drawn with Canvas: no charting library, full
 * control of stroke weights, axis rhythm and tabular figure typography.
 * Rules honoured here:
 *  - the plotted series always fits inside the axis (no clipping artefacts),
 *  - the Y axis is graduated with real values and a fine grid,
 *  - labels never drop below 12sp,
 *  - a touch/drag shows a tooltip and haptic-free selection state.
 */

private val AxisTextStyle = TextStyle(
    fontFamily = InterFamily,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
)

private const val AXIS_LABEL_GUTTER = 34f

private fun niceCeiling(raw: Float): Float {
    if (raw <= 0f) return 1f
    val magnitude = Math.pow(10.0, kotlin.math.floor(kotlin.math.log10(raw.toDouble()))).toFloat()
    val normalized = raw / magnitude
    val stepped = when {
        normalized <= 1f -> 1f
        normalized <= 2f -> 2f
        normalized <= 2.5f -> 2.5f
        normalized <= 5f -> 5f
        else -> 10f
    }
    return stepped * magnitude
}

// ------------------------------------------------------------------ sparkline

@Composable
fun MiniSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = PfColors.Accent,
    contentDescription: String? = null,
) {
    Canvas(
        modifier = modifier
            .height(28.dp)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        if (values.size < 2) return@Canvas
        val maxV = values.max()
        val minV = values.min()
        val range = (maxV - minV).takeIf { it > 0.0001f } ?: 1f
        val stepX = size.width / (values.size - 1)
        val stroke = 1.6.dp.toPx()
        val inset = stroke
        val path = Path()
        values.forEachIndexed { index, v ->
            val x = stepX * index
            val y = inset + (1f - (v - minV) / range) * (size.height - inset * 2)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        // Soft gradient under the curve keeps the spark readable on pure black.
        val fill = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.22f), Color.Transparent),
            ),
        )
        drawPath(path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

// ------------------------------------------------------------------- bar chart

data class BarPoint(val label: String, val value: Float, val valueLabel: String)

/**
 * Histogram used by Détails. Y axis graduated + fine grid + touch tooltip.
 * Values are compared against the same weekday/period of the previous range,
 * which the caller states explicitly above the chart.
 */
@Composable
fun PfBarChart(
    bars: List<BarPoint>,
    modifier: Modifier = Modifier,
    yUnit: String = "kcal",
    barColor: Color = PfColors.Accent,
    contentDescription: String? = null,
) {
    val measurer = rememberTextMeasurer()
    var selected by remember { mutableStateOf<Int?>(null) }
    val maxValue = niceCeiling(bars.maxOfOrNull { it.value } ?: 0f)
    val density = LocalDensity.current
    val labelGutter = with(density) { 28.dp.toPx() }

    Box(modifier.fillMaxWidth().height(200.dp)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
                .pointerInput(bars) {
                    detectTapGestures { offset ->
                        selected = indexAt(offset.x, size.width, bars.size, AXIS_LABEL_GUTTER.dp.toPx())
                    }
                }
                .pointerInput(bars) {
                    detectHorizontalDragGestures(
                        onDragEnd = { },
                        onDragCancel = { },
                    ) { change, _ ->
                        selected = indexAt(change.position.x, size.width, bars.size, AXIS_LABEL_GUTTER.dp.toPx())
                    }
                },
        ) {
            if (bars.isEmpty()) return@Canvas
            val left = AXIS_LABEL_GUTTER.dp.toPx()
            val bottom = size.height - labelGutter
            val top = 8.dp.toPx()
            val plotWidth = size.width - left
            val plotHeight = bottom - top
            val gridSteps = 4

            // Fine grid + graduated Y axis.
            for (i in 0..gridSteps) {
                val y = bottom - plotHeight * i / gridSteps
                drawLine(
                    color = if (i == 0) PfColors.ChartAxis else PfColors.ChartGrid,
                    start = Offset(left, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (i == 0) 1.2f else 1f,
                )
                val value = maxValue * i / gridSteps
                val label = if (value >= 1000f) {
                    "${(value / 1000f).roundToInt()}k"
                } else {
                    value.roundToInt().toString()
                }
                val layout = measurer.measure(label, AxisTextStyle, maxLines = 1)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        x = (left - 6.dp.toPx() - layout.size.width).coerceAtLeast(0f),
                        y = y - layout.size.height / 2f,
                    ),
                    color = PfColors.TextSecondary,
                )
            }

            // Bars.
            val slot = plotWidth / bars.size
            val barWidth = min(slot * 0.56f, 22.dp.toPx())
            bars.forEachIndexed { index, bar ->
                val cx = left + slot * index + slot / 2f
                val h = (bar.value / maxValue).coerceIn(0f, 1f) * plotHeight
                val isSelected = selected == index
                drawRoundRect(
                    color = when {
                        isSelected -> barColor
                        index == bars.lastIndex -> barColor
                        else -> PfColors.ChartBarIdle
                    },
                    topLeft = Offset(cx - barWidth / 2f, bottom - h),
                    size = Size(barWidth, max(h, 2f)),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
            }

            // X labels — every bar label is drawn when they fit, thinned out otherwise.
            val showEvery = when {
                bars.size <= 8 -> 1
                bars.size <= 12 -> 2
                else -> 3
            }
            bars.forEachIndexed { index, bar ->
                if (index % showEvery != 0 && index != bars.lastIndex) return@forEachIndexed
                val layout = measurer.measure(bar.label, AxisTextStyle, maxLines = 1)
                val cx = left + slot * index + slot / 2f
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(cx - layout.size.width / 2f, bottom + 6.dp.toPx()),
                    color = PfColors.TextSecondary,
                )
            }
        }

        selected?.let { index ->
            val bar = bars.getOrNull(index) ?: return@let
            val tooltip = "${bar.label} · ${bar.valueLabel} $yUnit"
            androidx.compose.material3.Surface(
                color = PfColors.SurfaceElevated,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PfColors.Outline),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = AXIS_LABEL_GUTTER.dp + 8.dp, top = 0.dp),
            ) {
                Text(
                    text = tooltip,
                    style = AxisTextStyle,
                    color = PfColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

private fun indexAt(x: Float, width: Int, count: Int, leftPx: Float): Int? {
    if (count == 0) return null
    val plot = width - leftPx
    if (plot <= 0f) return null
    val slot = plot / count
    return ((x - leftPx) / slot).toInt().takeIf { it in 0 until count }
}

// ------------------------------------------------------------------ line chart

/**
 * Smoothed heart-rate curve with a filled gradient, complete axes and a strict
 * clamp so the curve never escapes the plot area.
 */
@Composable
fun PfLineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    labels: List<String> = emptyList(),
    yMin: Float = 60f,
    yMax: Float = 180f,
    lineColor: Color = PfColors.Accent,
    gradientTop: Color = PfColors.Accent.copy(alpha = 0.30f),
    contentDescription: String? = null,
    valueSuffix: String = "bpm",
) {
    val measurer = rememberTextMeasurer()
    var selected by remember { mutableStateOf<Int?>(null) }
    Box(modifier.fillMaxWidth().height(220.dp)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
                .pointerInput(values) {
                    detectTapGestures { offset ->
                        selected = nearestIndex(offset.x, size.width, values.size, AXIS_LABEL_GUTTER.dp.toPx())
                    }
                },
        ) {
            if (values.size < 2) return@Canvas
            val left = AXIS_LABEL_GUTTER.dp.toPx()
            val bottom = size.height - 26.dp.toPx()
            val top = 8.dp.toPx()
            val plotWidth = size.width - left
            val plotHeight = bottom - top

            fun yFor(value: Float): Float {
                val clamped = value.coerceIn(yMin, yMax)
                return bottom - (clamped - yMin) / (yMax - yMin) * plotHeight
            }

            val steps = 3
            for (i in 0..steps) {
                val y = bottom - plotHeight * i / steps
                drawLine(
                    color = if (i == 0) PfColors.ChartAxis else PfColors.ChartGrid,
                    start = Offset(left, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (i == 0) 1.2f else 1f,
                )
                val v = yMin + (yMax - yMin) * i / steps
                val layout = measurer.measure(v.roundToInt().toString(), AxisTextStyle, maxLines = 1)
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset((left - 6.dp.toPx() - layout.size.width).coerceAtLeast(0f), y - layout.size.height / 2f),
                    color = PfColors.TextSecondary,
                )
            }

            val stepX = plotWidth / (values.size - 1)
            val points = values.mapIndexed { i, v -> Offset(left + stepX * i, yFor(v)) }
            val smooth = Path()
            smooth.moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                smooth.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }

            val fill = Path().apply {
                addPath(smooth)
                lineTo(points.last().x, bottom)
                lineTo(points.first().x, bottom)
                close()
            }
            clipRect(left, top, size.width, bottom) {
                drawPath(fill, brush = Brush.verticalGradient(listOf(gradientTop, Color.Transparent)))
                drawPath(smooth, color = lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }

            // X labels (hours of day or dates of the range).
            if (labels.isNotEmpty()) {
                labels.forEachIndexed { index, label ->
                    val fraction = index.toFloat() / (labels.size - 1).coerceAtLeast(1)
                    val layout = measurer.measure(label, AxisTextStyle, maxLines = 1)
                    val x = (left + plotWidth * fraction - layout.size.width / 2f)
                        .coerceIn(left, size.width - layout.size.width)
                    drawText(layout, topLeft = Offset(x, bottom + 8.dp.toPx()), color = PfColors.TextSecondary)
                }
            }

            selected?.let { idx ->
                val p = points.getOrNull(idx) ?: return@let
                drawLine(
                    color = PfColors.TextSecondary.copy(alpha = 0.45f),
                    start = Offset(p.x, top),
                    end = Offset(p.x, bottom),
                    strokeWidth = 1f,
                )
                drawCircle(color = PfColors.Background, radius = 7.dp.toPx(), center = p)
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = p)
            }
        }
        selected?.let { idx ->
            val value = values.getOrNull(idx)
            if (value != null) {
                androidx.compose.material3.Surface(
                    color = PfColors.SurfaceElevated,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PfColors.Outline),
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp),
                ) {
                    Text(
                        text = "${value.roundToInt()} $valueSuffix",
                        style = AxisTextStyle,
                        color = PfColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private fun nearestIndex(x: Float, width: Int, count: Int, leftPx: Float): Int? {
    if (count == 0) return null
    val plot = width - leftPx
    if (plot <= 0f) return null
    val fraction = ((x - leftPx) / plot).coerceIn(0f, 1f)
    return (fraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

// --------------------------------------------------------------- sleep phases

enum class SleepPhase { Awake, Rem, Light, Deep }

data class SleepSegment(val phase: SleepPhase, val startFraction: Float, val endFraction: Float)

/**
 * Real hypnogram: one horizontal lane per phase, night axis from 22h to 06h.
 * Replaces the incoherent flat grey block of the reference mock.
 */
@Composable
fun SleepPhaseChart(
    segments: List<SleepSegment>,
    modifier: Modifier = Modifier,
    startHourLabel: String = "22 h",
    endHourLabel: String = "06 h",
    hourMarks: List<String> = listOf("22 h", "00 h", "02 h", "04 h", "06 h"),
) {
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics {
                contentDescription =
                    "Hypnogramme de la nuit : ${segments.size} segments, de $startHourLabel à $endHourLabel"
            },
    ) {
        if (segments.isEmpty()) return@Canvas
        val left = AXIS_LABEL_GUTTER.dp.toPx() * 1.9f
        val top = 8.dp.toPx()
        val bottom = size.height - 26.dp.toPx()
        val plotWidth = size.width - left
        val laneHeight = (bottom - top) / 4f
        val laneGap = 3.dp.toPx()
        val barHeight = laneHeight - laneGap

        val laneOf = mapOf(
            SleepPhase.Awake to 0,
            SleepPhase.Rem to 1,
            SleepPhase.Light to 2,
            SleepPhase.Deep to 3,
        )
        val colorOf = mapOf(
            SleepPhase.Awake to PfColors.SleepAwake,
            SleepPhase.Rem to PfColors.SleepRem,
            SleepPhase.Light to PfColors.SleepLight,
            SleepPhase.Deep to PfColors.SleepDeep,
        )
        val labelOf = mapOf(
            SleepPhase.Awake to "Éveillé",
            SleepPhase.Rem to "REM",
            SleepPhase.Light to "Léger",
            SleepPhase.Deep to "Profond",
        )

        // Lane labels + faint lane guides.
        SleepPhase.entries.forEach { phase ->
            val lane = laneOf.getValue(phase)
            val y = top + laneHeight * lane + barHeight / 2f
            val layout = measurer.measure(labelOf.getValue(phase), AxisTextStyle, maxLines = 1)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset((left - 8.dp.toPx() - layout.size.width).coerceAtLeast(0f), y - layout.size.height / 2f),
                color = PfColors.TextSecondary,
            )
        }

        // Grid every 2 hours.
        val gridCount = 4
        for (i in 0..gridCount) {
            val x = left + plotWidth * i / gridCount
            drawLine(
                color = if (i == 0 || i == gridCount) PfColors.ChartAxis else PfColors.ChartGrid,
                start = Offset(x, top),
                end = Offset(x, bottom),
                strokeWidth = 1f,
            )
        }

        // Phase bars.
        segments.forEach { segment ->
            val lane = laneOf.getValue(segment.phase)
            val x0 = left + plotWidth * segment.startFraction.coerceIn(0f, 1f)
            val x1 = left + plotWidth * segment.endFraction.coerceIn(0f, 1f)
            drawRoundRect(
                color = colorOf.getValue(segment.phase),
                topLeft = Offset(x0, top + laneHeight * lane),
                size = Size(max(x1 - x0, 2f), barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
        }

        // Hour ticks.
        hourMarks.forEachIndexed { index, label ->
            val fraction = index.toFloat() / (hourMarks.size - 1).coerceAtLeast(1)
            val layout = measurer.measure(label, AxisTextStyle, maxLines = 1)
            val x = (left + plotWidth * fraction - layout.size.width / 2f)
                .coerceIn(left, size.width - layout.size.width)
            drawText(layout, topLeft = Offset(x, bottom + 8.dp.toPx()), color = PfColors.TextSecondary)
        }
    }
}

// -------------------------------------------------------------- elevation line

@Composable
fun PfElevationProfile(
    values: List<Float>,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    lineColor: Color = PfColors.Accent,
) {
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier
            .fillMaxWidth()
            .height(120.dp)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        if (values.size < 2) return@Canvas
        val left = AXIS_LABEL_GUTTER.dp.toPx()
        val bottom = size.height - 20.dp.toPx()
        val top = 10.dp.toPx()
        val plotWidth = size.width - left
        val plotHeight = bottom - top
        val minV = values.min() - 4f
        val maxV = values.max() + 4f
        val range = (maxV - minV).takeIf { it > 0.001f } ?: 1f

        for (i in 0..2) {
            val y = bottom - plotHeight * i / 2
            drawLine(
                color = if (i == 0) PfColors.ChartAxis else PfColors.ChartGrid,
                start = Offset(left, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            val v = minV + range * i / 2
            val layout = measurer.measure("${v.roundToInt()} m", AxisTextStyle, maxLines = 1)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset((left - 6.dp.toPx() - layout.size.width).coerceAtLeast(0f), y - layout.size.height / 2f),
                color = PfColors.TextSecondary,
            )
        }

        val stepX = plotWidth / (values.size - 1)
        val pts = values.mapIndexed { i, v ->
            Offset(left + stepX * i, bottom - (v - minV) / range * plotHeight)
        }
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(pts.last().x, bottom)
            lineTo(pts.first().x, bottom)
            close()
        }
        drawPath(fill, brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(path, color = lineColor, style = Stroke(width = 1.8.dp.toPx()))
    }
}

// ------------------------------------------------------------------------ ring

/**
 * Ring used by Résumé (steps) and Objectifs (weekly minutes). No decorative
 * graduations: one track, one progress arc, optional small cap dot.
 */
@Composable
fun PfRing(
    progress: Float,
    modifier: Modifier = Modifier,
    stroke: Dp = 12.dp,
    trackColor: Color = PfColors.Outline,
    progressColor: Color = PfColors.Accent,
    content: @Composable () -> Unit = {},
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = stroke.toPx() / 2
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(stroke.toPx(), cap = StrokeCap.Round),
            )
            val sweep = 360f * progress.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(stroke.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

