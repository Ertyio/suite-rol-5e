// SPDX-License-Identifier: AGPL-3.0-or-later
// The size profiles are a table of the plan (§2): its numbers are the data.
@file:Suppress("MagicNumber")

package io.github.ertyio.suiterol.tools.campaignpackages

/**
 * What a generated campaign is made of: the [seed] and how many entities of each [PackageFolder] (all eight folders
 * must be present, 3 to 20 000 each; the generator rejects anything else with an `IllegalArgumentException` that
 * names the folder).
 */
data class GeneratorParameters(
    val seed: Long,
    val counts: Map<PackageFolder, Int>,
)

/** The size profiles of FR-013: about 80, 800 and 8 000 entities. */
enum class Profile(
    val counts: Map<PackageFolder, Int>,
) {
    SMALL(countsOf(4, 18, 12, 5, 20, 7, 6, 8)),
    MEDIUM(countsOf(8, 190, 120, 45, 240, 60, 57, 80)),
    LARGE(countsOf(20, 1900, 1200, 450, 2580, 500, 550, 800)),
}

/** Counts in the order pjs, pnjs, ubicaciones, organizaciones, informacion, clases, conceptos, objetos. */
private fun countsOf(vararg values: Int): Map<PackageFolder, Int> = PackageFolder.entries.zip(values.toList()).toMap()
