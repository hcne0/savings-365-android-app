package com.vault365.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vault365.app.domain.ActivityLogEntry
import com.vault365.app.domain.MonthlyBreakdownItem
import com.vault365.app.domain.PaceReport
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.ThemeMode
import com.vault365.app.ui.VaultUiState
import com.vault365.app.ui.components.SlimTopBar
import com.vault365.app.ui.components.keyTick
import com.vault365.app.ui.theme.VaultTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val activityTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US)
private const val COLLAPSED_ACTIVITY_COUNT = 6

@Composable
fun StatsAndBackupScreen(
    uiState: VaultUiState,
    onBack: () -> Unit,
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
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        SlimTopBar(onBack = onBack, title = "Stats")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 32.dp + navBottom
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            item(key = "summary") {
                SummarySection(
                    totalSavedPkr = uiState.totalSavedPkr,
                    goalPkr = uiState.goalPkr,
                    remainingPkr = uiState.remainingPkr,
                    completedCount = uiState.completedCount,
                    progressFraction = uiState.progressFraction,
                    progressPercent = uiState.progressPercent
                )
            }
            item(key = "pace") {
                PaceSection(
                    paceReport = uiState.paceReport,
                    currentStreak = uiState.currentStreak,
                    longestStreak = uiState.longestStreak
                )
            }
            item(key = "monthly") {
                MonthlySection(items = uiState.monthlyBreakdown)
            }
            item(key = "activity") {
                ActivitySection(
                    entries = uiState.recentActivity,
                    showAll = showAllActivity,
                    onToggleShowAll = { showAllActivity = !showAllActivity },
                    onEntryClick = onActivityItemClick
                )
            }
            item(key = "settings") {
                SettingsSection(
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
private fun SummarySection(
    totalSavedPkr: Int,
    goalPkr: Int,
    remainingPkr: Int,
    completedCount: Int,
    progressFraction: Float,
    progressPercent: Int
) {
    val colors = VaultTheme.colors
    val animatedTotal by animateIntAsState(
        targetValue = totalSavedPkr,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "statsTotal"
    )
    val animatedFraction by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "statsProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = SavingsMath.formatPkr(animatedTotal),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )
        Text(
            text = "of ${SavingsMath.formatPkr(goalPkr)} · $progressPercent%",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        ThinBar(
            fraction = animatedFraction,
            color = colors.accent,
            track = colors.surface,
            height = 4.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "$completedCount / ${SavingsMath.TOTAL_DAYS} days",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.tileText,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${SavingsMath.formatPkr(remainingPkr)} left",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textMuted
            )
        }
    }
}

@Composable
private fun PaceSection(
    paceReport: PaceReport,
    currentStreak: Int,
    longestStreak: Int
) {
    val colors = VaultTheme.colors
    Section(label = "2027 pace", trailing = paceReport.statusLabel) {
        Text(
            text = paceReport.headline,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = paceReport.detail,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Metric(
                label = "Avg / day",
                value = SavingsMath.formatPkr(paceReport.avgDailySavingsPkr),
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = "Need / day",
                value = SavingsMath.formatPkr(paceReport.requiredDailyAvgPkr),
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = "Streak · best",
                value = "${currentStreak}d · ${longestStreak}d",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = VaultTheme.colors
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun MonthlySection(items: List<MonthlyBreakdownItem>) {
    val colors = VaultTheme.colors
    val maxMonthPkr = remember(items) { items.maxOfOrNull { it.totalPkr }?.coerceAtLeast(1) ?: 1 }
    val totalPkr = remember(items) { items.sumOf { it.totalPkr } }

    Section(label = "Monthly", trailing = SavingsMath.formatPkr(totalPkr)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEach { month ->
                key(month.key) {
                    val target = if (month.totalPkr > 0) {
                        (month.totalPkr.toFloat() / maxMonthPkr).coerceIn(0.04f, 1f)
                    } else {
                        0f
                    }
                    val fraction by animateFloatAsState(
                        targetValue = target,
                        animationSpec = tween(400, easing = FastOutSlowInEasing),
                        label = "month_${month.key}"
                    )
                    val hasValue = month.totalPkr > 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = month.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasValue) colors.tileText else colors.textMuted,
                            modifier = Modifier.width(48.dp)
                        )
                        ThinBar(
                            fraction = fraction,
                            color = if (month.isPreChallenge) colors.textMuted else colors.accent.copy(alpha = 0.8f),
                            track = colors.background,
                            height = 6.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (hasValue) SavingsMath.formatNumber(month.totalPkr) else "—",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (hasValue) colors.tileText else colors.textMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(64.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivitySection(
    entries: List<ActivityLogEntry>,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onEntryClick: (Int) -> Unit
) {
    val colors = VaultTheme.colors
    val visible = if (showAll) entries else entries.take(COLLAPSED_ACTIVITY_COUNT)

    Section(label = "Recent activity", trailing = if (entries.isEmpty()) null else "${entries.size}") {
        if (entries.isEmpty()) {
            Text(
                text = "Saved tiles will appear here with their timestamps.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
        } else {
            visible.forEachIndexed { index, entry ->
                key(entry.dayIndex) {
                    val timeLabel = remember(entry.completedAtMillis) {
                        if (entry.completedAtMillis > 0L) {
                            Instant.ofEpochMilli(entry.completedAtMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(activityTimeFormatter)
                        } else {
                            "Saved offline"
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClickLabel = "Show details") { onEntryClick(entry.dayIndex) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${entry.dayIndex}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                        Text(
                            text = SavingsMath.formatPkr(entry.amountPkr),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.completedText
                        )
                    }
                    if (index < visible.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = colors.divider)
                    }
                }
            }
            if (entries.size > COLLAPSED_ACTIVITY_COUNT) {
                TextButton(
                    onClick = onToggleShowAll,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (showAll) "Show less" else "Show all",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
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
    Section(label = "Settings") {
        SettingLabel("Savings mode")
        SegmentedChoice(
            options = listOf(
                "Rounded 10s" to SavingsMath.formatPkr(SavingsMath.GOAL_ROUNDED_TENS_PKR),
                "Exact 1–365" to SavingsMath.formatPkr(SavingsMath.GOAL_EXACT_PKR)
            ),
            selectedIndex = if (savingsMode == SavingsMode.ROUNDED_TENS) 0 else 1,
            onSelect = { index ->
                onSelectSavingsMode(if (index == 0) SavingsMode.ROUNDED_TENS else SavingsMode.EXACT)
            }
        )
        Spacer(modifier = Modifier.height(20.dp))

        SettingLabel("Theme")
        SegmentedChoice(
            options = listOf("Dark" to "OLED calm", "Light" to "Daylight"),
            selectedIndex = if (themeMode == ThemeMode.DARK_SAGE) 0 else 1,
            onSelect = { index ->
                onSelectThemeMode(if (index == 0) ThemeMode.DARK_SAGE else ThemeMode.LIGHT_SAGE)
            }
        )
        Spacer(modifier = Modifier.height(20.dp))

        SettingLabel("Backup")
        Text(
            text = "Export or restore tiles, timestamps and preferences as JSON.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlatButton(text = "Export JSON", onClick = onExportBackupClick, modifier = Modifier.weight(1f))
            FlatButton(text = "Import JSON", onClick = onImportBackupClick, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(20.dp))

        FlatButton(
            text = "Reset challenge",
            onClick = onRequestReset,
            enabled = completedCount > 0,
            contentColor = colors.danger,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = VaultTheme.colors.textPrimary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SegmentedChoice(
    options: List<Pair<String, String>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val colors = VaultTheme.colors
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.background)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, (title, subtitle) ->
            val selected = index == selectedIndex
            val background by animateColorAsState(
                targetValue = if (selected) colors.completedFill else Color.Transparent,
                animationSpec = tween(180),
                label = "segment_$index"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(background)
                    .clickable(role = Role.RadioButton) {
                        if (!selected) {
                            view.keyTick()
                            onSelect(index)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) colors.completedText else colors.tileText
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun FlatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = Color.Unspecified
) {
    val colors = VaultTheme.colors
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) contentColor.takeOrElse { colors.textPrimary } else colors.textMuted.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun ThinBar(
    fraction: Float,
    color: Color,
    track: Color,
    height: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun Section(
    label: String,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = VaultTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                modifier = Modifier.weight(1f)
            )
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.textMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .padding(16.dp),
            content = content
        )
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
        containerColor = colors.surfaceRaised,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textMuted,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(text = "Reset challenge?", style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Text(
                text = "This clears all $completedCount saved tiles (${SavingsMath.formatPkr(totalSavedPkr)}) " +
                    "on this device. Export a JSON backup first if you want a copy.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Reset", style = MaterialTheme.typography.labelLarge, color = colors.danger)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
        }
    )
}
