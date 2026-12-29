package com.vault365.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vault365.app.domain.GridFilter
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.SavingsTile
import com.vault365.app.domain.TierSection
import com.vault365.app.ui.VaultUiState
import com.vault365.app.ui.theme.VaultTheme
import kotlinx.coroutines.launch

@Composable
fun SavingsGridScreen(
    uiState: VaultUiState,
    gridState: LazyGridState,
    onFilterSelected: (GridFilter) -> Unit,
    onTileTap: (SavingsTile) -> Unit,
    onTileLongPress: (SavingsTile) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    val scope = rememberCoroutineScope()

    val isHeroCollapsed by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 }
    }

    val animatedSavedPkr by animateIntAsState(
        targetValue = uiState.totalSavedPkr,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "rollingTotalSaved"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progressFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "heroProgressFraction"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 104.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Item 0: Collapsible Hero Progress Card (respects status bar inset)
            item(
                key = "hero_progress_card",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "hero"
            ) {
                Box(modifier = Modifier.statusBarsPadding()) {
                    HeroProgressCard(
                        animatedSavedPkr = animatedSavedPkr,
                        goalPkr = uiState.goalPkr,
                        remainingPkr = uiState.remainingPkr,
                        completedCount = uiState.completedCount,
                        progressFraction = animatedProgress,
                        progressPercent = uiState.progressPercent,
                        currentStreak = uiState.currentStreak,
                        savingsMode = uiState.savingsMode
                    )
                }
            }

            // Item 1: Horizontally scrollable Filter Pill Row
            item(
                key = "filter_pill_row",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "filters"
            ) {
                FilterPillRow(
                    selectedFilter = uiState.selectedFilter,
                    completedCount = uiState.completedCount,
                    highValueRemainingCount = uiState.highValueRemainingCount,
                    onFilterSelected = onFilterSelected
                )
            }

            if (uiState.tierSections.isEmpty()) {
                item(
                    key = "empty_filter_state",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "empty"
                ) {
                    EmptyFilterCard(
                        filter = uiState.selectedFilter,
                        onResetFilter = { onFilterSelected(GridFilter.ALL) }
                    )
                }
            } else {
                uiState.tierSections.forEach { section ->
                    item(
                        key = "tier_header_${section.tierNumber}",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = "tier_header"
                    ) {
                        TierSectionHeader(
                            section = section,
                            savingsMode = uiState.savingsMode
                        )
                    }

                    items(
                        items = section.tiles,
                        key = { tile -> tile.dayIndex },
                        contentType = { "savings_tile" }
                    ) { tile ->
                        SavingsTileItem(
                            tile = tile,
                            onTap = { onTileTap(tile) },
                            onLongPress = { onTileLongPress(tile) }
                        )
                    }
                }
            }
        }

        // Pinned compact sticky header when Hero Card collapses out of view
        AnimatedVisibility(
            visible = isHeroCollapsed,
            enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            CollapsedHeroBar(
                animatedSavedPkr = animatedSavedPkr,
                goalPkr = uiState.goalPkr,
                completedCount = uiState.completedCount,
                progressFraction = animatedProgress,
                progressPercent = uiState.progressPercent,
                onScrollToTop = {
                    scope.launch { gridState.animateScrollToItem(0) }
                }
            )
        }
    }
}

@Composable
private fun HeroProgressCard(
    animatedSavedPkr: Int,
    goalPkr: Int,
    remainingPkr: Int,
    completedCount: Int,
    progressFraction: Float,
    progressPercent: Int,
    currentStreak: Int,
    savingsMode: SavingsMode
) {
    val colors = VaultTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(22.dp))
            .padding(20.dp)
    ) {
        // Top Bar: Brand + Mode & Streak badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "VAULT 365",
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.accent
                )
                Text(
                    text = if (savingsMode == SavingsMode.ROUNDED_TENS) {
                        "2027 Challenge • Rounded 10s"
                    } else {
                        "2027 Challenge • Exact 1–365"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            // Current daily streak badge
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (currentStreak > 0) colors.highValueSurface else colors.surfaceVariant
                    )
                    .border(
                        width = 1.dp,
                        color = if (currentStreak > 0) colors.highValueBorder else colors.border,
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Daily streak",
                    tint = if (currentStreak > 0) colors.highValue else colors.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (currentStreak > 0) {
                        "${currentStreak}d streak"
                    } else {
                        "0d streak"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (currentStreak > 0) colors.highValue else colors.textMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Animated rolling PKR total
        Text(
            text = SavingsMath.formatPkr(animatedSavedPkr),
            style = MaterialTheme.typography.displaySmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "of ${SavingsMath.formatPkr(goalPkr)} goal",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textMuted
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Sleek horizontal progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.progressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.accentSoft)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.accent
                    )
                }
                Text(
                    text = "$completedCount / ${SavingsMath.TOTAL_DAYS} Days Completed",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = colors.textPrimary
                )
            }

            Text(
                text = "${SavingsMath.formatPkr(remainingPkr)} left",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun CollapsedHeroBar(
    animatedSavedPkr: Int,
    goalPkr: Int,
    completedCount: Int,
    progressFraction: Float,
    progressPercent: Int,
    onScrollToTop: () -> Unit
) {
    val colors = VaultTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.96f))
            .clickable(onClick = onScrollToTop)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = SavingsMath.formatPkr(animatedSavedPkr),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = "/ ${SavingsMath.formatNumber(goalPkr)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$completedCount/365 • $progressPercent%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.accent
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Scroll to top",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(colors.progressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                    .height(3.dp)
                    .background(colors.accent)
            )
        }
    }
}

