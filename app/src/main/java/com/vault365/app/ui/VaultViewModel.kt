package com.vault365.app.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vault365.app.data.VaultRepository
import com.vault365.app.data.local.CompletedTileEntity
import com.vault365.app.data.preferences.UserPreferences
import com.vault365.app.domain.ActivityLogEntry
import com.vault365.app.domain.CommitBatch
import com.vault365.app.domain.GridFilter
import com.vault365.app.domain.KeypadPreview
import com.vault365.app.domain.KeypadPreviewFormatter
import com.vault365.app.domain.MonthlyBreakdownItem
import com.vault365.app.domain.PaceReport
import com.vault365.app.domain.PaceStatus
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.SavingsTile
import com.vault365.app.domain.StatsCalculator
import com.vault365.app.domain.ThemeMode
import com.vault365.app.domain.TierSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class VaultScreen {
    KEYPAD,
    GRID,
    STATS
}

sealed interface UndoAction {
    data class RevertBatch(val batch: CommitBatch) : UndoAction
    data class RestoreTile(val dayIndex: Int, val completedAtMillis: Long) : UndoAction
}

@Immutable
data class VaultNotice(
    val id: Long,
    val message: String,
    val undoAction: UndoAction?
)

@Immutable
data class VaultUiState(
    val isLoaded: Boolean = false,
    val screen: VaultScreen = VaultScreen.KEYPAD,
    val savingsMode: SavingsMode = SavingsMode.ROUNDED_TENS,
    val themeMode: ThemeMode = ThemeMode.DARK_SAGE,
    val gridFilter: GridFilter = GridFilter.ALL,
    val allTiles: List<SavingsTile> = emptyList(),
    val gridSections: List<TierSection> = emptyList(),
    val totalSavedPkr: Int = 0,
    val goalPkr: Int = SavingsMath.GOAL_ROUNDED_TENS_PKR,
    val remainingPkr: Int = SavingsMath.GOAL_ROUNDED_TENS_PKR,
    val completedCount: Int = 0,
    val progressFraction: Float = 0f,
    val progressPercent: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val paceReport: PaceReport = PaceReport(
        status = PaceStatus.BEFORE_START,
        statusLabel = "",
        headline = "",
        detail = "",
        dayOfChallenge = 0,
        expectedDaysByToday = 0,
        daysDelta = 0,
        avgDailySavingsPkr = 0,
        requiredDailyAvgPkr = 0,
        remainingCalendarDays = SavingsMath.TOTAL_DAYS
    ),
    val monthlyBreakdown: List<MonthlyBreakdownItem> = emptyList(),
    val recentActivity: List<ActivityLogEntry> = emptyList(),
    val inspectedTile: SavingsTile? = null,
    val keypadInput: String = "",
    val keypadPreview: KeypadPreview = KeypadPreview.Empty,
    val keypadCaption: String = "",
    val notice: VaultNotice? = null,
    val isResetDialogOpen: Boolean = false
) {
    val canCommitKeypad: Boolean
        get() = keypadPreview is KeypadPreview.Match
}

/** Short-lived UI controls that live only in the ViewModel (survive rotation, reset on relaunch). */
private data class UiControls(
    val screen: VaultScreen = VaultScreen.KEYPAD,
    val gridFilter: GridFilter = GridFilter.ALL,
    val inspectedDayIndex: Int? = null,
    val keypadInput: String = "",
    val notice: VaultNotice? = null,
    val isResetDialogOpen: Boolean = false
)

/** Everything derived from Room + DataStore. Recomputed only when persisted data changes, not per keystroke. */
private data class VaultSnapshot(
    val savingsMode: SavingsMode,
    val themeMode: ThemeMode,
    val allTiles: List<SavingsTile>,
    val uncheckedTiles: List<SavingsTile>,
    val totalSavedPkr: Int,
    val goalPkr: Int,
    val remainingPkr: Int,
    val completedCount: Int,
    val progressFraction: Float,
    val progressPercent: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val paceReport: PaceReport,
    val monthlyBreakdown: List<MonthlyBreakdownItem>,
    val recentActivity: List<ActivityLogEntry>
)

