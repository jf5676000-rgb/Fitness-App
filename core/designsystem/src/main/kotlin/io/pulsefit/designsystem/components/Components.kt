@file:OptIn(ExperimentalMaterial3Api::class)

package io.pulsefit.designsystem.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfTheme
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * PulseFit component library. Everything visible in the product is built from
 * these primitives, all themed through [PfTheme] tokens — no stock Material
 * component style is ever exposed to the user.
 */

private val CardShape = RoundedCornerShape(16.dp)
private val ButtonShape = RoundedCornerShape(14.dp)

// --------------------------------------------------------------------------- card

@Composable
fun PfCard(
    modifier: Modifier = Modifier,
    color: Color = PfColors.Surface,
    borderColor: Color = PfColors.Outline,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = CardShape,
        color = color,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

// ------------------------------------------------------------------------ app bars

@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = if (onBack != null) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            PfIconButton(
                icon = PfIcons.ArrowLeft,
                contentDescription = androidx.compose.ui.res.stringResource(io.pulsefit.designsystem.R.string.cd_back),
                onClick = onBack,
                tint = PfColors.TextPrimary,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                style = PfType.overline,
                color = PfColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = PfType.caption,
                    color = PfColors.TextDisabled,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** 48x48 touch target around a 24dp glyph, per the accessibility contract. */
@Composable
fun PfIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PfColors.TextPrimary,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .pfClickable(
                enabled = enabled,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null, // description lives on the parent semantics node
            tint = if (enabled) tint else PfColors.TextDisabled,
            modifier = Modifier.size(24.dp),
        )
    }
}

// ------------------------------------------------------------------------ buttons

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = PfColors.Accent,
            contentColor = PfColors.OnAccent,
            disabledContainerColor = PfColors.AccentDisabled,
            disabledContentColor = PfColors.TextDisabled,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = PfType.body.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        enabled = enabled,
        shape = ButtonShape,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (enabled) PfColors.Outline else PfColors.Outline.copy(alpha = 0.5f),
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PfColors.SurfaceElevated,
            contentColor = PfColors.TextPrimary,
            disabledContentColor = PfColors.TextDisabled,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = PfType.body.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
fun DestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        enabled = enabled,
        shape = ButtonShape,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (enabled) PfColors.Danger else PfColors.Danger.copy(alpha = 0.4f),
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = PfColors.Danger,
            disabledContentColor = PfColors.TextDisabled,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = PfType.body.copy(fontWeight = FontWeight.Medium))
    }
}

// ----------------------------------------------------------------- segmented ctrl

enum class PfPeriod { Day, Week, Month, Year }

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PfColors.Surface)
            .border(1.dp, PfColors.Outline, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) PfColors.Accent else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .semantics {
                        this.selected = selected
                        role = Role.Tab
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = PfType.caption.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                    ),
                    color = if (selected) PfColors.OnAccent else PfColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ date stepper

@Composable
fun DateStepper(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    canGoNext: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PfIconButton(
            icon = PfIcons.ChevronLeft,
            contentDescription = androidx.compose.ui.res.stringResource(io.pulsefit.designsystem.R.string.cd_previous_period),
            onClick = onPrevious,
            tint = PfColors.TextSecondary,
        )
        Text(
            text = label,
            style = PfType.label.copy(fontWeight = FontWeight.SemiBold),
            color = PfColors.TextPrimary,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .minWidth(96.dp)
                .semantics { contentDescription = "Période affichée : $label" },
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        PfIconButton(
            icon = PfIcons.ChevronRight,
            contentDescription = androidx.compose.ui.res.stringResource(io.pulsefit.designsystem.R.string.cd_next_period),
            onClick = onNext,
            enabled = canGoNext,
            tint = PfColors.TextSecondary,
        )
    }
}

private fun Modifier.minWidth(min: Dp) = this.then(androidx.compose.foundation.layout.widthIn(min = min))

// -------------------------------------------------------------------- metric card

