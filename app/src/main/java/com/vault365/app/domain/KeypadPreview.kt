package com.vault365.app.domain

/** Live result of running [MatchAmountSolver] against whatever is typed on the keypad. */
sealed interface KeypadPreview {
    /** Nothing typed yet (`0`). */
    data object Empty : KeypadPreview

    /** Every one of the 365 tiles is already saved. */
    data object ChallengeComplete : KeypadPreview

    /** The typed amount is smaller than the cheapest unchecked tile. */
    data class BelowMinimum(val minRemainingPkr: Int) : KeypadPreview

    /** At least one unchecked tile fits; `OK` will mark [MatchAmountResult.selectedTiles]. */
    data class Match(val result: MatchAmountResult) : KeypadPreview
}

/** Pure keypad input rules + caption formatting, kept free of Android types so it is unit-testable. */
object KeypadPreviewFormatter {
    const val MAX_INPUT_DIGITS = 6
    private const val MAX_LISTED_TILES = 3
    private const val LISTED_WHEN_SUMMARIZED = 2

    fun appendDigit(current: String, digit: Int): String {
        require(digit in 0..9) { "digit must be 0..9, was $digit" }
        if (current.length >= MAX_INPUT_DIGITS) return current
        if (current.isEmpty() && digit == 0) return current
        return current + digit
    }

    fun backspace(current: String): String = current.dropLast(1)

    fun buildPreview(
        amountPkr: Int,
        uncheckedTiles: List<SavingsTile>,
        mode: SavingsMode
    ): KeypadPreview {
        if (uncheckedTiles.isEmpty()) return KeypadPreview.ChallengeComplete
        if (amountPkr <= 0) return KeypadPreview.Empty
        val result = MatchAmountSolver.findBestMatch(uncheckedTiles, amountPkr, mode)
        if (result.selectedTiles.isEmpty()) {
            return KeypadPreview.BelowMinimum(uncheckedTiles.minOf { it.amountPkr })
        }
        return KeypadPreview.Match(result)
    }

    fun caption(preview: KeypadPreview): String = when (preview) {
        KeypadPreview.Empty -> ""
        KeypadPreview.ChallengeComplete -> "All ${SavingsMath.TOTAL_DAYS} days completed"
        is KeypadPreview.BelowMinimum -> "Min remaining is ${SavingsMath.formatPkr(preview.minRemainingPkr)}"
        is KeypadPreview.Match -> matchCaption(preview.result)
    }

    private fun matchCaption(result: MatchAmountResult): String {
        if (!result.isExactMatch) {
            return "Matches ${SavingsMath.formatPkr(result.matchedTotal)} · " +
                "${SavingsMath.formatPkr(result.leftoverAmount)} leftover"
        }
        val tiles = result.selectedTiles
        val count = tiles.size
        val amounts = tiles.map { SavingsMath.formatPkr(it.amountPkr) }
        val listed = if (count <= MAX_LISTED_TILES) {
            amounts.joinToString(" + ")
        } else {
            amounts.take(LISTED_WHEN_SUMMARIZED).joinToString(" + ") +
                " + ${count - LISTED_WHEN_SUMMARIZED} more"
        }
        val noun = if (count == 1) "tile" else "tiles"
        return "Marks $count $noun · $listed"
    }
}
