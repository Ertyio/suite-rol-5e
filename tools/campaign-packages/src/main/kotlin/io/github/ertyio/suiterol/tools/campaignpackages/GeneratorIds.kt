// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.time.Instant
import java.util.Random

// Ids and dates of a generated package (FR-014): made from a fixed instant, a counter and the seeded random, with no
// clock and no default locale (hexadecimal is written by hand, because `String.format` follows the locale).

private const val BASE_MILLIS = 1_768_039_200_000L // 2026-01-10T10:00:00Z
private const val BASE_SECONDS = BASE_MILLIS / 1000
private const val MONTH_SECONDS = 30L * 24 * 3600
private const val YEAR_SECONDS = 300 * 24 * 3600
private const val HEX = 16
private const val MILLIS_WIDTH = 12
private const val HEAD = 8
private const val GROUP = 4
private const val NODE_WIDTH = 12
private const val RANDOM_A_MASK = 0xfffL
private const val RANDOM_B_MASK = 0x3fffL
private const val RANDOM_C_MASK = 0xffffffffffffL
private const val VERSION_7 = 0x7000L
private const val VARIANT = 0x8000L
private const val SHIFT_A = 52
private const val SHIFT_B = 38

/** UUIDv7 values: the millisecond part counts up from a fixed instant, the rest comes from the seeded [random]. */
internal class IdMaker(
    private val random: Random,
) {
    private var counter = 0L

    fun next(): String {
        val millis = BASE_MILLIS + counter++
        val bits = random.nextLong()
        val head = hex(millis, MILLIS_WIDTH)
        return head.substring(0, HEAD) + "-" + head.substring(HEAD) + "-" +
            hex(VERSION_7 or ((bits ushr SHIFT_A) and RANDOM_A_MASK), GROUP) + "-" +
            hex(VARIANT or ((bits ushr SHIFT_B) and RANDOM_B_MASK), GROUP) + "-" +
            hex(bits and RANDOM_C_MASK, NODE_WIDTH)
    }

    private fun hex(
        value: Long,
        width: Int,
    ): String =
        java.lang.Long
            .toString(value, HEX)
            .padStart(width, '0')
}

/** Dates in the form the export writes them: ISO 8601, UTC, whole seconds. */
internal object Dates {
    /** A moment [secondsAfterBase] seconds after 2026-01-10T10:00:00Z. */
    fun at(secondsAfterBase: Long): String = Instant.ofEpochSecond(BASE_SECONDS + secondsAfterBase).toString()

    /** A moment within the first year, to the second. */
    fun random(random: Random): Long = random.nextInt(YEAR_SECONDS).toLong()

    const val MONTH = MONTH_SECONDS

    /** A random creation date and a modification date up to a month later. */
    fun stamp(random: Random): Stamp {
        val created = random(random)
        return Stamp(at(created), at(created + random.nextInt(MONTH.toInt())))
    }
}
