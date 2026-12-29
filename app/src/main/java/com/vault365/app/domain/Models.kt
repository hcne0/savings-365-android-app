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
    REMAINING("Remaining"),
    COMPLETED("Completed"),
    HIGH_VALUE("Rs. 300+")
}

@Immutable
data class SavingsTile(
    val dayIndex: Int,
    val amountPkr: Int,
    val tierNumber: Int,
    val isCompleted: Boolean,
    val completedAtMillis: Long?,
    val isHighValue: Boolean
)

@Immutable
data class TierSection(
    val tierNumber: Int,
    val startDay: Int,
    val endDay: Int,
    val headerTitle: String,
    val rangeLabel: String,
    val completedInTier: Int,
    val totalInTier: Int,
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
    val completedAtMillis: Long,
    val isHighValue: Boolean
)

@Immutable
data class MatchAmountResult(
    val targetAmount: Int,
    val selectedTiles: List<SavingsTile>,
    val matchedTotal: Int,
    val leftoverAmount: Int,
    val isExactMatch: Boolean
)
