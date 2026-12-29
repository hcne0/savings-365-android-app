package com.vault365.app.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vault365.app.data.VaultRepository
import com.vault365.app.domain.ActivityLogEntry
import com.vault365.app.domain.GridFilter
import com.vault365.app.domain.MatchAmountResult
import com.vault365.app.domain.MatchAmountSolver
import com.vault365.app.domain.MonthlyBreakdownItem
import com.vault365.app.domain.PaceReport
import com.vault365.app.domain.PaceStatus
import com.vault365.app.domain.SavingsMath
import com.vault365.app.domain.SavingsMode
import com.vault365.app.domain.SavingsTile
import com.vault365.app.domain.StatsCalculator
import com.vault365.app.domain.ThemeMode
import com.vault365.app.domain.TierSection
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class VaultTab(val label: String) {
    GRID("Grid"),
    STATS("Stats")
}

@Immutable
data class VaultUiState(
    val isLoaded: Boolean = false,
    val selectedTab: VaultTab = VaultTab.GRID,
    val savingsMode: SavingsMode = SavingsMode.ROUNDED_TENS,
    val themeMode: ThemeMode = ThemeMode.DARK_SAGE,
    val selectedFilter: GridFilter = GridFilter.ALL,
    val allTiles: List<SavingsTile> = emptyList(),
    val tierSections: List<TierSection> = emptyList(),
    val totalSavedPkr: Int = 0,
    val goalPkr: Int = SavingsMath.GOAL_ROUNDED_TENS_PKR,
    val remainingPkr: Int = SavingsMath.GOAL_ROUNDED_TENS_PKR,
    val completedCount: Int = 0,
    val highValueRemainingCount: Int = 0,
    val progressFraction: Float = 0f,
    val progressPercent: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val paceReport: PaceReport = PaceReport(
        status = PaceStatus.BEFORE_START,
        statusLabel = "2027 Challenge",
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
    val isMatchSheetOpen: Boolean = false,
    val matchAmountInput: String = "",
    val matchResult: MatchAmountResult? = null,
    val isResetDialogOpen: Boolean = false
)

sealed interface VaultUiEvent {
    data class ShowUndoSnackbar(
        val message: String,
        val dayIndicesToUndo: List<Int>
    ) : VaultUiEvent

    data class ShowMessage(val message: String) : VaultUiEvent
}

private data class LocalUiControls(
    val selectedTab: VaultTab = VaultTab.GRID,
    val selectedFilter: GridFilter = GridFilter.ALL,
    val inspectedDayIndex: Int? = null,
    val isMatchSheetOpen: Boolean = false,
    val matchAmountInput: String = "",
    val isResetDialogOpen: Boolean = false
)

class VaultViewModel(
    private val repository: VaultRepository
) : ViewModel() {

    private val controls = MutableStateFlow(LocalUiControls())
    private val _events = MutableSharedFlow<VaultUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<VaultUiEvent> = _events.asSharedFlow()

    val uiState: StateFlow<VaultUiState> = combine(
        repository.completedTilesFlow,
        repository.preferencesFlow,
        controls
    ) { completedEntities, prefs, ctrl ->
        val completedMap = completedEntities.associate { it.dayIndex to it.completedAtMillis }
        val allTiles = SavingsMath.buildAllTiles(completedMap, prefs.savingsMode)
        val tierSections = SavingsMath.buildTierSections(allTiles, prefs.savingsMode, ctrl.selectedFilter)

        val completedTiles = allTiles.filter { it.isCompleted }
        val uncheckedTiles = allTiles.filter { !it.isCompleted }
        val totalSaved = completedTiles.sumOf { it.amountPkr }
        val goal = SavingsMath.goalForMode(prefs.savingsMode)
        val remaining = (goal - totalSaved).coerceAtLeast(0)
        val completedCount = completedTiles.size
        val highValueRemaining = uncheckedTiles.count { it.isHighValue }
        val progressFraction = (totalSaved.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        val progressPercent = (progressFraction * 100f).roundToInt()

        val timestamps = completedEntities.map { it.completedAtMillis }
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)

        val currentStreak = StatsCalculator.calculateCurrentStreak(timestamps, today, zoneId)
        val longestStreak = StatsCalculator.calculateLongestStreak(timestamps, zoneId)
        val paceReport = StatsCalculator.calculatePaceReport(
            completedCount = completedCount,
            totalSavedPkr = totalSaved,
            goalPkr = goal,
            completedAtMillisList = timestamps,
            today = today,
            zoneId = zoneId
        )
        val monthlyBreakdown = StatsCalculator.calculateMonthlyBreakdown(completedTiles, zoneId)
        val recentActivity = completedTiles
            .sortedByDescending { it.completedAtMillis ?: 0L }
            .map { tile ->
                ActivityLogEntry(
                    dayIndex = tile.dayIndex,
                    amountPkr = tile.amountPkr,
                    completedAtMillis = tile.completedAtMillis ?: 0L,
                    isHighValue = tile.isHighValue
                )
            }

        val inspectedTile = ctrl.inspectedDayIndex
            ?.let { idx -> allTiles.getOrNull(idx - 1) }
            ?.takeIf { it.isCompleted }

        val matchResult = if (ctrl.isMatchSheetOpen) {
            val parsedAmount = ctrl.matchAmountInput.toIntOrNull() ?: 0
            if (parsedAmount > 0) {
                MatchAmountSolver.findBestMatch(
                    uncheckedTiles = uncheckedTiles,
                    targetAmount = parsedAmount,
                    mode = prefs.savingsMode
                )
            } else {
                null
            }
        } else {
            null
        }

        VaultUiState(
            isLoaded = true,
            selectedTab = ctrl.selectedTab,
            savingsMode = prefs.savingsMode,
            themeMode = prefs.themeMode,
            selectedFilter = ctrl.selectedFilter,
            allTiles = allTiles,
            tierSections = tierSections,
            totalSavedPkr = totalSaved,
            goalPkr = goal,
            remainingPkr = remaining,
            completedCount = completedCount,
            highValueRemainingCount = highValueRemaining,
            progressFraction = progressFraction,
            progressPercent = progressPercent,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            paceReport = paceReport,
            monthlyBreakdown = monthlyBreakdown,
            recentActivity = recentActivity,
            inspectedTile = inspectedTile,
            isMatchSheetOpen = ctrl.isMatchSheetOpen,
            matchAmountInput = ctrl.matchAmountInput,
            matchResult = matchResult,
            isResetDialogOpen = ctrl.isResetDialogOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState()
    )

    fun selectTab(tab: VaultTab) {
        controls.update { it.copy(selectedTab = tab) }
    }

    fun selectFilter(filter: GridFilter) {
        controls.update { it.copy(selectedFilter = filter) }
    }

    fun onTileTap(tile: SavingsTile) {
        if (tile.isCompleted) {
            controls.update { it.copy(inspectedDayIndex = tile.dayIndex) }
        } else {
            viewModelScope.launch {
                repository.markCompleted(tile.dayIndex)
                _events.emit(
                    VaultUiEvent.ShowUndoSnackbar(
                        message = "Day #${tile.dayIndex} saved • ${SavingsMath.formatPkr(tile.amountPkr)}",
                        dayIndicesToUndo = listOf(tile.dayIndex)
                    )
                )
            }
        }
    }

    fun onTileLongPress(tile: SavingsTile) {
        if (tile.isCompleted) {
            controls.update { it.copy(inspectedDayIndex = tile.dayIndex) }
        } else {
            onTileTap(tile)
        }
    }

    fun inspectCompletedTile(dayIndex: Int) {
        controls.update { it.copy(inspectedDayIndex = dayIndex) }
    }

    fun dismissTileDetail() {
        controls.update { it.copy(inspectedDayIndex = null) }
    }

    fun uncheckTile(dayIndex: Int) {
        val currentTile = uiState.value.allTiles.getOrNull(dayIndex - 1)
        controls.update { it.copy(inspectedDayIndex = null) }
        viewModelScope.launch {
            repository.unmarkCompleted(dayIndex)
            val amountSuffix = currentTile?.let { " • ${SavingsMath.formatPkr(it.amountPkr)}" } ?: ""
            _events.emit(VaultUiEvent.ShowMessage("Day #$dayIndex unchecked$amountSuffix"))
        }
    }

    fun undoSavedTiles(dayIndices: List<Int>) {
        if (dayIndices.isEmpty()) return
        viewModelScope.launch {
            repository.unmarkAll(dayIndices)
        }
    }

    fun openMatchSheet() {
        controls.update { it.copy(isMatchSheetOpen = true, matchAmountInput = "") }
    }

    fun dismissMatchSheet() {
        controls.update { it.copy(isMatchSheetOpen = false, matchAmountInput = "") }
    }

    fun updateMatchInput(rawInput: String) {
        val digitsOnly = rawInput.filter { it.isDigit() }.take(6)
        controls.update { it.copy(matchAmountInput = digitsOnly) }
    }

    fun applyQuickMatchAmount(amountPkr: Int) {
        controls.update { it.copy(matchAmountInput = amountPkr.toString()) }
    }

    fun confirmMatchedTiles(selectedTiles: List<SavingsTile>) {
        if (selectedTiles.isEmpty()) return
        val ids = selectedTiles.map { it.dayIndex }
        val total = selectedTiles.sumOf { it.amountPkr }
        controls.update { it.copy(isMatchSheetOpen = false, matchAmountInput = "") }
        viewModelScope.launch {
            repository.markAllCompleted(ids)
            val tileWord = if (ids.size == 1) "tile" else "tiles"
            _events.emit(
                VaultUiEvent.ShowUndoSnackbar(
                    message = "Saved ${ids.size} $tileWord • ${SavingsMath.formatPkr(total)}",
                    dayIndicesToUndo = ids
                )
            )
        }
    }

    fun setSavingsMode(mode: SavingsMode) {
        viewModelScope.launch {
            repository.setSavingsMode(mode)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun openResetDialog() {
        controls.update { it.copy(isResetDialogOpen = true) }
    }

    fun dismissResetDialog() {
        controls.update { it.copy(isResetDialogOpen = false) }
    }

    fun confirmResetChallenge() {
        controls.update { it.copy(isResetDialogOpen = false, inspectedDayIndex = null) }
        viewModelScope.launch {
            repository.resetChallenge()
            _events.emit(VaultUiEvent.ShowMessage("Challenge progress reset to 0 / 365"))
        }
    }

    suspend fun buildExportBackupJson(): String = repository.exportBackupJson()

    fun notifyExportSuccess(tileCount: Int) {
        viewModelScope.launch {
            _events.emit(VaultUiEvent.ShowMessage("Backup exported ($tileCount tiles saved)"))
        }
    }

    fun notifyBackupError(reason: String) {
        viewModelScope.launch {
            _events.emit(VaultUiEvent.ShowMessage(reason))
        }
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(rawJson)
            result.fold(
                onSuccess = { count ->
                    val tileWord = if (count == 1) "tile" else "tiles"
                    _events.emit(VaultUiEvent.ShowMessage("Backup restored • $count $tileWord loaded"))
                },
                onFailure = { error ->
                    _events.emit(
                        VaultUiEvent.ShowMessage(
                            "Import failed: ${error.localizedMessage ?: "Invalid Vault 365 backup JSON"}"
                        )
                    )
                }
            )
        }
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
}
