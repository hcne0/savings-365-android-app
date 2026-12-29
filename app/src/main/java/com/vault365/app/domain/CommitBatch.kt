package com.vault365.app.domain

/**
 * A group of tiles saved together in one gesture (keypad `OK`, a grid tap, or "Mark saved").
 * Every tile in the batch shares [committedAtMillis], which is how Undo recognises exactly the
 * tiles it created — a tile that was unchecked and re-saved later keeps its newer timestamp and is
 * left untouched.
 */
data class CommitBatch(
    val dayIndices: List<Int>,
    val committedAtMillis: Long
) {
    fun undoTargets(currentCompleted: Map<Int, Long>): List<Int> =
        dayIndices.filter { currentCompleted[it] == committedAtMillis }

    companion object {
        /** Drops out-of-range, duplicate and already-saved days. Returns `null` when nothing is left to save. */
        fun plan(
            requestedDayIndices: Collection<Int>,
            alreadyCompleted: Set<Int>,
            timestampMillis: Long
        ): CommitBatch? {
            val fresh = requestedDayIndices.asSequence()
                .filter { it in 1..SavingsMath.TOTAL_DAYS }
                .filter { it !in alreadyCompleted }
                .distinct()
                .toList()
            return if (fresh.isEmpty()) null else CommitBatch(fresh, timestampMillis)
        }
    }
}
