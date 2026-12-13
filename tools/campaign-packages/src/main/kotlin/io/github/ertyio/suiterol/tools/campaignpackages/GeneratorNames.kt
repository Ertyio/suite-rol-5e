// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.text.Normalizer
import java.util.Random

/** The name of an entity and, for a name that repeats on purpose, the `distintivo` that tells the twins apart. */
internal class NameSpec(
    val name: String,
    val distinctive: String?,
)

private const val FIRST_TWIN = 3
private const val TWIN_GAP = 5
private const val TWIN_DISTANCE = 2
private const val MIN_COUNT_FOR_TWINS = 12
private const val TWIN_SHARE = 20

/** Names per folder: unique inside the folder, but for a few twins that share a name and differ in `distintivo`. */
internal class NameMaker(
    private val random: Random,
) {
    fun names(
        folder: PackageFolder,
        count: Int,
    ): List<NameSpec> {
        val used = HashSet<String>()
        val names = (0 until count).map { unique(folder, used, it) }
        val specs = names.map { NameSpec(it, null) }.toMutableList()
        if (folder == PackageFolder.CLASES || folder == PackageFolder.INFORMACION || count < MIN_COUNT_FOR_TWINS) {
            return specs
        }
        val twins = minOf(maxOf(1, count / TWIN_SHARE), (count - FIRST_TWIN) / TWIN_GAP)
        val marks = NameWords.twinMarks
        for (t in 0 until twins) {
            val first = FIRST_TWIN + TWIN_GAP * t
            val second = first + TWIN_DISTANCE
            specs[first] = NameSpec(names[first], marks[(2 * t) % marks.size])
            specs[second] = NameSpec(names[first], marks[(2 * t + 1) % marks.size])
        }
        return specs
    }

    private fun unique(
        folder: PackageFolder,
        used: MutableSet<String>,
        position: Int,
    ): String {
        val size = combinations(folder)
        var candidate = random.nextInt(size)
        var probes = 0
        while (probes < size && !used.add(nameAt(folder, candidate).lowercase())) {
            candidate = (candidate + 1) % size
            probes++
        }
        if (probes < size) return nameAt(folder, candidate)
        // The word lists are exhausted: repeat a combination with a number, the first free one.
        val base = nameAt(folder, position % size)
        var number = 2 + position / size
        while (!used.add("$base $number".lowercase())) number++
        return "$base $number"
    }

    private fun combinations(folder: PackageFolder): Int =
        when (folder) {
            PackageFolder.PJS, PackageFolder.PNJS -> {
                NameWords.given.size * NameWords.family.size
            }

            PackageFolder.INFORMACION -> {
                NameWords.titleTopics.size * NameWords.titleAbout.size * NameWords.titleWhen.size
            }

            else -> {
                kinds(folder).size * NameWords.qualifiers.size
            }
        }

    private fun kinds(folder: PackageFolder): List<String> =
        when (folder) {
            PackageFolder.UBICACIONES -> NameWords.placeKinds
            PackageFolder.ORGANIZACIONES -> NameWords.groupKinds
            PackageFolder.CLASES -> NameWords.classKinds
            PackageFolder.CONCEPTOS -> NameWords.ideaKinds
            else -> NameWords.thingKinds
        }

    private fun nameAt(
        folder: PackageFolder,
        index: Int,
    ): String {
        val text =
            when (folder) {
                PackageFolder.PJS, PackageFolder.PNJS -> {
                    "${NameWords.given[index % NameWords.given.size]} ${NameWords.family[index / NameWords.given.size]}"
                }

                PackageFolder.INFORMACION -> {
                    val about = NameWords.titleAbout.size
                    val whens = NameWords.titleWhen.size
                    val topic = NameWords.titleTopics[index / (about * whens)]
                    "$topic ${NameWords.titleAbout[index / whens % about]} ${NameWords.titleWhen[index % whens]}"
                }

                else -> {
                    val kinds = kinds(folder)
                    "${kinds[index % kinds.size]} ${NameWords.qualifiers[index / kinds.size]}"
                }
            }
        return Normalizer.normalize(text, Normalizer.Form.NFC)
    }
}
