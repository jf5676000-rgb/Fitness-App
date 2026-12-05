package io.pulsefit.feature.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.pulsefit.common.LoadState
import io.pulsefit.designsystem.chart.MiniSparkline
import io.pulsefit.designsystem.components.EmptyState
import io.pulsefit.designsystem.components.PfCard
import io.pulsefit.designsystem.components.PfChip
import io.pulsefit.designsystem.components.pfClickable
import io.pulsefit.designsystem.icons.PfIcons
import io.pulsefit.designsystem.theme.PfColors
import io.pulsefit.designsystem.theme.PfThemeTokens
import io.pulsefit.designsystem.theme.PfType

/**
 * Écran 7 — Séances.
 * Search field under the title, a horizontally scrolling filter row whose labels
 * are always complete, and a paginated list with a mini curve and chevron per row.
 * Bottom padding keeps the last card above the navigation bar.
 */
@Composable
fun SessionsScreen(
    onOpenSession: (String) -> Unit,
    onStartSession: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: SessionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Incremental paging: when the last third of the list is visible, load a page.
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Column(modifier.fillMaxSize().background(PfColors.Background)) {
        Text(
            text = stringResource(R.string.sessions_title).uppercase(),
            style = PfType.overline,
            color = PfColors.TextSecondary,
            modifier = Modifier.padding(start = PfThemeTokens.spacing.l, top = PfThemeTokens.spacing.m),
        )
        Spacer(Modifier.height(8.dp))
        SearchField(
            value = (state as? LoadState.Ready)?.data?.query ?: "",
            onValueChange = viewModel::onQueryChange,
        )
        Spacer(Modifier.height(8.dp))
        val activeFilter = (state as? LoadState.Ready)?.data?.filter ?: SessionFilter.All
        LazyRow(
            contentPadding = PaddingValues(horizontal = PfThemeTokens.spacing.l),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SessionFilter.entries) { filter ->
                PfChip(
                    label = filter.label,
                    selected = filter == activeFilter,
                    onClick = { viewModel.onFilterChange(filter) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        when (val current = state) {
            LoadState.Loading -> io.pulsefit.designsystem.components.SkeletonLoader(lines = 8)
            is LoadState.Error -> EmptyState(
                title = stringResource(R.string.sessions_error_title),
                message = stringResource(R.string.sessions_error_message),
                icon = PfIcons.Alert,
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::retry,
            )
            is LoadState.Empty -> EmptyState(
                title = stringResource(R.string.sessions_empty_title),
                message = stringResource(R.string.sessions_empty_message),
                icon = PfIcons.Sessions,
                actionLabel = stringResource(R.string.sessions_start),
                onAction = onStartSession,
            )
            is LoadState.Ready -> LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(PfThemeTokens.spacing.s),
            ) {
                items(current.data.sessions, key = { it.id }) { session ->
                    SessionCard(session = session, onClick = { onOpenSession(session.id) })
                }
                item("tail") { Spacer(Modifier.height(PfThemeTokens.spacing.xl)) }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .padding(horizontal = PfThemeTokens.spacing.l)
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PfColors.Surface)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(PfIcons.Search, contentDescription = null, tint = PfColors.TextSecondary, modifier = Modifier.width(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = stringResource(R.string.sessions_search_hint),
                    style = PfType.body,
                    color = PfColors.TextDisabled,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = PfType.body.copy(color = PfColors.TextPrimary),
                cursorBrush = SolidColor(PfColors.Accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SessionCard(session: SessionCardUi, onClick: () -> Unit) {
    PfCard(
        modifier = Modifier
            .padding(horizontal = PfThemeTokens.spacing.l)
            .fillMaxWidth()
            .pfClickable(onClickLabel = session.title ?: workoutTypeLabel(session.type), onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = session.title ?: workoutTypeLabel(session.type),
                    style = PfType.body,
                    color = PfColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${session.dateLabel} · ${session.timeLabel}",
                    style = PfType.caption,
                    color = PfColors.TextSecondary,
                    maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(session.distanceLabel, style = PfType.title, color = PfColors.TextPrimary, maxLines = 1)
                Text(session.durationLabel, style = PfType.caption, color = PfColors.TextSecondary)
            }
            Spacer(Modifier.width(10.dp))
            MiniSparkline(
                values = session.sparkline,
                modifier = Modifier.width(52.dp),
                color = PfColors.Accent,
                contentDescription = null,
            )
            Icon(
                PfIcons.ChevronRight,
                contentDescription = null,
                tint = PfColors.TextDisabled,
                modifier = Modifier.padding(start = 6.dp).width(18.dp),
            )
        }
    }
}