@Composable
private fun FilterPillRow(
    selectedFilter: GridFilter,
    completedCount: Int,
    highValueRemainingCount: Int,
    onFilterSelected: (GridFilter) -> Unit
) {
    val colors = VaultTheme.colors
    val haptic = LocalHapticFeedback.current

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(GridFilter.entries, key = { it.name }) { filter ->
            val isSelected = filter == selectedFilter
            val isHighValueFilter = filter == GridFilter.HIGH_VALUE

            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected && isHighValueFilter -> colors.highValue
                    isSelected -> colors.accent
                    isHighValueFilter -> colors.highValueSurface
                    else -> colors.surface
                },
                animationSpec = tween(180),
                label = "filterBg"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isSelected && isHighValueFilter -> colors.highValue
                    isSelected -> colors.accent
                    isHighValueFilter -> colors.highValueBorder
                    else -> colors.border
                },
                animationSpec = tween(180),
                label = "filterBorder"
            )
            val contentColor = when {
                isSelected && isHighValueFilter -> colors.onAccent
                isSelected -> colors.onAccent
                isHighValueFilter -> colors.highValue
                else -> colors.textPrimary
            }

            val badgeText = when (filter) {
                GridFilter.ALL -> null
                GridFilter.REMAINING -> "${SavingsMath.TOTAL_DAYS - completedCount}"
                GridFilter.COMPLETED -> "$completedCount"
                GridFilter.HIGH_VALUE -> if (highValueRemainingCount > 0) "$highValueRemainingCount" else null
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(50))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFilterSelected(filter)
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isHighValueFilter && !isSelected) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.highValue)
                    )
                }
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isSelected) contentColor.copy(alpha = 0.85f) else colors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun TierSectionHeader(
    section: TierSection,
    savingsMode: SavingsMode
) {
    val colors = VaultTheme.colors
    val isTierComplete = section.completedInTier == section.totalInTier
    val isHighValueTier = if (savingsMode == SavingsMode.ROUNDED_TENS) {
        section.tierNumber * 10 >= SavingsMath.HIGH_VALUE_THRESHOLD_PKR
    } else {
        section.endDay >= SavingsMath.HIGH_VALUE_THRESHOLD_PKR
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isHighValueTier && !isTierComplete) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.highValue)
                )
            }
            Text(
                text = section.headerTitle,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            Text(
                text = section.rangeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textMuted
            )
        }

        // Mini completion pill (e.g. 4/10)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isTierComplete) colors.accentSoft else colors.surface)
                .border(
                    width = 1.dp,
                    color = if (isTierComplete) colors.accent.copy(alpha = 0.55f) else colors.border,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isTierComplete) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tier completed",
                    tint = colors.accent,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = "${section.completedInTier}/${section.totalInTier}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isTierComplete) colors.accent else colors.textMuted
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavingsTileItem(
    tile: SavingsTile,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val colors = VaultTheme.colors
    val haptic = LocalHapticFeedback.current

    // Crisp spring pop ONLY when a tile actually transitions unchecked -> checked (not on 90Hz scroll reuse)
    val scaleAnim = remember(tile.dayIndex) { Animatable(1f) }
    var wasCompleted by remember(tile.dayIndex) { mutableStateOf(tile.isCompleted) }

    LaunchedEffect(tile.isCompleted) {
        if (tile.isCompleted && !wasCompleted) {
            scaleAnim.snapTo(0.84f)
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        wasCompleted = tile.isCompleted
    }

    val containerColor = when {
        tile.isCompleted -> colors.accent
        tile.isHighValue -> colors.highValueSurface
        else -> colors.surface
    }
    val borderColor = when {
        tile.isCompleted -> colors.accent
        tile.isHighValue -> colors.highValueBorder
        else -> colors.border
    }
    val borderWidth = if (!tile.isCompleted && tile.isHighValue) 1.25.dp else 1.dp
    val amountColor = when {
        tile.isCompleted -> colors.onAccent
        tile.isHighValue -> colors.highValue
        else -> colors.textPrimary
    }
    val microLabelColor = when {
        tile.isCompleted -> colors.onAccent.copy(alpha = 0.72f)
        else -> colors.textMuted
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = {
                    if (!tile.isCompleted) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onTap()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        // Subtle top-left micro-label: #351
        Text(
            text = "#${tile.dayIndex}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = microLabelColor,
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart)
        )

        // Top-right completed checkmark or subtle high-value indicator
        if (tile.isCompleted) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = colors.onAccent,
                modifier = Modifier
                    .size(13.dp)
                    .align(Alignment.TopEnd)
            )
        } else if (tile.isHighValue) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp, end = 1.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.highValue)
                    .align(Alignment.TopEnd)
            )
        }

        // Main bold PKR amount
        Text(
            text = tile.amountPkr.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                fontFeatureSettings = "tnum"
            ),
            color = amountColor,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
        )
    }
}

@Composable
private fun EmptyFilterCard(
    filter: GridFilter,
    onResetFilter: () -> Unit
) {
    val colors = VaultTheme.colors
    val (title, subtitle) = when (filter) {
        GridFilter.COMPLETED -> "No tiles saved yet" to "Tap any tile on the grid or use Match Amount to log your first 2027 deposit."
        GridFilter.REMAINING -> "All 365 tiles completed!" to "Every single day of your 2027 savings vault is locked in."
        GridFilter.HIGH_VALUE -> "No Rs. 300+ tiles found" to "Switch back to All to browse all 365 tiles."
        GridFilter.ALL -> "Nothing to show" to "Tap below to view all tiles."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        if (filter != GridFilter.ALL) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onResetFilter,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(text = "Show All Tiles", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