class VaultViewModel(
    private val repository: VaultRepository
) : ViewModel() {

    private val controls = MutableStateFlow(UiControls())
    private var noticeJob: Job? = null
    private var noticeCounter = 0L

    private val snapshots: Flow<VaultSnapshot> = combine(
        repository.completedTilesFlow,
        repository.preferencesFlow
    ) { entities, prefs -> buildSnapshot(entities, prefs) }

    val uiState: StateFlow<VaultUiState> = combine(snapshots, controls) { snap, ctrl ->
        val amount = ctrl.keypadInput.toIntOrNull() ?: 0
        val preview = KeypadPreviewFormatter.buildPreview(amount, snap.uncheckedTiles, snap.savingsMode)
        VaultUiState(
            isLoaded = true,
            screen = ctrl.screen,
            savingsMode = snap.savingsMode,
            themeMode = snap.themeMode,
            gridFilter = ctrl.gridFilter,
            allTiles = snap.allTiles,
            gridSections = SavingsMath.buildTierSections(snap.allTiles, ctrl.gridFilter),
            totalSavedPkr = snap.totalSavedPkr,
            goalPkr = snap.goalPkr,
            remainingPkr = snap.remainingPkr,
            completedCount = snap.completedCount,
            progressFraction = snap.progressFraction,
            progressPercent = snap.progressPercent,
            currentStreak = snap.currentStreak,
            longestStreak = snap.longestStreak,
            paceReport = snap.paceReport,
            monthlyBreakdown = snap.monthlyBreakdown,
            recentActivity = snap.recentActivity,
            inspectedTile = ctrl.inspectedDayIndex?.let { snap.allTiles.getOrNull(it - 1) },
            keypadInput = ctrl.keypadInput,
            keypadPreview = preview,
            keypadCaption = KeypadPreviewFormatter.caption(preview),
            notice = ctrl.notice,
            isResetDialogOpen = ctrl.isResetDialogOpen
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VaultUiState()
        )

    // ---------------------------------------------------------------- Navigation

    fun navigateTo(screen: VaultScreen) {
        controls.update { it.copy(screen = screen) }
    }

    fun selectFilter(filter: GridFilter) {
        controls.update { it.copy(gridFilter = filter) }
    }

    // ---------------------------------------------------------------- Keypad

    fun onKeypadDigit(digit: Int) {
        controls.update { it.copy(keypadInput = KeypadPreviewFormatter.appendDigit(it.keypadInput, digit)) }
    }

    fun onKeypadBackspace() {
        controls.update { it.copy(keypadInput = KeypadPreviewFormatter.backspace(it.keypadInput)) }
    }

    fun onKeypadClear() {
        controls.update { it.copy(keypadInput = "") }
    }

    /**
     * Re-solves against the latest typed amount (not a possibly one-frame-stale preview) and commits
     * the matched tiles as a single undoable batch.
     */
    fun commitKeypad() {
        val state = uiState.value
        if (!state.isLoaded) return
        val amount = controls.value.keypadInput.toIntOrNull() ?: return
        val unchecked = state.allTiles.filter { !it.isCompleted }
        val match = KeypadPreviewFormatter.buildPreview(amount, unchecked, state.savingsMode)
            as? KeypadPreview.Match ?: return
        controls.update { it.copy(keypadInput = "") }
        commitTiles(match.result.selectedTiles)
    }

    // ---------------------------------------------------------------- Grid & tile sheet

    fun onGridTileTap(tile: SavingsTile) {
        if (tile.isCompleted) {
            inspectTile(tile.dayIndex)
        } else {
            commitTiles(listOf(tile))
        }
    }

    fun inspectTile(dayIndex: Int) {
        controls.update { it.copy(inspectedDayIndex = dayIndex) }
    }

    fun dismissTileDetail() {
        controls.update { it.copy(inspectedDayIndex = null) }
    }

    fun toggleTileFromDetail(dayIndex: Int) {
        val tile = uiState.value.allTiles.getOrNull(dayIndex - 1) ?: return
        controls.update { it.copy(inspectedDayIndex = null) }
        if (tile.isCompleted) {
            viewModelScope.launch {
                val previousTimestamp = repository.uncheck(dayIndex) ?: return@launch
                showNotice(
                    message = "#$dayIndex unchecked · ${SavingsMath.formatPkr(tile.amountPkr)}",
                    undoAction = UndoAction.RestoreTile(dayIndex, previousTimestamp)
                )
            }
        } else {
            commitTiles(listOf(tile))
        }
    }

    private fun commitTiles(tiles: List<SavingsTile>) {
        if (tiles.isEmpty()) return
        viewModelScope.launch {
            val batch = repository.commitBatch(tiles.map { it.dayIndex }) ?: return@launch
            val savedIds = batch.dayIndices.toSet()
            val total = tiles.filter { it.dayIndex in savedIds }.sumOf { it.amountPkr }
            val count = batch.dayIndices.size
            showNotice(
                message = "Saved $count ${if (count == 1) "tile" else "tiles"} · ${SavingsMath.formatPkr(total)}",
                undoAction = UndoAction.RevertBatch(batch)
            )
        }
    }

    // ---------------------------------------------------------------- Notice / Undo pill

    fun undoNotice() {
        val notice = controls.value.notice ?: return
        val action = notice.undoAction ?: return
        noticeJob?.cancel()
        controls.update { it.copy(notice = null) }
        viewModelScope.launch {
            when (action) {
                is UndoAction.RevertBatch -> repository.undoBatch(action.batch)
                is UndoAction.RestoreTile -> repository.restoreTile(action.dayIndex, action.completedAtMillis)
            }
        }
    }

    private fun showNotice(message: String, undoAction: UndoAction? = null) {
        val id = ++noticeCounter
        controls.update { it.copy(notice = VaultNotice(id = id, message = message, undoAction = undoAction)) }
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            delay(NOTICE_DURATION_MS)
            controls.update { current -> if (current.notice?.id == id) current.copy(notice = null) else current }
        }
    }

    // ---------------------------------------------------------------- Settings & data safety

    fun setSavingsMode(mode: SavingsMode) {
        viewModelScope.launch { repository.setSavingsMode(mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun openResetDialog() {
        controls.update { it.copy(isResetDialogOpen = true) }
    }

    fun dismissResetDialog() {
        controls.update { it.copy(isResetDialogOpen = false) }
    }

    fun confirmResetChallenge() {
        controls.update { it.copy(isResetDialogOpen = false, inspectedDayIndex = null, keypadInput = "") }
        viewModelScope.launch {
            repository.resetChallenge()
            showNotice("Challenge reset · 0/${SavingsMath.TOTAL_DAYS}")
        }
    }

    suspend fun buildExportBackupJson(): String = repository.exportBackupJson()

    fun notifyExportSuccess(tileCount: Int) {
        showNotice("Backup exported · $tileCount ${if (tileCount == 1) "tile" else "tiles"}")
    }

    fun notifyBackupError(reason: String) {
        showNotice(reason)
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repository.importBackupJson(rawJson).fold(
                onSuccess = { count ->
                    showNotice("Backup restored · $count ${if (count == 1) "tile" else "tiles"}")
                },
                onFailure = { error ->
                    showNotice("Import failed: ${error.localizedMessage ?: "invalid Vault 365 backup"}")
                }
            )
        }
    }

    // ---------------------------------------------------------------- Derivation

    private fun buildSnapshot(entities: List<CompletedTileEntity>, prefs: UserPreferences): VaultSnapshot {
        val completedMap = entities.associate { it.dayIndex to it.completedAtMillis }
        val allTiles = SavingsMath.buildAllTiles(completedMap, prefs.savingsMode)
        val completedTiles = allTiles.filter { it.isCompleted }
        val uncheckedTiles = allTiles.filter { !it.isCompleted }
        val totalSaved = completedTiles.sumOf { it.amountPkr }
        val goal = SavingsMath.goalForMode(prefs.savingsMode)
        val progressFraction = (totalSaved.toFloat() / goal).coerceIn(0f, 1f)

        val timestamps = entities.map { it.completedAtMillis }
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)

        return VaultSnapshot(
            savingsMode = prefs.savingsMode,
            themeMode = prefs.themeMode,
            allTiles = allTiles,
            uncheckedTiles = uncheckedTiles,
            totalSavedPkr = totalSaved,
            goalPkr = goal,
            remainingPkr = (goal - totalSaved).coerceAtLeast(0),
            completedCount = completedTiles.size,
            progressFraction = progressFraction,
            progressPercent = (progressFraction * 100f).roundToInt(),
            currentStreak = StatsCalculator.calculateCurrentStreak(timestamps, today, zoneId),
            longestStreak = StatsCalculator.calculateLongestStreak(timestamps, zoneId),
            paceReport = StatsCalculator.calculatePaceReport(
                completedCount = completedTiles.size,
                totalSavedPkr = totalSaved,
                goalPkr = goal,
                completedAtMillisList = timestamps,
                today = today,
                zoneId = zoneId
            ),
            monthlyBreakdown = StatsCalculator.calculateMonthlyBreakdown(completedTiles, zoneId),
            recentActivity = completedTiles
                .sortedByDescending { it.completedAtMillis ?: 0L }
                .map { tile ->
                    ActivityLogEntry(
                        dayIndex = tile.dayIndex,
                        amountPkr = tile.amountPkr,
                        completedAtMillis = tile.completedAtMillis ?: 0L
                    )
                }
        )
    }

    class Factory(private val repository: VaultRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VaultViewModel::class.java)) {
                return VaultViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    private companion object {
        const val NOTICE_DURATION_MS = 3_000L
    }
}
