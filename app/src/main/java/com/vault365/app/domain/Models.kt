package com.vault365.app.domain

import androidx.compose.runtime.Immutable

enum class SavingsMode {
    ROUNDED_TENS,
    EXACT
}

enum class ThemeMode {
    DARK_SAGE,
    LIGHT_SAGE
}

enum class GridFilter(val label: String) {
    ALL("All"),
    REMAINING("Left"),
    COMPLETED("Done")
}

@Immutable
data class SavingsTile(
    val dayIndex: Int,
    val amountPkr: Int,
    val tierNumber: Int,
    val isCompleted: Boolean,
    val completedAtMillis: Long?
)

/** A quiet group of up to 10 consecutive days, labelled only by its range (e.g. `1–10`). */
@Immutable
data class TierSection(
    val tierNumber: Int,
    val label: String,
    val tiles: List<SavingsTile>
)

@Immutable
data class MonthlyBreakdownItem(
    val key: String,
    val label: String,
    val shortLabel: String,
    val totalPkr: Int,
    val tileCount: Int,
    val isPreChallenge: Boolean = false
)

enum class PaceStatus {
    BEFORE_START,
    HEAD_START,
    AHEAD,
    ON_TRACK,
    BEHIND,
    COMPLETED,
    CHALLENGE_ENDED
}

@Immutable
data class PaceReport(
    val status: PaceStatus,
    val statusLabel: String,
    val headline: String,
    val detail: String,
    val dayOfChallenge: Int,
    val expectedDaysByToday: Int,
    val daysDelta: Int,
    val avgDailySavingsPkr: Int,
    val requiredDailyAvgPkr: Int,
    val remainingCalendarDays: Int
)

@Immutable
data class ActivityLogEntry(
    val dayIndex: Int,
    val amountPkr: Int,
    val completedAtMillis: Long
)

@Immutable
data class MatchAmountResult(
    val targetAmount: Int,
    val selectedTiles: List<SavingsTile>,
    val matchedTotal: Int,
    val leftoverAmount: Int,
    val isExactMatch: Boolean
)
