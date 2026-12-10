// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

import kotlin.uuid.Uuid

/** One file to name: the [id] it is ordered by, its [name] and its optional [disambiguator] (spec 013 FR-004). */
data class NameCandidate(
    val id: Uuid,
    val name: String,
    val disambiguator: String? = null,
)

/** File names of the package (spec 013 FR-004): pure functions. */
object FileNames {
    /** The longest file name without extension. */
    const val NAME_MAX = 100

    /** The longest run of words taken from the text of an information item without title. */
    const val WORDS_MAX = 60

    /** The name of a file whose name leaves nothing. */
    const val UNNAMED = "sin nombre"

    private const val DELETE = 127
    private const val FIRST_PRINTABLE = 32
    private const val FORBIDDEN = "\\/:*?\"<>|"
    private val WHITESPACE = Regex("\\s+")

    /**
     * [name] made safe as a file name in Windows, macOS and Linux: forbidden characters and controls become `-`,
     * the name is cut to [NAME_MAX], leading and trailing dots and spaces go, and nothing left is [UNNAMED].
     */
    fun clean(name: String): String {
        val replaced =
            buildString {
                for (c in name) append(if (c in FORBIDDEN || c.code < FIRST_PRINTABLE || c.code == DELETE) '-' else c)
            }
        var cut = replaced.take(NAME_MAX)
        if (cut.isNotEmpty() && cut.last().isHighSurrogate()) cut = cut.dropLast(1)
        return cut.trim { it == '.' || it == ' ' }.ifEmpty { UNNAMED }
    }

    /** The first words of [text] on one line, at most [WORDS_MAX] characters, cut at a word. */
    fun firstWords(text: String): String {
        val oneLine = text.trim().replace(WHITESPACE, " ")
        if (oneLine.length <= WORDS_MAX) return oneLine
        val atBoundary = oneLine[WORDS_MAX] == ' '
        val end = if (atBoundary) WORDS_MAX else oneLine.lastIndexOf(' ', WORDS_MAX).takeIf { it > 0 } ?: WORDS_MAX
        return oneLine.substring(0, end).trim()
    }

    /**
     * The file name (with [extension], e.g. `.md`) of every candidate. Two names that are the same ignoring case take
     * their disambiguator; a name still repeated gets ` (2)`, ` (3)`... in id order, the first keeping the plain name.
     */
    fun assign(
        candidates: List<NameCandidate>,
        extension: String,
    ): Map<Uuid, String> {
        val stems = candidates.associate { it.id to clean(it.name) }
        val repeated = candidates.groupBy { stems.getValue(it.id).lowercase() }.filterValues { it.size > 1 }.values
        val withDisambiguator = HashMap(stems)
        for (group in repeated) {
            for (c in group) {
                val extra = c.disambiguator?.takeIf { it.isNotBlank() }?.let { cleanPart(it) }
                if (extra != null) withDisambiguator[c.id] = "${stems.getValue(c.id)} ($extra)"
            }
        }
        val used = HashSet<String>()
        val result = LinkedHashMap<Uuid, String>()
        for (c in candidates.sortedBy { it.id.toString() }) {
            val stem = withDisambiguator.getValue(c.id)
            var number = 1
            var file = stem + extension
            while (!used.add(file.lowercase())) {
                number++
                file = "$stem ($number)$extension"
            }
            result[c.id] = file
        }
        return result
    }

    private fun cleanPart(text: String): String = clean(text).take(NAME_MAX)
}
