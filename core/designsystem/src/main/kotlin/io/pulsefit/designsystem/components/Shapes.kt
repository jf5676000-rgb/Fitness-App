package io.pulsefit.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import android.provider.Settings
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pointy-top hexagon used by the achievement grid. Locked and unlocked badges
 * share the exact same silhouette so the grid reads as one system.
 */
class HexagonShape(private val cornerRadius: Float = 10f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) / 2f
        val points = (0 until 6).map { i ->
            val angle = Math.toRadians(-90.0 + 60.0 * i)
            androidx.compose.ui.geometry.Offset(
                (cx + r * cos(angle)).toFloat(),
                (cy + r * sin(angle)).toFloat(),
            )
        }
        // Rounded polygon: line to a point just before each vertex, then quadratic
        // through the vertex itself.
        val cr = cornerRadius.coerceAtMost(r / 3f)
        path.moveTo(
            (points[0].x + points[1].x) / 2f,
            (points[0].y + points[1].y) / 2f,
        )
        for (i in 1..6) {
            val current = points[i % 6]
            val next = points[(i + 1) % 6]
            val midNext = androidx.compose.ui.geometry.Offset(
                (current.x + next.x) / 2f,
                (current.y + next.y) / 2f,
            )
            path.lineTo(midNext.x, midNext.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Counters animate once on appearance and honour the system "remove animations"
 * setting (Settings.Global.ANIMATOR_DURATION_SCALE == 0).
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Animated 0..target progress used by rings and counters. */
@Composable
fun animatedProgress(target: Float, reducedMotion: Boolean = rememberReducedMotion()): State<Float> =
    animateFloatAsState(
        targetValue = target.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else tween(700, easing = FastOutSlowInEasing),
        label = "progress",
    )

/** Count-up helper: animates an Int from 0 to [target] once. */
@Composable
fun rememberCountUp(target: Int, reducedMotion: Boolean = rememberReducedMotion()): State<Int> {
    val anim = remember { Animatable(if (reducedMotion) target.toFloat() else 0f) }
    LaunchedEffect(target, reducedMotion) {
        if (reducedMotion) anim.snapTo(target.toFloat()) else anim.animateTo(
            target.toFloat(),
            tween(650, easing = FastOutSlowInEasing),
        )
    }
    return remember(anim) {
        object : State<Int> {
            override val value: Int get() = anim.value.toInt()
        }
    }
}
