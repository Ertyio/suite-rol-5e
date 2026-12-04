// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

/**
 * Optimal string alignment distance (FR-029): the number of insertions, deletions, substitutions and swaps of
 * two adjacent letters needed to turn [a] into [b], where no substring is edited more than once.
 */
fun optimalStringAlignment(
    a: String,
    b: String,
): Int {
    val rows = a.length + 1
    val columns = b.length + 1
    val d = Array(rows) { IntArray(columns) }
    for (i in 0 until rows) d[i][0] = i
    for (j in 0 until columns) d[0][j] = j
    for (i in 1 until rows) {
        for (j in 1 until columns) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var best = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (isSwap(a, b, i, j)) best = minOf(best, d[i - 2][j - 2] + 1)
            d[i][j] = best
        }
    }
    return d[a.length][b.length]
}

private fun isSwap(
    a: String,
    b: String,
    i: Int,
    j: Int,
): Boolean = i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]
