// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.util.Random

private const val PERCENT = 100
private const val ATTEMPTS = 4

/** The entities of a package and the seeded random every phase draws from, in a fixed order (FR-014). */
internal class GenWorld(
    val random: Random,
    val ids: IdMaker,
    private val byFolder: Map<PackageFolder, List<GenEntity>>,
) {
    fun of(folder: PackageFolder): List<GenEntity> = byFolder.getValue(folder)

    /** Every entity, folder by folder, in index order. */
    fun all(): List<GenEntity> = PackageFolder.entries.flatMap { of(it) }

    fun between(
        min: Int,
        max: Int,
    ): Int = min + random.nextInt(max - min + 1)

    fun chance(percent: Int): Boolean = random.nextInt(PERCENT) < percent

    fun <T> oneOf(items: List<T>): T = items[random.nextInt(items.size)]

    /** An element drawn so that the first ones come out far more often: a few entities gather most of the links. */
    fun <T> skewed(items: List<T>): T {
        val u = random.nextDouble()
        return items[(items.size * u * u * u).toInt()]
    }

    /** Up to [count] different elements of [items] (skewed), none of [excluded]. */
    fun distinct(
        items: List<GenEntity>,
        count: Int,
        excluded: Collection<GenEntity> = emptyList(),
    ): List<GenEntity> {
        val chosen = mutableListOf<GenEntity>()
        var attempts = 0
        while (chosen.size < count && attempts < count * ATTEMPTS) {
            val candidate = skewed(items)
            if (candidate !in chosen && candidate !in excluded) chosen += candidate
            attempts++
        }
        return chosen
    }

    companion object {
        /** Names, ids and dates for every entity of every folder. */
        fun create(
            random: Random,
            counts: Map<PackageFolder, Int>,
        ): GenWorld {
            val ids = IdMaker(random)
            val names = NameMaker(random)
            val byFolder = LinkedHashMap<PackageFolder, List<GenEntity>>()
            for (folder in PackageFolder.entries) {
                byFolder[folder] =
                    names.names(folder, counts.getValue(folder)).mapIndexed { index, spec ->
                        GenEntity(folder, index, ids.next(), spec.name, spec.distinctive, Dates.stamp(random))
                    }
            }
            return GenWorld(random, ids, byFolder)
        }
    }
}
