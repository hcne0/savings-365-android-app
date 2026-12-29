package com.vault365.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vault365.app.domain.ActivityLogEntry
import com.vault365.app.domain.MonthlyBreakdownItem
import com.vault365.app.domain.PaceReport
import com.vault365.app.domain.PaceStatus
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import com.vault365.app.ui.VaultUiState
import com.vault365.app.ui.theme.VaultTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val activityDateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.US)

@Composable
fun StatsAndBackupScreen(
    uiState: VaultUiState,
    onSelectSavingsMode: (SavingsMode) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onRequestReset: () -> Unit,
    onDismissReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onActivityItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    var showAllActivity by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen Header
        item(key = "stats_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Stats & Backup",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "2027 pace insights, monthly progress, and offline data controls",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }

        // 1. 2027 Pace Tracker
        item(key = "pace_tracker") {
            PaceTrackerCard(
                paceReport = uiState.paceReport,
                currentStreak = uiState.currentStreak,
                longestStreak = uiState.longestStreak
            )
        }

        // 2. Monthly Breakdown
        item(key = "monthly_breakdown") {
            MonthlyBreakdownCard(
                items = uiState.monthlyBreakdown,
                totalSavedPkr = uiState.totalSavedPkr
            )
        }

        // 3. Recent Activity Log
        item(key = "recent_activity") {
            RecentActivityCard(
                entries = uiState.recentActivity,
                showAll = showAllActivity,
                onToggleShowAll = { showAllActivity = !showAllActivity },
                onEntryClick = onActivityItemClick
            )
        }

        // 4. Settings & Data Safety
        item(key = "settings_and_backup") {
            SettingsAndBackupCard(
                savingsMode = uiState.savingsMode,
                themeMode = uiState.themeMode,
                completedCount = uiState.completedCount,
                onSelectSavingsMode = onSelectSavingsMode,
                onSelectThemeMode = onSelectThemeMode,
                onExportBackupClick = onExportBackupClick,
                onImportBackupClick = onImportBackupClick,
                onRequestReset = onRequestReset
            )
        }
    }

    if (uiState.isResetDialogOpen) {
        ResetChallengeDialog(
            completedCount = uiState.completedCount,
            totalSavedPkr = uiState.totalSavedPkr,
            onDismiss = onDismissReset,
            onConfirm = onConfirmReset
        )
    }
}