@Composable
fun MetricCard(
    label: String,
    value: String,
    unit: String? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    supporting: String? = null,
) {
    val container = if (accent) PfColors.Accent else PfColors.Surface
    val primary = if (accent) PfColors.OnAccent else PfColors.TextPrimary
    val secondary = if (accent) PfColors.OnAccent.copy(alpha = 0.72f) else PfColors.TextSecondary
    PfCard(
        modifier = modifier,
        color = container,
        borderColor = if (accent) PfColors.Accent else PfColors.Outline,
        contentPadding = 16.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label.uppercase(),
                style = PfType.caption.copy(letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = secondary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = PfType.headline,
                color = primary,
                maxLines = 1,
            )
            if (unit != null) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = PfType.caption,
                    color = secondary,
                    modifier = Modifier.padding(bottom = 6.dp),
                    maxLines = 1,
                )
            }
        }
        if (supporting != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = supporting,
                style = PfType.caption,
                color = secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------- stat tile

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    caption: String? = null,
) {
    PfCard(modifier = modifier, contentPadding = 12.dp) {
        Text(
            text = label.uppercase(),
            style = PfType.caption.copy(letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold),
            color = PfColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = value, style = PfType.title, color = PfColors.TextPrimary, maxLines = 1)
            if (unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    modifier = Modifier.padding(bottom = 3.dp),
                    maxLines = 1,
                )
            }
        }
        if (caption != null) {
            Text(
                text = caption,
                style = PfType.caption,
                color = PfColors.TextDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------- list rows

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = PfColors.TextSecondary,
    trailing: @Composable (() -> Unit)? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(
                if (onClick != null) {
                    Modifier.pfClickable(onClickLabel = title, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = PfType.body,
                color = PfColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.width(8.dp))
            Icon(
                PfIcons.ChevronRight,
                contentDescription = null,
                tint = PfColors.TextDisabled,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = PfType.body,
                color = if (enabled) PfColors.TextPrimary else PfColors.TextDisabled,
                maxLines = 2,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 3,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        PfSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

// ------------------------------------------------------------------ progress ring

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    ringSize: Dp = 220.dp,
    strokeWidth: Dp = 10.dp,
    trackColor: Color = PfColors.Outline,
    progressColor: Color = PfColors.Accent,
    content: @Composable () -> Unit = {},
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = PfThemeTokens.motion.long),
        label = "ring",
    )
    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val inset = strokeWidth.toPx() / 2
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokeWidth.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                ),
            )
            if (animated > 0f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = strokeWidth.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    ),
                )
            }
        }
        content()
    }
}

// ------------------------------------------------------------------------- badges

enum class BadgeState { Locked, Unlocked }

@Composable
fun AchievementBadge(
    title: String,
    state: BadgeState,
    modifier: Modifier = Modifier,
    dateLabel: String? = null,
    progressLabel: String? = null,
    progress: Float = 0f,
    onClick: (() -> Unit)? = null,
    contentDescriptionOverride: String? = null,
) {
    val unlocked = state == BadgeState.Unlocked
    val shape = HexagonShape()
    val description = contentDescriptionOverride ?: buildString {
        append(title)
        append(if (unlocked) ", débloqué" else ", verrouillé")
        if (dateLabel != null) append(", $dateLabel")
        if (progressLabel != null) append(", progression $progressLabel")
    }
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = description
            }
            .then(if (onClick != null) Modifier.pfClickable(onClickLabel = description, onClick = onClick) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(shape)
                .background(if (unlocked) PfColors.Accent else PfColors.SurfaceElevated)
                .border(1.dp, if (unlocked) PfColors.Accent else PfColors.Outline, shape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (unlocked) {
                    Icon(
                        PfIcons.Check,
                        contentDescription = null,
                        tint = PfColors.OnAccent,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        PfIcons.Lock,
                        contentDescription = null,
                        tint = PfColors.TextDisabled,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = progressLabel ?: if (unlocked) dateLabel.orEmpty() else "",
                    style = PfType.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = if (unlocked) PfColors.OnAccent else PfColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = PfType.caption,
            color = if (unlocked) PfColors.TextPrimary else PfColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ------------------------------------------------------------------------ badges

@Composable
fun PfBadge(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = PfColors.Accent,
    contentColor: Color = PfColors.OnAccent,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = PfType.caption.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------ section and states

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = PfType.overline,
            color = PfColors.TextSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        action?.invoke()
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = PfIcons.Activity,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(PfColors.SurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = PfColors.TextSecondary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = PfType.title,
            color = PfColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = PfType.body,
            color = PfColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            SecondaryButton(text = actionLabel, onClick = onAction, modifier = Modifier.minWidth(0.dp).then(androidx.compose.foundation.layout.widthIn(max = 260.dp)))
        }
    }
}

@Composable
fun ErrorState(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(PfColors.DangerSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(PfIcons.Alert, contentDescription = null, tint = PfColors.Danger, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = PfType.title, color = PfColors.TextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = PfType.body, color = PfColors.TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        SecondaryButton(text = retryLabel, onClick = onRetry, modifier = Modifier.then(androidx.compose.foundation.layout.widthIn(max = 240.dp)))
    }
}

@Composable
fun PermissionRationale(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    PfCard(modifier = modifier.fillMaxWidth(), color = PfColors.SurfaceElevated) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(PfIcons.Shield, contentDescription = null, tint = PfColors.Warning, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PfType.title, color = PfColors.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(message, style = PfType.body, color = PfColors.TextSecondary)
            }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(text = primaryLabel, onClick = onPrimary)
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSecondary, modifier = Modifier.fillMaxWidth()) {
                Text(secondaryLabel, style = PfType.label, color = PfColors.TextSecondary)
            }
        }
    }
}

// ----------------------------------------------------------------------- skeleton

@Composable
fun SkeletonLoader(
    modifier: Modifier = Modifier,
    lines: Int = 3,
    showHeader: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    Column(modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showHeader) {
            SkeletonBar(widthFraction = 0.45f, height = 28.dp, alpha = alpha)
        }
        repeat(lines) { index ->
            SkeletonBar(
                widthFraction = if (index == lines - 1) 0.65f else 1f,
                height = 16.dp,
                alpha = alpha,
            )
        }
    }
}

