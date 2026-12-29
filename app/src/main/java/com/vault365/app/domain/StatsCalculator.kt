package com.vault365.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

object StatsCalculator {

    private val challengeStart = LocalDate.of(SavingsMath.CHALLENGE_YEAR, Month.JANUARY, 1)
    private val challengeEnd = LocalDate.of(SavingsMath.CHALLENGE_YEAR, Month.DECEMBER, 31)

    fun calculateCurrentStreak(
        completedAtMillisList: List<Long>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (completedAtMillisList.isEmpty()) return 0
        val activeDates = completedAtMillisList
            .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
            .toHashSet()

        val anchor = when {
            activeDates.contains(today) -> today
            activeDates.contains(today.minusDays(1)) -> today.minusDays(1)
            else -> return 0
        }

        var streak = 0
        var cursor = anchor
        while (activeDates.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun calculateLongestStreak(
        completedAtMillisList: List<Long>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (completedAtMillisList.isEmpty()) return 0
        val sortedDates = completedAtMillisList
            .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
            .distinct()
            .sorted()

        var best = 1
        var current = 1
        for (i in 1 until sortedDates.size) {
            if (ChronoUnit.DAYS.between(sortedDates[i - 1], sortedDates[i]) == 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    fun calculatePaceReport(
        completedCount: Int,
        totalSavedPkr: Int,
        goalPkr: Int,
        completedAtMillisList: List<Long>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PaceReport {
        val remainingPkr = (goalPkr - totalSavedPkr).coerceAtLeast(0)

        if (completedCount >= SavingsMath.TOTAL_DAYS) {
            val activeDays = completedAtMillisList
                .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
                .distinct()
                .size
                .coerceAtLeast(1)
            val avg = (totalSavedPkr.toDouble() / activeDays).roundToInt()
            return PaceReport(
                status = PaceStatus.COMPLETED,
                statusLabel = "Goal Complete",
                headline = "All 365 days locked in!",
                detail = "You completed the entire 2027 savings goal of ${SavingsMath.formatPkr(goalPkr)}.",
                dayOfChallenge = if (today.year == SavingsMath.CHALLENGE_YEAR) today.dayOfYear else SavingsMath.TOTAL_DAYS,
                expectedDaysByToday = SavingsMath.TOTAL_DAYS,
                daysDelta = 0,
                avgDailySavingsPkr = avg,
                requiredDailyAvgPkr = 0,
                remainingCalendarDays = 0
            )
        }

        // Before 2027 starts
        if (today.isBefore(challengeStart)) {
            val daysUntilStart = ChronoUnit.DAYS.between(today, challengeStart).toInt()
            val activeDays = completedAtMillisList
                .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
                .distinct()
                .size
            val avgDaily = if (activeDays > 0) (totalSavedPkr.toDouble() / activeDays).roundToInt() else 0
            val requiredDaily = ceil(remainingPkr.toDouble() / SavingsMath.TOTAL_DAYS).toInt()
            return if (completedCount > 0) {
                PaceReport(
                    status = PaceStatus.HEAD_START,
                    statusLabel = "Head Start",
                    headline = "+$completedCount ${pluralize(completedCount, "day")} ahead of 2027",
                    detail = "Challenge starts in $daysUntilStart ${pluralize(daysUntilStart, "day")} • ${SavingsMath.formatPkr(totalSavedPkr)} already banked.",
                    dayOfChallenge = 0,
                    expectedDaysByToday = 0,
                    daysDelta = completedCount,
                    avgDailySavingsPkr = avgDaily,
                    requiredDailyAvgPkr = requiredDaily,
                    remainingCalendarDays = SavingsMath.TOTAL_DAYS
                )
            } else {
                PaceReport(
                    status = PaceStatus.BEFORE_START,
                    statusLabel = "Starts Jan 1, 2027",
                    headline = "$daysUntilStart ${pluralize(daysUntilStart, "day")} until kickoff",
                    detail = "Clear a few high-value Rs. 300+ tiles early or start fresh on Jan 1.",
                    dayOfChallenge = 0,
                    expectedDaysByToday = 0,
                    daysDelta = 0,
                    avgDailySavingsPkr = 0,
                    requiredDailyAvgPkr = requiredDaily,
                    remainingCalendarDays = SavingsMath.TOTAL_DAYS
                )
            }
        }

        // After 2027 ended
        if (today.isAfter(challengeEnd)) {
            val avgDaily = (totalSavedPkr.toDouble() / SavingsMath.TOTAL_DAYS).roundToInt()
            val remainingTiles = SavingsMath.TOTAL_DAYS - completedCount
            return PaceReport(
                status = PaceStatus.CHALLENGE_ENDED,
                statusLabel = "2027 Wrap-Up",
                headline = "$completedCount / ${SavingsMath.TOTAL_DAYS} days saved",
                detail = "$remainingTiles ${pluralize(remainingTiles, "tile")} (${SavingsMath.formatPkr(remainingPkr)}) left to finish the vault.",
                dayOfChallenge = SavingsMath.TOTAL_DAYS,
                expectedDaysByToday = SavingsMath.TOTAL_DAYS,
                daysDelta = completedCount - SavingsMath.TOTAL_DAYS,
                avgDailySavingsPkr = avgDaily,
                requiredDailyAvgPkr = remainingPkr,
                remainingCalendarDays = 0
            )
        }

        // During 2027 (day 1..365)
        val dayOfYear = today.dayOfYear.coerceIn(1, SavingsMath.TOTAL_DAYS)
        val daysDelta = completedCount - dayOfYear
        val remainingCalendarDays = (SavingsMath.TOTAL_DAYS - dayOfYear).coerceAtLeast(1)
        val avgDailySavings = (totalSavedPkr.toDouble() / dayOfYear).roundToInt()
        val requiredDailyAvg = if (remainingPkr == 0) 0 else ceil(remainingPkr.toDouble() / remainingCalendarDays).toInt()
        val linearExpectedPkr = ((goalPkr.toLong() * dayOfYear) / SavingsMath.TOTAL_DAYS).toInt()
        val pkrDelta = totalSavedPkr - linearExpectedPkr

        val (status, statusLabel, headline, detail) = when {
            daysDelta > 0 -> Quad(
                PaceStatus.AHEAD,
                "Ahead of Pace",
                "+$daysDelta ${pluralize(daysDelta, "day")} ahead of schedule",
                "Day $dayOfYear of 365 • ${formatSignedPkr(pkrDelta)} vs linear target."
            )
            daysDelta == 0 -> Quad(
                PaceStatus.ON_TRACK,
                "On Track",
                "Right on 2027 pace",
                "Day $dayOfYear of 365 • ${formatSignedPkr(pkrDelta)} vs linear target."
            )
            else -> {
                val behind = abs(daysDelta)
                Quad(
                    PaceStatus.BEHIND,
                    "Behind Pace",
                    "$behind ${pluralize(behind, "day")} behind schedule",
                    "Day $dayOfYear of 365 • ${SavingsMath.formatPkr(remainingPkr)} left across $remainingCalendarDays ${pluralize(remainingCalendarDays, "day")}."
                )
            }
        }

        return PaceReport(
            status = status,
            statusLabel = statusLabel,
            headline = headline,
            detail = detail,
            dayOfChallenge = dayOfYear,
            expectedDaysByToday = dayOfYear,
            daysDelta = daysDelta,
            avgDailySavingsPkr = avgDailySavings,
            requiredDailyAvgPkr = requiredDailyAvg,
            remainingCalendarDays = remainingCalendarDays
        )
    }

    fun calculateMonthlyBreakdown(
        completedTiles: List<SavingsTile>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MonthlyBreakdownItem> {
        val sumsByMonth = IntArray(12)
        val countsByMonth = IntArray(12)
        var preChallengeSum = 0
        var preChallengeCount = 0
        var postChallengeSum = 0
        var postChallengeCount = 0

        for (tile in completedTiles) {
            val ts = tile.completedAtMillis ?: continue
            val date = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate()
            when {
                date.year == SavingsMath.CHALLENGE_YEAR -> {
                    val mIdx = date.monthValue - 1
                    sumsByMonth[mIdx] += tile.amountPkr
                    countsByMonth[mIdx]++
                }
                date.year < SavingsMath.CHALLENGE_YEAR -> {
                    preChallengeSum += tile.amountPkr
                    preChallengeCount++
                }
                else -> {
                    postChallengeSum += tile.amountPkr
                    postChallengeCount++
                }
            }
        }

        val items = mutableListOf<MonthlyBreakdownItem>()
        if (preChallengeCount > 0) {
            items.add(
                MonthlyBreakdownItem(
                    key = "pre_2027",
                    label = "Pre-2027 Head Start",
                    shortLabel = "Early",
                    totalPkr = preChallengeSum,
                    tileCount = preChallengeCount,
                    isPreChallenge = true
                )
            )
        }

        for (m in 1..12) {
            val month = Month.of(m)
            items.add(
                MonthlyBreakdownItem(
                    key = "2027_$m",
                    label = "${month.getDisplayName(TextStyle.FULL, Locale.US)} 2027",
                    shortLabel = month.getDisplayName(TextStyle.SHORT, Locale.US),
                    totalPkr = sumsByMonth[m - 1],
                    tileCount = countsByMonth[m - 1],
                    isPreChallenge = false
                )
            )
        }

        if (postChallengeCount > 0) {
            items.add(
                MonthlyBreakdownItem(
                    key = "post_2027",
                    label = "Post-2027 Catch-Up",
                    shortLabel = "2028+",
                    totalPkr = postChallengeSum,
                    tileCount = postChallengeCount,
                    isPreChallenge = false
                )
            )
        }
        return items
    }

    private fun pluralize(count: Int, singular: String): String =
        if (count == 1) singular else "${singular}s"

    private fun formatSignedPkr(delta: Int): String = when {
        delta > 0 -> "+${SavingsMath.formatPkr(delta)}"
        delta < 0 -> "-${SavingsMath.formatPkr(abs(delta))}"
        else -> "Rs. 0"
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
