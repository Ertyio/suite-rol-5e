// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

/** A node read from the YAML header of a file, with its 1-based [line] in the file (spec 013 plan 2.5). */
sealed interface YamlNode {
    /** The line of the node in its file. */
    val line: Int
}

/** A scalar: its [text] (decoded when quoted) and whether it was written [quoted]. */
data class YamlScalar(
    val text: String,
    val quoted: Boolean,
    override val line: Int,
) : YamlNode {
    /** True for an empty or `null` plain scalar: the key has no value. */
    val isNull: Boolean get() = !quoted && (text.isEmpty() || text == "null" || text == "~" || text == "Null")
}

/** A list. */
data class YamlList(
    val items: List<YamlNode>,
    override val line: Int,
) : YamlNode

/** One key of a [YamlMap], with the line of the key. */
data class YamlEntry(
    val key: String,
    val keyLine: Int,
    val value: YamlNode,
)

/** A map, its entries in file order. */
data class YamlMap(
    val entries: List<YamlEntry>,
    override val line: Int,
) : YamlNode

/** A value to write in a YAML header (see `FrontMatter.write`). */
sealed interface YamlOut

/** A string: written plain when YAML reads it back as the same string, else quoted; with line breaks as a block. */
data class OutString(
    val value: String,
) : YamlOut

/** A value written as it is: a boolean, a number or a moment. */
data class OutRaw(
    val text: String,
) : YamlOut

/** A list: of scalars in flow style `[a, b]`, otherwise in block style. */
data class OutList(
    val items: List<YamlOut>,
) : YamlOut

/** A map, its entries in order. */
data class OutMap(
    val entries: List<Pair<String, YamlOut>>,
) : YamlOut

/** A file split in its YAML [header] and its [body]; [bodyStartLine] is the 1-based line where the body starts. */
data class FrontMatterResult(
    val header: YamlMap,
    val body: String,
    val bodyStartLine: Int,
)

/** The header could not be read: [message] is Spanish and [line] is where the problem is, when known. */
class FrontMatterException(
    override val message: String,
    val line: Int?,
) : RuntimeException(message)

/** Port of the YAML header of the files (spec 013 plan 2.5), implemented in `adapters/markdown`. */
interface FrontMatter {
    /** Splits [text] in header and body; throws [FrontMatterException]. */
    fun read(text: String): FrontMatterResult

    /** The header as text, from the opening `---` to the closing `---` line, each ending in a line break. */
    fun write(header: OutMap): String
}
