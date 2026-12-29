package com.vault365.app

import com.vault365.app.data.backup.BackupSerializer
import com.vault365.app.data.local.CompletedTileEntity
import com.vault365.app.domain.GridFilter
import com.vault365.app.domain.MatchAmountSolver
import com.vault365.app.domain.PaceStatus
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.StatsCalculator
import com.vault365.app.domain.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class VaultCoreUnitTest {

    @Test
    fun roundedTensGoalMatchesExact68450() {
        val total = (1..365).sumOf { SavingsMath.amountForDay(it, SavingsMode.ROUNDED_TENS) }
        assertEquals(68_450, total)
        assertEquals(SavingsMath.GOAL_ROUNDED_TENS_PKR, total)
        assertEquals(10, SavingsMath.amountForDay(1, SavingsMode.ROUNDED_TENS))
        assertEquals(10, SavingsMath.amountForDay(10, SavingsMode.ROUNDED_TENS))
        assertEquals(20, SavingsMath.amountForDay(11, SavingsMode.ROUNDED_TENS))
        assertEquals(360, SavingsMath.amountForDay(351, SavingsMode.ROUNDED_TENS))
        assertEquals(360, SavingsMath.amountForDay(360, SavingsMode.ROUNDED_TENS))
        assertEquals(370, SavingsMath.amountForDay(361, SavingsMode.ROUNDED_TENS))
        assertEquals(370, SavingsMath.amountForDay(365, SavingsMode.ROUNDED_TENS))
    }

    @Test
    fun exactModeGoalMatchesExact66795() {
        val total = (1..365).sumOf { SavingsMath.amountForDay(it, SavingsMode.EXACT) }
        assertEquals(66_795, total)
        assertEquals(SavingsMath.GOAL_EXACT_PKR, total)
    }

    @Test
    fun builds37TiersWith5DaysInFinalTier() {
        val tiles = SavingsMath.buildAllTiles(emptyMap(), SavingsMode.ROUNDED_TENS)
        val sections = SavingsMath.buildTierSections(tiles, SavingsMode.ROUNDED_TENS, GridFilter.ALL)
        assertEquals(37, sections.size)
        assertEquals(10, sections.first().tiles.size)
        assertEquals(5, sections.last().tiles.size)
        assertEquals("Tier 01 • Rs. 10", sections.first().headerTitle)
        assertEquals("Tier 37 • Rs. 370", sections.last().headerTitle)
    }

    @Test
    fun matchAmountPrioritizesHighestValueTilesAndFindsExactSum() {
        val allTiles = SavingsMath.buildAllTiles(emptyMap(), SavingsMode.ROUNDED_TENS)

        // For Rs. 500, highest tile is 370 (#365) + 130 (#130) = 500
        val res500 = MatchAmountSolver.findBestMatch(allTiles, 500, SavingsMode.ROUNDED_TENS)
        assertTrue(res500.isExactMatch)
        assertEquals(500, res500.matchedTotal)
        assertEquals(listOf(370, 130), res500.selectedTiles.map { it.amountPkr })

        // For Rs. 1000, highest combination is 370 + 370 + 260 = 1000
        val res1000 = MatchAmountSolver.findBestMatch(allTiles, 1000, SavingsMode.ROUNDED_TENS)
        assertTrue(res1000.isExactMatch)
        assertEquals(1000, res1000.matchedTotal)
        assertEquals(listOf(370, 370, 260), res1000.selectedTiles.map { it.amountPkr })
    }

    @Test
    fun matchAmountFindsExactMatchWhenTopGreedyWouldUndershoot() {
        // Only tiles: 370, 360, 140, 120. Target = 500.
        // Greedy would pick 370 + 120 = 490, but optimal DP must find 360 + 140 = 500!
        val allTiles = SavingsMath.buildAllTiles(emptyMap(), SavingsMode.ROUNDED_TENS)
        val subset = listOf(
            allTiles[364], // #365 -> 370
            allTiles[359], // #360 -> 360
            allTiles[139], // #140 -> 140
            allTiles[119]  // #120 -> 120
        )
        val result = MatchAmountSolver.findBestMatch(subset, 500, SavingsMode.ROUNDED_TENS)
        assertTrue(result.isExactMatch)
        assertEquals(500, result.matchedTotal)
        assertEquals(listOf(360, 140), result.selectedTiles.map { it.amountPkr })
    }

    @Test
    fun matchAmountHandlesLargeExactModeTarget() {
        val allExact = SavingsMath.buildAllTiles(emptyMap(), SavingsMode.EXACT)
        val result = MatchAmountSolver.findBestMatch(allExact, 15_000, SavingsMode.EXACT)
        assertTrue(result.isExactMatch)
        assertEquals(15_000, result.matchedTotal)
        assertEquals(result.selectedTiles.map { it.dayIndex }.distinct().size, result.selectedTiles.size)
    }

    @Test
    fun streakAndPaceCalculatorBehaveAccuratelyAcrossDates() {
        val zone = ZoneOffset.UTC
        val day1 = LocalDate.of(2027, 1, 10).atStartOfDay(zone).toInstant().toEpochMilli()
        val day2 = LocalDate.of(2027, 1, 11).atStartOfDay(zone).toInstant().toEpochMilli()
        val day3 = LocalDate.of(2027, 1, 12).atStartOfDay(zone).toInstant().toEpochMilli()

        // Logged through Jan 12; checking on Jan 13 (yesterday forgiving streak = 3)
        val streak = StatsCalculator.calculateCurrentStreak(
            completedAtMillisList = listOf(day1, day2, day3),
            today = LocalDate.of(2027, 1, 13),
            zoneId = zone
        )
        assertEquals(3, streak)

        val paceAhead = StatsCalculator.calculatePaceReport(
            completedCount = 20,
            totalSavedPkr = 4_500,
            goalPkr = SavingsMath.GOAL_ROUNDED_TENS_PKR,
            completedAtMillisList = listOf(day1, day2, day3),
            today = LocalDate.of(2027, 1, 15),
            zoneId = zone
        )
        assertEquals(PaceStatus.AHEAD, paceAhead.status)
        assertEquals(5, paceAhead.daysDelta)
    }

    @Test
    fun backupSerializerRoundTripAndValidation() {
        val sampleTiles = listOf(
            CompletedTileEntity(dayIndex = 1, completedAtMillis = 1_798_761_600_000L),
            CompletedTileEntity(dayIndex = 365, completedAtMillis = 1_798_848_000_000L)
        )
        val raw = BackupSerializer.encode(
            savingsMode = SavingsMode.EXACT,
            themeMode = ThemeMode.LIGHT_SAGE,
            tiles = sampleTiles,
            exportedAtMillis = 1_798_900_000_000L
        )
        val decoded = BackupSerializer.decode(raw).getOrThrow()
        assertEquals(SavingsMode.EXACT, decoded.savingsMode)
        assertEquals(ThemeMode.LIGHT_SAGE, decoded.themeMode)
        assertEquals(sampleTiles, decoded.tiles)

        val invalidResult = BackupSerializer.decode("""{"schemaVersion":1,"exportedAtMillis":1,"savingsMode":"EXACT","themeMode":"DARK_SAGE","completedTiles":[{"dayIndex":999,"completedAtMillis":1}]}""")
        assertFalse(invalidResult.isSuccess)
    }
}
