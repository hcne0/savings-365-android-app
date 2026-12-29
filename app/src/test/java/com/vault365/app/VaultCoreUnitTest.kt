package com.vault365.app

import com.vault365.app.data.VaultRepository
import com.vault365.app.data.backup.BackupSerializer
import com.vault365.app.data.local.CompletedTileDao
import com.vault365.app.data.local.CompletedTileEntity
import com.vault365.app.data.preferences.PreferencesStore
import com.vault365.app.data.preferences.UserPreferences
import com.vault365.app.domain.CommitBatch
import com.vault365.app.domain.GridFilter
import com.vault365.app.domain.KeypadPreview
import com.vault365.app.domain.KeypadPreviewFormatter
import com.vault365.app.domain.MatchAmountSolver
import com.vault365.app.domain.PaceStatus
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.SavingsTile
import com.vault365.app.domain.StatsCalculator
import com.vault365.app.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class VaultCoreUnitTest {

    // ------------------------------------------------------------------ Savings math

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
        val sections = SavingsMath.buildTierSections(tiles, GridFilter.ALL)
        assertEquals(37, sections.size)
        assertEquals(10, sections.first().tiles.size)
        assertEquals(5, sections.last().tiles.size)
        assertEquals("1–10", sections.first().label)
        assertEquals("361–365", sections.last().label)
    }

    @Test
    fun gridFiltersSplitLeftAndDone() {
        val tiles = SavingsMath.buildAllTiles(mapOf(1 to 1L, 2 to 1L, 365 to 1L), SavingsMode.ROUNDED_TENS)
        val done = SavingsMath.buildTierSections(tiles, GridFilter.COMPLETED)
        val left = SavingsMath.buildTierSections(tiles, GridFilter.REMAINING)
        assertEquals(listOf(1, 2, 365), done.flatMap { s -> s.tiles.map { it.dayIndex } })
        assertEquals(362, left.sumOf { it.tiles.size })
        assertEquals(listOf("All", "Left", "Done"), GridFilter.entries.map { it.label })
    }

    // ------------------------------------------------------------------ Match solver

    @Test
    fun matchAmountPrioritizesHighestValueTilesAndFindsExactSum() {
        val allTiles = SavingsMath.buildAllTiles(emptyMap(), SavingsMode.ROUNDED_TENS)

        val res500 = MatchAmountSolver.findBestMatch(allTiles, 500, SavingsMode.ROUNDED_TENS)
        assertTrue(res500.isExactMatch)
        assertEquals(500, res500.matchedTotal)
        assertEquals(listOf(370, 130), res500.selectedTiles.map { it.amountPkr })

        val res1000 = MatchAmountSolver.findBestMatch(allTiles, 1000, SavingsMode.ROUNDED_TENS)
        assertTrue(res1000.isExactMatch)
        assertEquals(1000, res1000.matchedTotal)
        assertEquals(listOf(370, 370, 260), res1000.selectedTiles.map { it.amountPkr })
    }

    @Test
    fun matchAmountFindsExactMatchWhenTopGreedyWouldUndershoot() {
        // Greedy would pick 370 + 120 = 490; the optimal solver must find 360 + 140 = 500.
        val allTiles = SavingsMath.buildAllTiles(emptyMap(), SavingsMode.ROUNDED_TENS)
        val subset = listOf(allTiles[364], allTiles[359], allTiles[139], allTiles[119])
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

    // ------------------------------------------------------------------ Stats

    @Test
    fun streakAndPaceCalculatorBehaveAccuratelyAcrossDates() {
        val zone = ZoneOffset.UTC
        val day1 = LocalDate.of(2027, 1, 10).atStartOfDay(zone).toInstant().toEpochMilli()
        val day2 = LocalDate.of(2027, 1, 11).atStartOfDay(zone).toInstant().toEpochMilli()
        val day3 = LocalDate.of(2027, 1, 12).atStartOfDay(zone).toInstant().toEpochMilli()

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

    // ------------------------------------------------------------------ Backup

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

        val invalidResult = BackupSerializer.decode(
            """{"schemaVersion":1,"exportedAtMillis":1,"savingsMode":"EXACT","themeMode":"DARK_SAGE","completedTiles":[{"dayIndex":999,"completedAtMillis":1}]}"""
        )
        assertFalse(invalidResult.isSuccess)
    }

    // ------------------------------------------------------------------ Keypad input & live preview

    private fun allUnchecked(mode: SavingsMode = SavingsMode.ROUNDED_TENS): List<SavingsTile> =
        SavingsMath.buildAllTiles(emptyMap(), mode)

    private fun captionFor(
        amount: Int,
        unchecked: List<SavingsTile> = allUnchecked(),
        mode: SavingsMode = SavingsMode.ROUNDED_TENS
    ): String = KeypadPreviewFormatter.caption(KeypadPreviewFormatter.buildPreview(amount, unchecked, mode))

    @Test
    fun keypadInputBlocksLeadingZerosAndCapsAtSixDigits() {
        var input = KeypadPreviewFormatter.appendDigit("", 0)
        assertEquals("", input)
        listOf(1, 2, 3, 4, 5, 6, 7).forEach { input = KeypadPreviewFormatter.appendDigit(input, it) }
        assertEquals("123456", input)
        assertEquals("10", KeypadPreviewFormatter.appendDigit("1", 0))
        assertEquals("12345", KeypadPreviewFormatter.backspace(input))
        assertEquals("", KeypadPreviewFormatter.backspace(""))
    }

    @Test
    fun keypadPreviewSingleTileMatch() {
        assertEquals("Marks 1 tile · Rs. 350", captionFor(350))
        assertEquals("Marks 1 tile · Rs. 42", captionFor(42, allUnchecked(SavingsMode.EXACT), SavingsMode.EXACT))
    }

    @Test
    fun keypadPreviewMultiTileMatchListsHighestFirstAndSummarizes() {
        assertEquals("Marks 2 tiles · Rs. 370 + Rs. 130", captionFor(500))
        assertEquals("Marks 3 tiles · Rs. 370 + Rs. 370 + Rs. 370", captionFor(1_110))
        assertEquals("Marks 4 tiles · Rs. 370 + Rs. 370 + 2 more", captionFor(1_120))
    }

    @Test
    fun keypadPreviewLeftoverRemainder() {
        val preview = KeypadPreviewFormatter.buildPreview(505, allUnchecked(), SavingsMode.ROUNDED_TENS)
        assertTrue(preview is KeypadPreview.Match)
        val result = (preview as KeypadPreview.Match).result
        assertEquals(500, result.matchedTotal)
        assertEquals(5, result.leftoverAmount)
        assertEquals("Matches Rs. 500 · Rs. 5 leftover", KeypadPreviewFormatter.caption(preview))
    }

    @Test
    fun keypadPreviewNoMatchEmptyAndCompletionStates() {
        assertEquals(KeypadPreview.Empty, KeypadPreviewFormatter.buildPreview(0, allUnchecked(), SavingsMode.ROUNDED_TENS))
        assertEquals("", captionFor(0))

        val belowMin = KeypadPreviewFormatter.buildPreview(5, allUnchecked(), SavingsMode.ROUNDED_TENS)
        assertEquals(KeypadPreview.BelowMinimum(10), belowMin)
        assertEquals("Min remaining is Rs. 10", KeypadPreviewFormatter.caption(belowMin))

        val onlyLastDay = allUnchecked().filter { it.dayIndex == 365 }
        assertEquals("Min remaining is Rs. 370", captionFor(100, onlyLastDay))

        assertEquals("All 365 days completed", captionFor(500, emptyList()))
        assertEquals("All 365 days completed", captionFor(0, emptyList()))
    }

    // ------------------------------------------------------------------ Batch commit & undo

    @Test
    fun commitBatchPlanFiltersInvalidDuplicateAndCompletedDays() {
        val batch = CommitBatch.plan(listOf(0, 12, 12, 400, 30, 365), alreadyCompleted = setOf(30), timestampMillis = 42L)
        assertNotNull(batch)
        assertEquals(listOf(12, 365), batch!!.dayIndices)
        assertEquals(42L, batch.committedAtMillis)
        assertNull(CommitBatch.plan(listOf(30), alreadyCompleted = setOf(30), timestampMillis = 1L))

        // Undo only targets tiles still carrying this batch's timestamp (12 was re-saved later).
        assertEquals(listOf(365), batch.undoTargets(mapOf(12 to 99L, 365 to 42L)))
    }

    @Test
    fun repositoryBatchCommitAndUndoRevertsOnlyThatBatch() {
        runBlocking {
            val dao = FakeCompletedTileDao()
            val repository = VaultRepository(dao, FakePreferencesStore())
            dao.upsert(CompletedTileEntity(dayIndex = 5, completedAtMillis = 100L))

            val batch = repository.commitBatch(listOf(365, 130, 5), timestampMillis = 2_000L)
            assertNotNull(batch)
            assertEquals(listOf(365, 130), batch!!.dayIndices)
            assertEquals(listOf(5, 130, 365), dao.getAll().map { it.dayIndex })
            assertEquals(100L, dao.getByDayIndex(5)?.completedAtMillis)
            assertTrue(dao.getAll().filter { it.dayIndex != 5 }.all { it.completedAtMillis == 2_000L })

            assertEquals(2, repository.undoBatch(batch))
            assertEquals(listOf(5), dao.getAll().map { it.dayIndex })
            assertEquals(0, repository.undoBatch(batch))

            assertNull(repository.commitBatch(listOf(5)))
        }
    }

    @Test
    fun repositoryUncheckAndRestoreRoundTrip() {
        runBlocking {
            val dao = FakeCompletedTileDao()
            val repository = VaultRepository(dao, FakePreferencesStore())
            val batch = repository.commitBatch(listOf(42), timestampMillis = 7_000L)!!

            val previous = repository.uncheck(42)
            assertEquals(7_000L, previous)
            assertTrue(dao.getAll().isEmpty())
            assertNull(repository.uncheck(42))

            repository.restoreTile(42, previous!!)
            assertEquals(listOf(CompletedTileEntity(42, 7_000L)), dao.getAll())
            assertEquals(1, repository.undoBatch(batch))
        }
    }

    // ------------------------------------------------------------------ Fakes

    private class FakeCompletedTileDao : CompletedTileDao {
        private val rows = MutableStateFlow<Map<Int, CompletedTileEntity>>(emptyMap())

        override fun observeAll(): Flow<List<CompletedTileEntity>> =
            rows.map { map -> map.values.sortedBy { it.dayIndex } }

        override suspend fun getAll(): List<CompletedTileEntity> = rows.value.values.sortedBy { it.dayIndex }

        override suspend fun getByDayIndex(dayIndex: Int): CompletedTileEntity? = rows.value[dayIndex]

        override suspend fun upsert(tile: CompletedTileEntity) {
            rows.value = rows.value + (tile.dayIndex to tile)
        }

        override suspend fun upsertAll(tiles: List<CompletedTileEntity>) {
            rows.value = rows.value + tiles.associateBy { it.dayIndex }
        }

        override suspend fun deleteByDayIndex(dayIndex: Int) {
            rows.value = rows.value - dayIndex
        }

        override suspend fun deleteByDayIndices(dayIndices: List<Int>) {
            rows.value = rows.value - dayIndices.toSet()
        }

        override suspend fun deleteAll() {
            rows.value = emptyMap()
        }
    }

    private class FakePreferencesStore : PreferencesStore {
        private val state = MutableStateFlow(UserPreferences())
        override val preferencesFlow: Flow<UserPreferences> = state
        override suspend fun getCurrentPreferences(): UserPreferences = state.value
        override suspend fun setSavingsMode(mode: SavingsMode) {
            state.value = state.value.copy(savingsMode = mode)
        }

        override suspend fun setThemeMode(mode: ThemeMode) {
            state.value = state.value.copy(themeMode = mode)
        }
    }
}