@Composable
private fun PaceTrackerCard(
    paceReport: PaceReport,
    currentStreak: Int,
    longestStreak: Int
) {
    val colors = VaultTheme.colors
    val isPositiveStatus = paceReport.status in setOf(
        PaceStatus.AHEAD,
        PaceStatus.ON_TRACK,
        PaceStatus.HEAD_START,
        PaceStatus.COMPLETED
    )
    val badgeBg = when (paceReport.status) {
        PaceStatus.BEHIND -> colors.highValueSurface
        PaceStatus.CHALLENGE_ENDED -> colors.surfaceVariant
        PaceStatus.BEFORE_START -> colors.surfaceVariant
        else -> colors.accentSoft
    }
    val badgeBorder = when (paceReport.status) {
        PaceStatus.BEHIND -> colors.highValueBorder
        PaceStatus.CHALLENGE_ENDED, PaceStatus.BEFORE_START -> colors.border
        else -> colors.accent.copy(alpha = 0.5f)
    }
    val badgeTextColor = when (paceReport.status) {
        PaceStatus.BEHIND -> colors.highValue
        PaceStatus.CHALLENGE_ENDED, PaceStatus.BEFORE_START -> colors.textMuted
        else -> colors.accent
    }

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = if (isPositiveStatus) colors.accent else colors.highValue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "2027 Pace Tracker",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = paceReport.statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgeTextColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = paceReport.headline,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = paceReport.detail,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricMiniTile(
                label = "Avg / Day",
                value = SavingsMath.formatPkr(paceReport.avgDailySavingsPkr),
                valueColor = colors.accent,
                modifier = Modifier.weight(1f)
            )
            MetricMiniTile(
                label = "Need / Day",
                value = SavingsMath.formatPkr(paceReport.requiredDailyAvgPkr),
                valueColor = if (paceReport.requiredDailyAvgPkr > paceReport.avgDailySavingsPkr && paceReport.requiredDailyAvgPkr > 0) {
                    colors.highValue
                } else {
                    colors.textPrimary
                },
                modifier = Modifier.weight(1f)
            )
            MetricMiniTile(
                label = "Streak / Best",
                value = "${currentStreak}d / ${longestStreak}d",
                valueColor = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricMiniTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonthlyBreakdownCard(
    items: List<MonthlyBreakdownItem>,
    totalSavedPkr: Int
) {
    val colors = VaultTheme.colors
    val maxMonthPkr = remember(items) { items.maxOfOrNull { it.totalPkr }?.coerceAtLeast(1) ?: 1 }

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "2027 Monthly Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = SavingsMath.formatPkr(totalSavedPkr),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = colors.accent
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Total PKR logged per month in current mode",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { monthItem ->
                val targetFraction = if (monthItem.totalPkr > 0) {
                    (monthItem.totalPkr.toFloat() / maxMonthPkr.toFloat()).coerceIn(0.05f, 1f)
                } else {
                    0f
                }
                val barFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(420, easing = FastOutSlowInEasing),
                    label = "monthBar_${monthItem.key}"
                )
                val barColor = if (monthItem.isPreChallenge) colors.highValue else colors.accent

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = monthItem.shortLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (monthItem.totalPkr > 0) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (monthItem.isPreChallenge) {
                            colors.highValue
                        } else if (monthItem.totalPkr > 0) {
                            colors.textPrimary
                        } else {
                            colors.textMuted
                        },
                        modifier = Modifier.width(40.dp)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.progressTrack)
                    ) {
                        if (barFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barFraction)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(barColor)
                            )
                        }
                    }

                    Text(
                        text = if (monthItem.totalPkr > 0) {
                            SavingsMath.formatPkr(monthItem.totalPkr)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (monthItem.totalPkr > 0) FontWeight.SemiBold else FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (monthItem.totalPkr > 0) colors.textPrimary else colors.textMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(78.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentActivityCard(
    entries: List<ActivityLogEntry>,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onEntryClick: (Int) -> Unit
) {
    val colors = VaultTheme.colors
    val visibleEntries = if (showAll) entries else entries.take(8)

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Recent Activity",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = "${entries.size} logged",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.textMuted
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "No deposits logged yet. Completed tiles will appear here with exact timestamps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        } else {
            Column {
                visibleEntries.forEachIndexed { index, entry ->
                    val formattedTime = remember(entry.completedAtMillis) {
                        if (entry.completedAtMillis > 0L) {
                            Instant.ofEpochMilli(entry.completedAtMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(activityDateFormatter)
                        } else {
                            "Saved offline"
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEntryClick(entry.dayIndex) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (entry.isHighValue) colors.highValueSurface else colors.accentSoft
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (entry.isHighValue) colors.highValue else colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Day #${entry.dayIndex}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textPrimary
                                )
                                if (entry.isHighValue) {
                                    Text(
                                        text = "300+",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.highValue,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.highValueSurface)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }

                        Text(
                            text = SavingsMath.formatPkr(entry.amountPkr),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.accent
                        )
                    }

                    if (index < visibleEntries.lastIndex) {
                        HorizontalDivider(color = colors.border.copy(alpha = 0.6f))
                    }
                }

                if (entries.size > 8) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = onToggleShowAll,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (showAll) "Show Less" else "Show All (${entries.size})",
                            color = colors.accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsAndBackupCard(
    savingsMode: SavingsMode,
    themeMode: ThemeMode,
    completedCount: Int,
    onSelectSavingsMode: (SavingsMode) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    onRequestReset: () -> Unit
) {
    val colors = VaultTheme.colors
    val haptic = LocalHapticFeedback.current

    SectionCard {
        Text(
            text = "Settings & Data Safety",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Savings Mode Toggle
        Text(
            text = "Savings Mode",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary
        )
        Text(
            text = "Switching recalculates totals without losing completed tiles.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SegmentedOptionCard(
                title = "Rounded 10s",
                subtitle = "Rs. 68,450",
                selected = savingsMode == SavingsMode.ROUNDED_TENS,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectSavingsMode(SavingsMode.ROUNDED_TENS)
                },
                modifier = Modifier.weight(1f)
            )
            SegmentedOptionCard(
                title = "Exact 1–365",
                subtitle = "Rs. 66,795",
                selected = savingsMode == SavingsMode.EXACT,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectSavingsMode(SavingsMode.EXACT)
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Theme Toggle
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeOptionCard(
                title = "Dark Sage",
                subtitle = "OLED Default",
                selected = themeMode == ThemeMode.DARK_SAGE,
                isDarkIcon = true,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectThemeMode(ThemeMode.DARK_SAGE)
                },
                modifier = Modifier.weight(1f)
            )
            ThemeOptionCard(
                title = "Light Sage",
                subtitle = "Daylight",
                selected = themeMode == ThemeMode.LIGHT_SAGE,
                isDarkIcon = false,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectThemeMode(ThemeMode.LIGHT_SAGE)
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = colors.border)
        Spacer(modifier = Modifier.height(16.dp))

        // JSON Backup Export / Import
        Text(
            text = "Offline JSON Backup",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary
        )
        Text(
            text = "Save or restore all tiles, timestamps, and preferences via Files.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onExportBackupClick,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentSoft,
                    contentColor = colors.accent
                ),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Export JSON", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onImportBackupClick,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.textPrimary
                ),
                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                    brush = SolidColor(colors.border)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Import JSON", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Reset Challenge
        OutlinedButton(
            onClick = onRequestReset,
            enabled = completedCount > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.danger,
                disabledContentColor = colors.textMuted.copy(alpha = 0.5f)
            ),
            border = ButtonDefaults.outlinedButtonBorder(enabled = completedCount > 0).copy(
                brush = SolidColor(
                    if (completedCount > 0) colors.danger.copy(alpha = 0.45f) else colors.border
                )
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Reset Challenge", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SegmentedOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accentSoft else colors.background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accent else colors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) colors.accent else colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textMuted
        )
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    isDarkIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accentSoft else colors.background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.accent else colors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isDarkIcon) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
            contentDescription = null,
            tint = if (selected) colors.accent else colors.textMuted,
            modifier = Modifier.size(18.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.accent else colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun ResetChallengeDialog(
    completedCount: Int,
    totalSavedPkr: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = VaultTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textMuted,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Reset 2027 Challenge?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "This will permanently clear all $completedCount completed tiles (${SavingsMath.formatPkr(totalSavedPkr)}) on this device. Export a JSON backup first if you want a copy.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = Color.White
                )
            ) {
                Text(text = "Reset All", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = colors.textPrimary)
            }
        }
    )
}

@Composable
private fun SectionCard(
    content: @Composable () -> Unit
) {
    val colors = VaultTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        content()
    }
}
