package io.pulsefit.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import io.pulsefit.designsystem.theme.PfColors

/**
 * The product icon set: one family, 24dp grid, 2dp stroke, round caps/joins.
 * Built in code (rather than mixing three Material symbol families) so that
 * stroke weight and optical size are identical everywhere, and so that the
 * four activity glyphs are unmistakably different from each other.
 *
 * Every vector is generated with [pfIcon] which enforces the grid and stroke.
 */
object PfIcons {

    private fun pfIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = "Pf.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // A single path style: stroke 2, no fill, rounded.
            block()
        }.build()

    /** Builds a stroked path with the house stroke settings. */
    private fun ImageVector.Builder.stroke(pathBuilder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBuilder,
        )
    }

    private fun ImageVector.Builder.solid(pathBuilder: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) {
        path(fill = SolidColor(Color.White), pathBuilder = pathBuilder)
    }

    // ---------------------------------------------------------------- navigation

    val Home = pfIcon("Home") {
        stroke {
            moveTo(3.5f, 11f); lineTo(12f, 3.5f); lineTo(20.5f, 11f)
            moveTo(5.5f, 9.5f); lineTo(5.5f, 20f); lineTo(18.5f, 20f); lineTo(18.5f, 9.5f)
        }
    }

    val Stats = pfIcon("Stats") {
        stroke { moveTo(4f, 20f); lineTo(4f, 13f) }
        stroke { moveTo(9.33f, 20f); lineTo(9.33f, 8f) }
        stroke { moveTo(14.66f, 20f); lineTo(14.66f, 11f) }
        stroke { moveTo(20f, 20f); lineTo(20f, 4f) }
    }

    val Sessions = pfIcon("Sessions") {
        stroke { moveTo(8.5f, 6f); lineTo(20f, 6f) }
        stroke { moveTo(8.5f, 12f); lineTo(20f, 12f) }
        stroke { moveTo(8.5f, 18f); lineTo(20f, 18f) }
        stroke { moveTo(4f, 6f); lineTo(4.01f, 6f) }
        stroke { moveTo(4f, 12f); lineTo(4.01f, 12f) }
        stroke { moveTo(4f, 18f); lineTo(4.01f, 18f) }
    }

    val Settings = pfIcon("Settings") {
        stroke {
            moveTo(12f, 10.5f)
            curveTo(12.83f, 10.5f, 13.5f, 11.17f, 13.5f, 12f)
            curveTo(13.5f, 12.83f, 12.83f, 13.5f, 12f, 13.5f)
            curveTo(11.17f, 13.5f, 10.5f, 12.83f, 10.5f, 12f)
            curveTo(10.5f, 11.17f, 11.17f, 10.5f, 12f, 10.5f)
            close()
        }
        stroke {
            moveTo(19.4f, 13.5f)
            lineTo(20.8f, 14.3f)
            lineTo(19.3f, 17.9f)
            lineTo(17.7f, 17.3f)
            curveTo(17.2f, 17.7f, 16.6f, 18.1f, 16f, 18.3f)
            lineTo(15.8f, 20f)
            lineTo(11.8f, 20f)
            lineTo(11.6f, 18.3f)
            curveTo(11f, 18.1f, 10.4f, 17.7f, 9.9f, 17.3f)
            lineTo(8.3f, 17.9f)
            lineTo(6.8f, 14.3f)
            lineTo(8.2f, 13.5f)
            curveTo(8.2f, 13f, 8.2f, 12.5f, 8.4f, 12f)
            lineTo(6.9f, 11.1f)
            lineTo(8.6f, 7.6f)
            lineTo(10.2f, 8.2f)
            curveTo(10.7f, 7.9f, 11.3f, 7.6f, 11.9f, 7.5f)
            lineTo(12.1f, 5.9f)
            lineTo(16f, 5.9f)
            lineTo(16.2f, 7.5f)
            curveTo(16.8f, 7.7f, 17.4f, 8f, 17.9f, 8.4f)
            lineTo(19.5f, 7.8f)
            lineTo(21f, 11.4f)
            lineTo(19.6f, 12.2f)
            curveTo(19.6f, 12.6f, 19.5f, 13.1f, 19.4f, 13.5f)
            close()
        }
    }

    val ChevronRight = pfIcon("ChevronRight") {
        stroke { moveTo(9.5f, 5.5f); lineTo(16f, 12f); lineTo(9.5f, 18.5f) }
    }

    val ChevronLeft = pfIcon("ChevronLeft") {
        stroke { moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f) }
    }

    val ChevronDown = pfIcon("ChevronDown") {
        stroke { moveTo(5.5f, 9.5f); lineTo(12f, 16f); lineTo(18.5f, 9.5f) }
    }

    val ArrowLeft = pfIcon("ArrowLeft") {
        stroke { moveTo(20f, 12f); lineTo(4f, 12f) }
        stroke { moveTo(10f, 6f); lineTo(4f, 12f); lineTo(10f, 18f) }
    }

    // ------------------------------------------------------------------ activities

    /** Running: moving figure with forward lean. */
    val Run = pfIcon("Run") {
        stroke {
            moveTo(13.5f, 4.5f)
            curveTo(14.33f, 4.5f, 15f, 5.17f, 15f, 6f)
            curveTo(15f, 6.83f, 14.33f, 7.5f, 13.5f, 7.5f)
            curveTo(12.67f, 7.5f, 12f, 6.83f, 12f, 6f)
            curveTo(12f, 5.17f, 12.67f, 4.5f, 13.5f, 4.5f)
            close()
        }
        stroke {
            moveTo(12.8f, 10.2f)
            lineTo(10.6f, 12.8f)
            lineTo(13.2f, 15.2f)
            lineTo(12f, 20.5f)
        }
        stroke {
            moveTo(12.8f, 10.2f)
            lineTo(16.4f, 12.2f)
            lineTo(19.5f, 10.8f)
        }
        stroke {
            moveTo(12.8f, 10.2f)
            lineTo(9.2f, 8.6f)
            lineTo(5.5f, 10.4f)
        }
    }

    /** Hiking: figure + trekking pole + slope. */
    val Hike = pfIcon("Hike") {
        stroke {
            moveTo(9f, 3.5f)
            curveTo(9.83f, 3.5f, 10.5f, 4.17f, 10.5f, 5f)
            curveTo(10.5f, 5.83f, 9.83f, 6.5f, 9f, 6.5f)
            curveTo(8.17f, 6.5f, 7.5f, 5.83f, 7.5f, 5f)
            curveTo(7.5f, 4.17f, 8.17f, 3.5f, 9f, 3.5f)
            close()
        }
        stroke {
            moveTo(8.6f, 9f)
            lineTo(6.8f, 12f)
            lineTo(8.4f, 14.4f)
            lineTo(7.6f, 19f)
        }
        stroke { moveTo(8.6f, 9f); lineTo(11.5f, 10.6f); lineTo(11.5f, 14f) }
        stroke { moveTo(16.5f, 8f); lineTo(15.4f, 20.5f) }
        stroke { moveTo(3.5f, 20.5f); lineTo(20.5f, 20.5f) }
    }

    /** Walking: upright figure with wide symmetrical stride. */
    val Walk = pfIcon("Walk") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(12.83f, 3.5f, 13.5f, 4.17f, 13.5f, 5f)
            curveTo(13.5f, 5.83f, 12.83f, 6.5f, 12f, 6.5f)
            curveTo(11.17f, 6.5f, 10.5f, 5.83f, 10.5f, 5f)
            curveTo(10.5f, 4.17f, 11.17f, 3.5f, 12f, 3.5f)
            close()
        }
        stroke { moveTo(12f, 7.5f); lineTo(12f, 14f) }
        stroke { moveTo(12f, 9.5f); lineTo(8.5f, 12.5f) }
        stroke { moveTo(12f, 9.5f); lineTo(15.5f, 12.5f) }
        stroke { moveTo(12f, 14f); lineTo(9.2f, 20.5f) }
        stroke { moveTo(12f, 14f); lineTo(14.8f, 20.5f) }
    }

    /** Cycling: two wheels, frame, saddle, handlebar. */
    val Bike = pfIcon("Bike") {
        stroke {
            moveTo(5f, 15.2f)
            curveTo(7.2f, 15.2f, 8.2f, 18.2f, 7f, 19.4f)
            curveTo(5.8f, 20.6f, 2.8f, 19.6f, 2.8f, 17.4f)
            curveTo(2.8f, 16.2f, 3.8f, 15.2f, 5f, 15.2f)
            close()
        }
        stroke {
            moveTo(19f, 15.2f)
            curveTo(21.2f, 15.2f, 22.2f, 18.2f, 21f, 19.4f)
            curveTo(19.8f, 20.6f, 16.8f, 19.6f, 16.8f, 17.4f)
            curveTo(16.8f, 16.2f, 17.8f, 15.2f, 19f, 15.2f)
            close()
        }
        stroke { moveTo(5f, 17.4f); lineTo(9.5f, 9.5f); lineTo(14.5f, 9.5f); lineTo(19f, 17.4f) }
        stroke { moveTo(9.5f, 9.5f); lineTo(12f, 17.4f); lineTo(14.5f, 9.5f) }
        stroke { moveTo(8f, 7.5f); lineTo(10.8f, 7.5f) }
        stroke { moveTo(14.4f, 7f); lineTo(17f, 7f) }
    }

    /** The generic "session" mark used when a workout has no known type. */
    val Activity = pfIcon("Activity") {
        stroke {
            moveTo(3f, 12f); lineTo(7f, 12f); lineTo(9.5f, 6f); lineTo(13.5f, 18f); lineTo(16f, 12f); lineTo(21f, 12f)
        }
    }

    // --------------------------------------------------------------------- metrics

    val Heart = pfIcon("Heart") {
        stroke {
            moveTo(12f, 20f)
            curveTo(12f, 20f, 3.5f, 14.8f, 3.5f, 9.2f)
            curveTo(3.5f, 6.4f, 5.7f, 4.3f, 8.4f, 4.3f)
            curveTo(10f, 4.3f, 11.4f, 5.1f, 12f, 6.4f)
            curveTo(12.6f, 5.1f, 14f, 4.3f, 15.6f, 4.3f)
            curveTo(18.3f, 4.3f, 20.5f, 6.4f, 20.5f, 9.2f)
            curveTo(20.5f, 14.8f, 12f, 20f, 12f, 20f)
            close()
        }
    }

    val Flame = pfIcon("Flame") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(12f, 7f, 16.5f, 8.5f, 16.5f, 13f)
            curveTo(16.5f, 16.6f, 14.5f, 20f, 12f, 20f)
            curveTo(9.5f, 20f, 7.5f, 16.6f, 7.5f, 13f)
            curveTo(7.5f, 10.5f, 9f, 9.5f, 9.5f, 7.5f)
            curveTo(10.6f, 8.6f, 11f, 9.6f, 11f, 10.6f)
            curveTo(11f, 8f, 12f, 5.5f, 12f, 3.5f)
            close()
        }
    }

    val Steps = pfIcon("Steps") {
        stroke {
            moveTo(8.2f, 4.5f)
            curveTo(10f, 4.5f, 11f, 6.2f, 10.8f, 8.4f)
            curveTo(10.6f, 10.2f, 9.6f, 11.4f, 9.4f, 13.4f)
            curveTo(9.2f, 15f, 9.8f, 16f, 8.6f, 16.4f)
            curveTo(7.2f, 16.8f, 6f, 14.8f, 5.8f, 12f)
            curveTo(5.6f, 8.4f, 6.4f, 4.5f, 8.2f, 4.5f)
            close()
        }
        stroke { moveTo(7.4f, 18.6f); lineTo(9.8f, 18.6f); lineTo(9.8f, 20.6f); lineTo(7.4f, 20.6f); close() }
        stroke {
            moveTo(16.2f, 9.5f)
            curveTo(18f, 9.5f, 19f, 11.2f, 18.8f, 13.4f)
            curveTo(18.6f, 15.2f, 17.6f, 16.4f, 17.4f, 18.4f)
            curveTo(17.2f, 20f, 17.8f, 21f, 16.6f, 21.4f)
            curveTo(15.2f, 21.8f, 14f, 19.8f, 13.8f, 17f)
            curveTo(13.6f, 13.4f, 14.4f, 9.5f, 16.2f, 9.5f)
            close()
        }
    }

    val Distance = pfIcon("Distance") {
        stroke {
            moveTo(12f, 21f)
            curveTo(12f, 21f, 18.5f, 14.4f, 18.5f, 9.6f)
            curveTo(18.5f, 6f, 15.6f, 3f, 12f, 3f)
            curveTo(8.4f, 3f, 5.5f, 6f, 5.5f, 9.6f)
            curveTo(5.5f, 14.4f, 12f, 21f, 12f, 21f)
            close()
        }
        stroke {
            moveTo(12f, 9.6f)
            curveTo(13.1f, 9.6f, 14f, 10.5f, 14f, 11.6f)
            curveTo(14f, 12.7f, 13.1f, 13.6f, 12f, 13.6f)
            curveTo(10.9f, 13.6f, 10f, 12.7f, 10f, 11.6f)
            curveTo(10f, 10.5f, 10.9f, 9.6f, 12f, 9.6f)
            close()
        }
    }

    val Calendar = pfIcon("Calendar") {
        stroke { moveTo(4f, 6.5f); lineTo(20f, 6.5f); lineTo(20f, 20.5f); lineTo(4f, 20.5f); close() }
        stroke { moveTo(4f, 11f); lineTo(20f, 11f) }
        stroke { moveTo(8f, 3.5f); lineTo(8f, 8f) }
        stroke { moveTo(16f, 3.5f); lineTo(16f, 8f) }
    }

    val Clock = pfIcon("Clock") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
        }
        stroke { moveTo(12f, 7.5f); lineTo(12f, 12.4f); lineTo(15.5f, 14.4f) }
    }

    val Moon = pfIcon("Moon") {
        stroke {
            moveTo(20f, 14.6f)
            curveTo(18.9f, 15.1f, 17.7f, 15.4f, 16.4f, 15.4f)
            curveTo(11.4f, 15.4f, 7.4f, 11.4f, 7.4f, 6.4f)
            curveTo(7.4f, 5.1f, 7.7f, 3.9f, 8.2f, 2.8f)
            curveTo(5.1f, 4.3f, 3f, 7.5f, 3f, 11.2f)
            curveTo(3f, 16.3f, 7.1f, 20.4f, 12.2f, 20.4f)
            curveTo(15.9f, 20.4f, 19.1f, 18.3f, 20.6f, 15.2f)
            curveTo(20.4f, 15.4f, 20.2f, 14.5f, 20f, 14.6f)
            close()
        }
    }

    val Target = pfIcon("Target") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
        }
        stroke {
            moveTo(12f, 8.4f)
            curveTo(14f, 8.4f, 15.6f, 10f, 15.6f, 12f)
            curveTo(15.6f, 14f, 14f, 15.6f, 12f, 15.6f)
            curveTo(10f, 15.6f, 8.4f, 14f, 8.4f, 12f)
            curveTo(8.4f, 10f, 10f, 8.4f, 12f, 8.4f)
            close()
        }
    }

    val Trophy = pfIcon("Trophy") {
        stroke { moveTo(8f, 3.5f); lineTo(16f, 3.5f); lineTo(16f, 9f); lineTo(8f, 9f); close() }
        stroke {
            moveTo(8f, 12f)
            curveTo(8f, 15f, 9.8f, 17f, 12f, 17f)
            curveTo(14.2f, 17f, 16f, 15f, 16f, 12f)
        }
        stroke { moveTo(12f, 17f); lineTo(12f, 20f) }
        stroke { moveTo(8.5f, 20.5f); lineTo(15.5f, 20.5f) }
        stroke {
            moveTo(8f, 5.5f)
            curveTo(6f, 5.5f, 5f, 6.6f, 5f, 8.2f)
            curveTo(5f, 9.8f, 6.2f, 11f, 8f, 11f)
        }
        stroke {
            moveTo(16f, 5.5f)
            curveTo(18f, 5.5f, 19f, 6.6f, 19f, 8.2f)
            curveTo(19f, 9.8f, 17.8f, 11f, 16f, 11f)
        }
    }

    val Lock = pfIcon("Lock") {
        stroke { moveTo(5.5f, 10.5f); lineTo(18.5f, 10.5f); lineTo(18.5f, 20.5f); lineTo(5.5f, 20.5f); close() }
        stroke {
            moveTo(8.5f, 10.5f); lineTo(8.5f, 7.5f)
            curveTo(8.5f, 5.6f, 10.1f, 4f, 12f, 4f)
            curveTo(13.9f, 4f, 15.5f, 5.6f, 15.5f, 7.5f)
            lineTo(15.5f, 10.5f)
        }
    }

    val Check = pfIcon("Check") {
        stroke { moveTo(4.5f, 12.5f); lineTo(9.5f, 17.5f); lineTo(19.5f, 6.5f) }
    }

    val CheckCircle = pfIcon("CheckCircle") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
        }
        stroke { moveTo(8f, 12.2f); lineTo(11f, 15.2f); lineTo(16.2f, 9.2f) }
    }

    val Search = pfIcon("Search") {
        stroke {
            moveTo(10.8f, 3.5f)
            curveTo(14.8f, 3.5f, 18f, 6.7f, 18f, 10.7f)
            curveTo(18f, 14.7f, 14.8f, 17.9f, 10.8f, 17.9f)
            curveTo(6.8f, 17.9f, 3.6f, 14.7f, 3.6f, 10.7f)
            curveTo(3.6f, 6.7f, 6.8f, 3.5f, 10.8f, 3.5f)
            close()
        }
        stroke { moveTo(16.2f, 16.2f); lineTo(20.5f, 20.5f) }
    }

    val Bell = pfIcon("Bell") {
        stroke {
            moveTo(6.5f, 10.5f)
            curveTo(6.5f, 7.5f, 9f, 5f, 12f, 5f)
            curveTo(15f, 5f, 17.5f, 7.5f, 17.5f, 10.5f)
            lineTo(17.5f, 14.5f)
            lineTo(19.5f, 17.5f)
            lineTo(4.5f, 17.5f)
            lineTo(6.5f, 14.5f)
            close()
        }
        stroke { moveTo(10f, 20.2f); lineTo(14f, 20.2f) }
    }

    val Shield = pfIcon("Shield") {
        stroke {
            moveTo(12f, 3.5f)
            lineTo(19.5f, 6.2f)
            lineTo(19.5f, 12f)
            curveTo(19.5f, 16f, 16.4f, 19.3f, 12f, 20.5f)
            curveTo(7.6f, 19.3f, 4.5f, 16f, 4.5f, 12f)
            lineTo(4.5f, 6.2f)
            close()
        }
        stroke { moveTo(9f, 12.2f); lineTo(11.3f, 14.5f); lineTo(15.3f, 9.8f) }
    }

    val Ruler = pfIcon("Ruler") {
        stroke { moveTo(3.5f, 14.6f); lineTo(14.6f, 3.5f); lineTo(20.5f, 9.4f); lineTo(9.4f, 20.5f); close() }
        stroke { moveTo(7.5f, 10.6f); lineTo(9.9f, 13.0f) }
        stroke { moveTo(11f, 7.1f); lineTo(12.9f, 9.0f) }
        stroke { moveTo(14.5f, 3.6f); lineTo(17.4f, 6.5f) }
    }

    val Palette = pfIcon("Palette") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.0f, 20.5f, 11.2f)
            curveTo(20.5f, 14.0f, 18.4f, 15.2f, 16.2f, 15.2f)
            lineTo(14.6f, 15.2f)
            curveTo(13.7f, 15.2f, 13f, 15.9f, 13f, 16.8f)
            curveTo(13f, 17.4f, 13.2f, 17.9f, 13.6f, 18.4f)
            curveTo(14.1f, 19.0f, 14.0f, 20.5f, 12.2f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.6f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
        }
        solid { moveTo(7.6f, 11.4f); curveTo(8.4f, 11.4f, 9f, 12f, 9f, 12.8f); curveTo(9f, 13.6f, 8.4f, 14.2f, 7.6f, 14.2f); curveTo(6.8f, 14.2f, 6.2f, 13.6f, 6.2f, 12.8f); curveTo(6.2f, 12f, 6.8f, 11.4f, 7.6f, 11.4f); close() }
        solid { moveTo(10.4f, 6.6f); curveTo(11.2f, 6.6f, 11.8f, 7.2f, 11.8f, 8f); curveTo(11.8f, 8.8f, 11.2f, 9.4f, 10.4f, 9.4f); curveTo(9.6f, 9.4f, 9f, 8.8f, 9f, 8f); curveTo(9f, 7.2f, 9.6f, 6.6f, 10.4f, 6.6f); close() }
        solid { moveTo(16.2f, 7.6f); curveTo(17f, 7.6f, 17.6f, 8.2f, 17.6f, 9f); curveTo(17.6f, 9.8f, 17f, 10.4f, 16.2f, 10.4f); curveTo(15.4f, 10.4f, 14.8f, 9.8f, 14.8f, 9f); curveTo(14.8f, 8.2f, 15.4f, 7.6f, 16.2f, 7.6f); close() }
    }

    val Globe = pfIcon("Globe") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
        }
        stroke {
            moveTo(3.5f, 12f); lineTo(20.5f, 12f)
            moveTo(12f, 3.5f)
            curveTo(14f, 5.4f, 15.1f, 8.6f, 15.1f, 12f)
            curveTo(15.1f, 15.4f, 14f, 18.6f, 12f, 20.5f)
            curveTo(10f, 18.6f, 8.9f, 15.4f, 8.9f, 12f)
            curveTo(8.9f, 8.6f, 10f, 5.4f, 12f, 3.5f)
            close()
        }
    }

    val Watch = pfIcon("Watch") {
        stroke {
            moveTo(9f, 4f); lineTo(15f, 4f); lineTo(15.6f, 7.5f); lineTo(8.4f, 7.5f); close()
        }
        stroke {
            moveTo(9f, 20f); lineTo(15f, 20f); lineTo(15.6f, 16.5f); lineTo(8.4f, 16.5f); close()
        }
        stroke {
            moveTo(12f, 7.5f)
            curveTo(14.5f, 7.5f, 16.5f, 9.5f, 16.5f, 12f)
            curveTo(16.5f, 14.5f, 14.5f, 16.5f, 12f, 16.5f)
            curveTo(9.5f, 16.5f, 7.5f, 14.5f, 7.5f, 12f)
            curveTo(7.5f, 9.5f, 9.5f, 7.5f, 12f, 7.5f)
            close()
        }
        stroke { moveTo(12f, 10f); lineTo(12f, 12.3f); lineTo(13.6f, 13.4f) }
    }

    val Download = pfIcon("Download") {
        stroke { moveTo(12f, 3.5f); lineTo(12f, 15f) }
        stroke { moveTo(7.2f, 10.4f); lineTo(12f, 15.2f); lineTo(16.8f, 10.4f) }
        stroke { moveTo(4f, 20.5f); lineTo(20f, 20.5f) }
    }

    val Info = pfIcon("Info") {
        stroke {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
        }
        stroke { moveTo(12f, 11f); lineTo(12f, 16.5f) }
        stroke { moveTo(12f, 7.6f); lineTo(12.01f, 7.6f) }
    }

    val Logout = pfIcon("Logout") {
        stroke { moveTo(14f, 4.5f); lineTo(5f, 4.5f); lineTo(5f, 19.5f); lineTo(14f, 19.5f) }
        stroke { moveTo(10f, 12f); lineTo(20.5f, 12f) }
        stroke { moveTo(16.5f, 8f); lineTo(20.5f, 12f); lineTo(16.5f, 16f) }
    }

    val Play = pfIcon("Play") {
        solid { moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close() }
    }

    val Pause = pfIcon("Pause") {
        solid { moveTo(7.5f, 5f); lineTo(10.5f, 5f); lineTo(10.5f, 19f); lineTo(7.5f, 19f); close() }
        solid { moveTo(13.5f, 5f); lineTo(16.5f, 5f); lineTo(16.5f, 19f); lineTo(13.5f, 19f); close() }
    }

    val Stop = pfIcon("Stop") {
        solid {
            // Rounded square stop glyph (6dp radius on the 24dp grid).
            moveTo(9f, 6f); lineTo(15f, 6f)
            curveTo(16.7f, 6f, 18f, 7.3f, 18f, 9f)
            lineTo(18f, 15f)
            curveTo(18f, 16.7f, 16.7f, 18f, 15f, 18f)
            lineTo(9f, 18f)
            curveTo(7.3f, 18f, 6f, 16.7f, 6f, 15f)
            lineTo(6f, 9f)
            curveTo(6f, 7.3f, 7.3f, 6f, 9f, 6f)
            close()
        }
    }

    val Gps = pfIcon("Gps") {
        stroke {
            moveTo(12f, 2.5f)
            curveTo(17.2f, 2.5f, 21.5f, 6.8f, 21.5f, 12f)
            curveTo(21.5f, 17.2f, 17.2f, 21.5f, 12f, 21.5f)
            curveTo(6.8f, 21.5f, 2.5f, 17.2f, 2.5f, 12f)
            curveTo(2.5f, 6.8f, 6.8f, 2.5f, 12f, 2.5f)
            close()
        }
        stroke { moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f) }
        solid { moveTo(12f, 9.6f); curveTo(13.3f, 9.6f, 14.4f, 10.7f, 14.4f, 12f); curveTo(14.4f, 13.3f, 13.3f, 14.4f, 12f, 14.4f); curveTo(10.7f, 14.4f, 9.6f, 13.3f, 9.6f, 12f); curveTo(9.6f, 10.7f, 10.7f, 9.6f, 12f, 9.6f); close() }
    }

    val Route = pfIcon("Route") {
        stroke {
            moveTo(6f, 4.5f)
            curveTo(7.4f, 4.5f, 8.5f, 5.6f, 8.5f, 7f)
            curveTo(8.5f, 8.4f, 7.4f, 9.5f, 6f, 9.5f)
            curveTo(4.6f, 9.5f, 3.5f, 8.4f, 3.5f, 7f)
            curveTo(3.5f, 5.6f, 4.6f, 4.5f, 6f, 4.5f)
            close()
        }
        stroke {
            moveTo(18f, 14.5f)
            curveTo(19.4f, 14.5f, 20.5f, 15.6f, 20.5f, 17f)
            curveTo(20.5f, 18.4f, 19.4f, 19.5f, 18f, 19.5f)
            curveTo(16.6f, 19.5f, 15.5f, 18.4f, 15.5f, 17f)
            curveTo(15.5f, 15.6f, 16.6f, 14.5f, 18f, 14.5f)
            close()
        }
        stroke {
            moveTo(6f, 9.5f); lineTo(6f, 13f)
            curveTo(6f, 15.2f, 7.8f, 17f, 10f, 17f)
            lineTo(18f, 17f); lineTo(18f, 14.5f)
        }
    }

    val Mountain = pfIcon("Mountain") {
        stroke { moveTo(2.5f, 19f); lineTo(9f, 7.5f); lineTo(13.5f, 15f); lineTo(16.5f, 10.5f); lineTo(21.5f, 19f); close() }
    }

    val Notifications = pfIcon("Notifications") {
        stroke {
            moveTo(6.5f, 10.5f)
            curveTo(6.5f, 7.5f, 9f, 5f, 12f, 5f)
            curveTo(15f, 5f, 17.5f, 7.5f, 17.5f, 10.5f)
            lineTo(17.5f, 14.5f)
            lineTo(19.5f, 17.5f)
            lineTo(4.5f, 17.5f)
            lineTo(6.5f, 14.5f)
            close()
        }
        stroke { moveTo(10f, 20.2f); lineTo(14f, 20.2f) }
    }

    val Plus = pfIcon("Plus") {
        stroke { moveTo(12f, 5f); lineTo(12f, 19f) }
        stroke { moveTo(5f, 12f); lineTo(19f, 12f) }
    }

    val Close = pfIcon("Close") {
        stroke { moveTo(6f, 6f); lineTo(18f, 18f) }
        stroke { moveTo(18f, 6f); lineTo(6f, 18f) }
    }

    val Alert = pfIcon("Alert") {
        stroke { moveTo(12f, 4f); lineTo(21f, 19.5f); lineTo(3f, 19.5f); close() }
        stroke { moveTo(12f, 9.5f); lineTo(12f, 14f) }
        stroke { moveTo(12f, 16.6f); lineTo(12.01f, 16.6f) }
    }

    val Offline = pfIcon("Offline") {
        stroke { moveTo(3.5f, 3.5f); lineTo(20.5f, 20.5f) }
        stroke { moveTo(6.5f, 10.5f); curveTo(8.4f, 9f, 10.1f, 8.4f, 12f, 8.4f); curveTo(13.9f, 8.4f, 15.6f, 9f, 17.5f, 10.5f) }
        stroke { moveTo(9.2f, 13.6f); curveTo(10.5f, 12.7f, 11.2f, 12.4f, 12f, 12.4f); curveTo(12.8f, 12.4f, 13.5f, 12.7f, 14.8f, 13.6f) }
        stroke { moveTo(12f, 17.6f); lineTo(12.01f, 17.6f) }
    }

    val Refresh = pfIcon("Refresh") {
        stroke { moveTo(20f, 12f); curveTo(20f, 7.6f, 16.4f, 4f, 12f, 4f); curveTo(9.4f, 4f, 7.1f, 5.2f, 5.6f, 7.1f) }
        stroke { moveTo(4f, 3.5f); lineTo(4f, 9f); lineTo(9.5f, 9f) }
        stroke { moveTo(4f, 12f); curveTo(4f, 16.4f, 7.6f, 20f, 12f, 20f); curveTo(14.6f, 20f, 16.9f, 18.8f, 18.4f, 16.9f) }
        stroke { moveTo(20f, 20.5f); lineTo(20f, 15f); lineTo(14.5f, 15f) }
    }

    val Edit = pfIcon("Edit") {
        stroke {
            moveTo(4f, 20f); lineTo(4.8f, 16.2f); lineTo(15.8f, 5.2f)
            curveTo(16.6f, 4.4f, 17.9f, 4.4f, 18.7f, 5.2f)
            lineTo(18.8f, 5.3f)
            curveTo(19.6f, 6.1f, 19.6f, 7.4f, 18.8f, 8.2f)
            lineTo(7.8f, 19.2f)
            close()
        }
        stroke { moveTo(14.2f, 6.8f); lineTo(17.2f, 9.8f) }
    }

    val HeartRate = pfIcon("HeartRate") {
        stroke {
            moveTo(12f, 19.2f)
            curveTo(12f, 19.2f, 4.4f, 14.2f, 4.4f, 9.2f)
            curveTo(4.4f, 6.8f, 6.3f, 4.8f, 8.7f, 4.8f)
            curveTo(10.2f, 4.8f, 11.4f, 5.6f, 12f, 6.8f)
            curveTo(12.6f, 5.6f, 13.8f, 4.8f, 15.3f, 4.8f)
            curveTo(17.7f, 4.8f, 19.6f, 6.8f, 19.6f, 9.2f)
            curveTo(19.6f, 14.2f, 12f, 19.2f, 12f, 19.2f)
            close()
        }
        stroke { moveTo(6.2f, 12.2f); lineTo(9.2f, 12.2f); lineTo(10.6f, 9.4f); lineTo(13f, 15f); lineTo(14.4f, 12.2f); lineTo(17.8f, 12.2f) }
    }

    val Eyes = pfIcon("Eyes") {
        stroke {
            moveTo(2.5f, 12f)
            curveTo(4.6f, 8f, 8f, 6f, 12f, 6f)
            curveTo(16f, 6f, 19.4f, 8f, 21.5f, 12f)
            curveTo(19.4f, 16f, 16f, 18f, 12f, 18f)
            curveTo(8f, 18f, 4.6f, 16f, 2.5f, 12f)
            close()
        }
        stroke {
            moveTo(12f, 9.2f)
            curveTo(13.5f, 9.2f, 14.8f, 10.4f, 14.8f, 12f)
            curveTo(14.8f, 13.6f, 13.5f, 14.8f, 12f, 14.8f)
            curveTo(10.5f, 14.8f, 9.2f, 13.6f, 9.2f, 12f)
            curveTo(9.2f, 10.4f, 10.5f, 9.2f, 12f, 9.2f)
            close()
        }
    }

    val Filter = pfIcon("Filter") {
        stroke { moveTo(3.5f, 5.5f); lineTo(20.5f, 5.5f); lineTo(14f, 13f); lineTo(14f, 20f); lineTo(10f, 17.5f); lineTo(10f, 13f); close() }
    }

    val Sort = pfIcon("Sort") {
        stroke { moveTo(4f, 7f); lineTo(20f, 7f) }
        stroke { moveTo(7f, 12f); lineTo(17f, 12f) }
        stroke { moveTo(10f, 17f); lineTo(14f, 17f) }
    }

    /** Convenience list used by the debug catalog and by design-parity checks. */
    val all: List<ImageVector> = listOf(
        Home, Stats, Sessions, Settings, ChevronRight, ChevronLeft, ChevronDown, ArrowLeft,
        Run, Hike, Walk, Bike, Activity, Heart, Flame, Steps, Distance, Calendar, Clock, Moon,
        Target, Trophy, Lock, Check, CheckCircle, Search, Bell, Shield, Ruler, Palette, Globe,
        Watch, Download, Info, Logout, Play, Pause, Stop, Gps, Route, Mountain, Plus, Close,
        Alert, Offline, Refresh, Edit, HeartRate, Eyes, Filter, Sort,
    )
}

/** Colour helper so callers keep the accent discipline in one place. */
val PfIcons.tint: Color get() = PfColors.TextPrimary
