package com.vault365.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vault365.app.domain.GridFilter
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsTile
import com.vault365.app.domain.TierSection
import com.vault365.app.ui.components.SlimTopBar
import com.vault365.app.ui.components.keyTick
import com.vault365.app.ui.theme.VaultTheme

@Composable
fun SavingsGridScreen(
    sections: List<TierSection>,
    selectedFilter: GridFilter,
    gridState: LazyGridState,
    onBack: () -> Unit,
    onFilterSelected: (GridFilter) -> Unit,
    onTileTap: (SavingsTile) -> Unit,
    onTileLongPress: (SavingsTile) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val firstTier = sections.firstOrNull()?.tierNumber

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        SlimTopBar(onBack = onBack) {
            InlineFilter(selected = selectedFilter, onSelect = onFilterSelected)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = 24.dp + navBottom
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sections.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                    Text(
                        text = when (selectedFilter) {
                            GridFilter.COMPLETED -> "Nothing saved yet"
                            GridFilter.REMAINING -> "All ${SavingsMath.TOTAL_DAYS} days completed"
                            GridFilter.ALL -> ""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp)
                    )
                }
            }

            sections.forEach { section ->
                item(
                    key = "tier_${section.tierNumber}",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "header"
                ) {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(
                            start = 2.dp,
                            top = if (section.tierNumber == firstTier) 4.dp else 14.dp
                        )
                    )
                }
                items(
                    items = section.tiles,
                    key = { tile -> tile.dayIndex },
                    contentType = { "tile" }
                ) { tile ->
                    GridTile(
                        tile = tile,
                        onTap = { onTileTap(tile) },
                        onLongPress = { onTileLongPress(tile) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineFilter(
    selected: GridFilter,
    onSelect: (GridFilter) -> Unit
) {
    val colors = VaultTheme.colors
    val view = LocalView.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        GridFilter.entries.forEachIndexed { index, filter ->
            if (index > 0) {
                Text(text = "·", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
            val isSelected = filter == selected
            val color by animateColorAsState(
                targetValue = if (isSelected) colors.textPrimary else colors.textMuted,
                animationSpec = tween(160),
                label = "filter_${filter.name}"
            )
            Text(
                text = filter.label,
                style = MaterialTheme.typography.bodyMedium,
                color = color,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Tab) {
                        if (!isSelected) {
                            view.keyTick()
                            onSelect(filter)
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridTile(
    tile: SavingsTile,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val colors = VaultTheme.colors
    val view = LocalView.current
    val fill by animateColorAsState(
        targetValue = if (tile.isCompleted) colors.completedFill else colors.surface,
        animationSpec = tween(220),
        label = "tileFill"
    )
    val textColor by animateColorAsState(
        targetValue = if (tile.isCompleted) colors.completedText else colors.tileText,
        animationSpec = tween(220),
        label = "tileText"
    )

    // Gentle pop only on a real unchecked -> saved transition (not on scroll recycling).
    val scale = remember(tile.dayIndex) { Animatable(1f) }
    var wasCompleted by remember(tile.dayIndex) { mutableStateOf(tile.isCompleted) }
    LaunchedEffect(tile.isCompleted) {
        if (tile.isCompleted && !wasCompleted) {
            scale.snapTo(0.9f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        wasCompleted = tile.isCompleted
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .combinedClickable(
                onClickLabel = if (tile.isCompleted) "Show details" else "Mark saved",
                onLongClickLabel = "Show details",
                onLongClick = onLongPress,
                onClick = {
                    if (!tile.isCompleted) view.keyTick()
                    onTap()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tile.amountPkr.toString(),
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            maxLines = 1
        )
    }
}
