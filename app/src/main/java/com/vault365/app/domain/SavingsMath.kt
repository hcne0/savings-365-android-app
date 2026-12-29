package com.vault365.app.domain

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil

object SavingsMath {
    const val TOTAL_DAYS = 365
    const val TOTAL_TIERS = 37
    const val CHALLENGE_YEAR = 2027
    const val GOAL_ROUNDED_TENS_PKR = 68_450
    const val GOAL_EXACT_PKR = 66_795

    fun amountForDay(dayIndex: Int, mode: SavingsMode): Int {
        require(dayIndex in 1..TOTAL_DAYS) { "dayIndex must be in 1..$TOTAL_DAYS, was $dayIndex" }
        return when (mode) {
            SavingsMode.ROUNDED_TENS -> ceil(dayIndex / 10.0).toInt() * 10
            SavingsMode.EXACT -> dayIndex
        }
    }

    fun goalForMode(mode: SavingsMode): Int = when (mode) {
        SavingsMode.ROUNDED_TENS -> GOAL_ROUNDED_TENS_PKR
        SavingsMode.EXACT -> GOAL_EXACT_PKR
    }

    fun tierForDay(dayIndex: Int): Int {
        require(dayIndex in 1..TOTAL_DAYS) { "dayIndex must be in 1..$TOTAL_DAYS, was $dayIndex" }
        return ((dayIndex - 1) / 10) + 1
    }

    fun buildAllTiles(
        completedTimestampsByDay: Map<Int, Long>,
        mode: SavingsMode
    ): List<SavingsTile> {
        return List(TOTAL_DAYS) { index ->
            val dayIndex = index + 1
            val completedAt = completedTimestampsByDay[dayIndex]
            SavingsTile(
                dayIndex = dayIndex,
                amountPkr = amountForDay(dayIndex, mode),
                tierNumber = tierForDay(dayIndex),
                isCompleted = completedAt != null,
                completedAtMillis = completedAt
            )
        }
    }

    fun buildTierSections(
        allTiles: List<SavingsTile>,
        filter: GridFilter
    ): List<TierSection> {
        val result = ArrayList<TierSection>(TOTAL_TIERS)
        for (tier in 1..TOTAL_TIERS) {
            val startDay = (tier - 1) * 10 + 1
            val endDay = minOf(tier * 10, TOTAL_DAYS)
            val tierTiles = allTiles.subList(startDay - 1, endDay)
            val filteredTiles = when (filter) {
                GridFilter.ALL -> tierTiles
                GridFilter.REMAINING -> tierTiles.filter { !it.isCompleted }
                GridFilter.COMPLETED -> tierTiles.filter { it.isCompleted }
            }
            if (filteredTiles.isEmpty()) continue
            result.add(
                TierSection(
                    tierNumber = tier,
                    label = "$startDay–$endDay",
                    tiles = filteredTiles
                )
            )
        }
        return result
    }

    fun formatNumber(amount: Int): String {
        return NumberFormat.getIntegerInstance(Locale.US).format(amount)
    }

    fun formatPkr(amount: Int): String {
        return "Rs. ${formatNumber(amount)}"
    }
}
