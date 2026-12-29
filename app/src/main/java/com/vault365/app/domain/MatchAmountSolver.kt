package com.vault365.app.domain

/**
 * Finds the best subset of unchecked tiles whose PKR amounts sum to (or closest under)
 * the requested target amount, prioritizing higher-value tiles first whenever multiple
 * combinations achieve the same best sum.
 */
object MatchAmountSolver {

    private const val MAX_DP_UNITS = 10_000
    private const val GREEDY_REMAINDER_TARGET = 5_000

    fun findBestMatch(
        uncheckedTiles: List<SavingsTile>,
        targetAmount: Int,
        mode: SavingsMode
    ): MatchAmountResult {
        if (targetAmount <= 0 || uncheckedTiles.isEmpty()) {
            return MatchAmountResult(
                targetAmount = targetAmount.coerceAtLeast(0),
                selectedTiles = emptyList(),
                matchedTotal = 0,
                leftoverAmount = targetAmount.coerceAtLeast(0),
                isExactMatch = false
            )
        }

        // Prioritize highest amount first, then highest dayIndex first.
        val sortedDesc = uncheckedTiles.sortedWith(
            compareByDescending<SavingsTile> { it.amountPkr }
                .thenByDescending { it.dayIndex }
        )

        val totalAvailable = sortedDesc.sumOf { it.amountPkr }
        if (targetAmount >= totalAvailable) {
            return MatchAmountResult(
                targetAmount = targetAmount,
                selectedTiles = sortedDesc,
                matchedTotal = totalAvailable,
                leftoverAmount = targetAmount - totalAvailable,
                isExactMatch = targetAmount == totalAvailable
            )
        }

        val scale = if (mode == SavingsMode.ROUNDED_TENS) 10 else 1
        val scaledTarget = targetAmount / scale
        if (scaledTarget <= 0) {
            return MatchAmountResult(
                targetAmount = targetAmount,
                selectedTiles = emptyList(),
                matchedTotal = 0,
                leftoverAmount = targetAmount,
                isExactMatch = false
            )
        }

        val prePicked = mutableListOf<SavingsTile>()
        val remainingPool = mutableListOf<SavingsTile>()
        var remainingBudgetUnits = scaledTarget

        // For very large exact-mode targets, greedily harvest top tiles down to DP budget cap.
        if (remainingBudgetUnits > MAX_DP_UNITS) {
            for (tile in sortedDesc) {
                val units = tile.amountPkr / scale
                if (remainingBudgetUnits - units >= GREEDY_REMAINDER_TARGET) {
                    prePicked.add(tile)
                    remainingBudgetUnits -= units
                } else {
                    remainingPool.add(tile)
                }
            }
        } else {
            remainingPool.addAll(sortedDesc)
        }

        // Only consider tiles that can individually fit within remainingBudgetUnits.
        val candidates = remainingPool.filter { (it.amountPkr / scale) <= remainingBudgetUnits }
        val dpPicked = solveExactBitset(candidates, remainingBudgetUnits, scale)

        val combined = (prePicked + dpPicked).sortedWith(
            compareByDescending<SavingsTile> { it.amountPkr }
                .thenByDescending { it.dayIndex }
        )
        val matchedTotal = combined.sumOf { it.amountPkr }
        return MatchAmountResult(
            targetAmount = targetAmount,
            selectedTiles = combined,
            matchedTotal = matchedTotal,
            leftoverAmount = targetAmount - matchedTotal,
            isExactMatch = matchedTotal == targetAmount
        )
    }

    /**
     * Exact 0/1 subset-sum via suffix bitsets.
     * Reconstructs from index 0 -> n-1 so the lexicographically highest-value tiles
     * are always preferred among all subsets achieving the optimal sum <= budgetUnits.
     */
    private fun solveExactBitset(
        candidatesDesc: List<SavingsTile>,
        budgetUnits: Int,
        scale: Int
    ): List<SavingsTile> {
        val n = candidatesDesc.size
        if (n == 0 || budgetUnits <= 0) return emptyList()

        val weights = IntArray(n) { candidatesDesc[it].amountPkr / scale }
        val words = (budgetUnits ushr 6) + 1
        val lastWordBits = (budgetUnits and 63) + 1
        val lastWordMask = if (lastWordBits == 64) -1L else (1L shl lastWordBits) - 1L

        // dp[i] holds bitset of sums in 0..budgetUnits reachable using candidates[i until n].
        val dp = Array(n + 1) { LongArray(words) }
        dp[n][0] = 1L // sum 0 is reachable with empty subset

        for (i in n - 1 downTo 0) {
            val next = dp[i + 1]
            val curr = dp[i]
            System.arraycopy(next, 0, curr, 0, words)
            shiftLeftAndOr(src = next, dst = curr, shift = weights[i], words = words, lastWordMask = lastWordMask)
        }

        // Find highest reachable sum <= budgetUnits.
        var bestSum = findHighestSetBit(dp[0], words)
        if (bestSum <= 0) return emptyList()

        // Lexicographically largest reconstruction (candidatesDesc is sorted descending).
        val chosen = mutableListOf<SavingsTile>()
        var rem = bestSum
        for (i in 0 until n) {
            val w = weights[i]
            if (w <= rem && isBitSet(dp[i + 1], rem - w)) {
                chosen.add(candidatesDesc[i])
                rem -= w
                if (rem == 0) break
            }
        }
        return chosen
    }

    private fun shiftLeftAndOr(
        src: LongArray,
        dst: LongArray,
        shift: Int,
        words: Int,
        lastWordMask: Long
    ) {
        if (shift <= 0) return
        val wordShift = shift ushr 6
        val bitShift = shift and 63
        if (wordShift >= words) return

        if (bitShift == 0) {
            for (w in wordShift until words) {
                dst[w] = dst[w] or src[w - wordShift]
            }
        } else {
            val invShift = 64 - bitShift
            for (w in wordShift until words) {
                val srcIdx = w - wordShift
                var shifted = src[srcIdx] shl bitShift
                if (srcIdx > 0) {
                    shifted = shifted or (src[srcIdx - 1] ushr invShift)
                }
                dst[w] = dst[w] or shifted
            }
        }
        dst[words - 1] = dst[words - 1] and lastWordMask
    }

    private fun isBitSet(bits: LongArray, bitIndex: Int): Boolean {
        val wordIdx = bitIndex ushr 6
        val bitOffset = bitIndex and 63
        return ((bits[wordIdx] ushr bitOffset) and 1L) != 0L
    }

    private fun findHighestSetBit(bits: LongArray, words: Int): Int {
        for (w in words - 1 downTo 0) {
            val value = bits[w]
            if (value != 0L) {
                val highestInWord = 63 - java.lang.Long.numberOfLeadingZeros(value)
                return (w shl 6) + highestInWord
            }
        }
        return 0
    }
}