@Composable
private fun SkeletonBar(widthFraction: Float, height: Dp, alpha: Float) {
    Box(
        Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .alpha(alpha)
            .background(PfColors.SurfaceElevated)
            .clearAndSetSemantics { },
    )
}

// ------------------------------------------------------------------- misc atoms

@Composable
fun ValueWithUnit(
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    valueStyle: TextStyle = PfType.headline,
    valueColor: Color = PfColors.TextPrimary,
    unitColor: Color = PfColors.TextSecondary,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(value, style = valueStyle, color = valueColor, maxLines = 1)
        Spacer(Modifier.width(4.dp))
        Text(
            unit,
            style = PfType.caption,
            color = unitColor,
            modifier = Modifier.padding(bottom = 4.dp),
            maxLines = 1,
        )
    }
}

/** Offline banner: quiet, non blocking, the app stays fully usable. */
@Composable
fun OfflineBanner(modifier: Modifier = Modifier, text: String = "Hors ligne — vos données restent disponibles") {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(PfColors.WarningSurface)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(PfIcons.Offline, contentDescription = null, tint = PfColors.Warning, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = PfType.caption, color = PfColors.Warning, maxLines = 2)
    }
}

@Composable
fun PfDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(PfColors.Outline))
}

@Composable
fun PfChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) PfColors.Accent else PfColors.Surface)
            .border(1.dp, if (selected) PfColors.Accent else PfColors.Outline, RoundedCornerShape(999.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = PfType.caption.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = 0.6.sp,
            ),
            color = if (selected) PfColors.OnAccent else PfColors.TextSecondary,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------------- switch

@Composable
fun PfSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // Custom switch: no Material default visuals, 44x24 track with 18dp thumb
    // inside a 48dp touch target.
    val trackColor = when {
        !enabled -> PfColors.Outline
        checked -> PfColors.Accent
        else -> PfColors.SurfaceElevated
    }
    val thumbColor = when {
        !enabled -> PfColors.TextDisabled
        checked -> PfColors.OnAccent
        else -> PfColors.TextSecondary
    }
    val offset by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(PfThemeTokens.motion.short),
        label = "switchThumb",
    )
    Box(
        modifier = modifier
            .size(width = 48.dp, height = 48.dp)
            .clip(CircleShape)
            .pfClickable(
                enabled = enabled,
                role = Role.Switch,
                onClickLabel = if (checked) "Désactiver" else "Activer",
                onClick = { onCheckedChange(!checked) },
            )
            .semantics {
                this.role = Role.Switch
                this.contentDescription = if (checked) "Activé" else "Désactivé"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 44.dp, height = 24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor)
                .border(1.dp, if (checked) PfColors.Accent else PfColors.Outline, RoundedCornerShape(999.dp)),
        )
        Row(
            Modifier
                .size(width = 44.dp, height = 24.dp)
                .padding(horizontal = 3.dp),
            horizontalArrangement = if (checked) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(thumbColor))
        }
    }
}

// --------------------------------------------------------------- press feedback

@Composable
fun Modifier.pfClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha by animateFloatAsState(if (pressed) 0.72f else 1f, tween(90), label = "press")
    return this
        .alpha(alpha)
        .clickable(
            enabled = enabled,
            role = role,
            onClickLabel = onClickLabel,
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
        )
}

// -------------------------------------------------------------------------- preview

@Preview(name = "Components dark", backgroundColor = 0xFF000000, showBackground = true, widthDp = 412, heightDp = 900)
@Composable
private fun ComponentsPreview() {
    PfTheme {
        Column(Modifier.fillMaxSize().background(PfColors.Background).padding(16.dp)) {
            AppTopBar(title = "Détails", onBack = {})
            Spacer(Modifier.height(8.dp))
            SegmentedControl(listOf("JOUR", "SEMAINE", "MOIS", "ANNÉE"), 0, {})
            Spacer(Modifier.height(8.dp))
            DateStepper("05/12", {}, {})
            Spacer(Modifier.height(8.dp))
            MetricCard("Calories", "612", "kcal", accent = true)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Pas", "11 324", Modifier.weight(1f))
                StatTile("Distance", "8,2", Modifier.weight(1f), unit = "km")
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Démarrer une séance", {})
            Spacer(Modifier.height(8.dp))
            DestructiveButton("Se déconnecter", {})
        }
    }
}
