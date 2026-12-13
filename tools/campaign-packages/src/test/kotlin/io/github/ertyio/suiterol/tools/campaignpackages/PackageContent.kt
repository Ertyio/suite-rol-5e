// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.features.portability.domain.YamlList
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlNode
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import java.net.URLDecoder
import java.text.Normalizer

// What the tests of this module read of a package: its files (path -> text) parsed into entities. Used on the folder
// of the test campaign and on the maps the generator builds, so both are held to the same reading.

internal const val GENERATED_LINKS_HEADING = "## Vínculos (generado"
internal const val CAMPAIGN_FILE = "Campaña.md"

internal val LINK = Regex("""\[([^\]]*)]\((<[^>]*>|[^)\s]*(?: [^)]*)?)\)""")
private val ALIAS = Regex("""\[[^\]\n]+]\{\.alias}""")
internal val UUID = Regex("""[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}""")

internal fun YamlMap.value(key: String): YamlNode? = entries.firstOrNull { it.key == key }?.value

internal fun YamlNode?.scalar(): String? = (this as? YamlScalar)?.takeUnless { it.isNull }?.text

/** The items of a list, the node itself when it is not a list, nothing when it is missing. */
internal fun YamlNode?.items(): List<YamlNode> =
    when (this) {
        null -> emptyList()
        is YamlList -> items
        else -> listOf(this)
    }

/** Every node below this one with the key it hangs from (the nearest enclosing key), this node included. */
internal fun YamlNode.walk(key: String? = null): Sequence<Pair<String?, YamlNode>> =
    sequence {
        yield(key to this@walk)
        when (val node = this@walk) {
            is YamlScalar -> Unit
            is YamlList -> node.items.forEach { yieldAll(it.walk(key)) }
            is YamlMap -> node.entries.forEach { yieldAll(it.value.walk(it.key)) }
        }
    }

/** Every key of every map of the header, at any depth. */
internal fun YamlMap.allKeys(): List<String> =
    walk()
        .mapNotNull { (_, node) ->
            node as? YamlMap
        }.flatMap { it.entries }
        .map { it.key }
        .toList()

/** The text of a level-2 section of a body, or null when there is none. */
internal fun sectionOf(
    body: String,
    heading: String,
): String? {
    val lines = body.split("\n")
    val start = lines.indexOfFirst { it.trimEnd() == "## $heading" }
    if (start < 0) return null
    return lines
        .drop(start + 1)
        .takeWhile { !it.startsWith("## ") }
        .joinToString("\n")
        .trim()
}

/** A body without its generated links section (which lists every link again and is ignored by the import). */
internal fun withoutGeneratedLinks(body: String): String =
    body.split("\n").takeWhile { !it.startsWith(GENERATED_LINKS_HEADING) }.joinToString("\n")

/** A name compared as a mention compares it: no case, no accents. */
internal fun simplified(text: String): String =
    Normalizer
        .normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
        .trim()

/** A link of a text: what it shows and where it points, as written. */
internal data class Link(
    val text: String,
    val target: String,
)

internal fun linksOf(text: String): List<Link> =
    LINK
        .findAll(text)
        .map {
            Link(
                it.groupValues[1],
                it.groupValues[2]
                    .trim()
                    .removePrefix("<")
                    .removeSuffix(">"),
            )
        }.toList()

internal fun hasAlias(text: String): Boolean = ALIAS.containsMatchIn(text)

/** One entity file: its header, its body and the folder it is in. */
internal class EntityFile(
    val path: String,
    val folder: PackageFolder,
    val header: YamlMap,
    val body: String,
) {
    val name: String get() = header.value("nombre").scalar() ?: header.value("titulo").scalar().orEmpty()
    val disambiguator: String? get() = header.value("distintivo").scalar()
    val roles: List<String> get() = header.value("roles").items().mapNotNull { it.scalar() }
    val parent: String? get() = header.value("dentro_de").scalar()

    /** The relations written in this file, as maps. */
    val relations: List<YamlMap> get() = header.value("relaciones").items().filterIsInstance<YamlMap>()

    /** Every text of the header that is a path of a Markdown file: the references of this entity. */
    val references: List<String>
        get() =
            header
                .walk()
                .mapNotNull { (_, node) -> node.scalar() }
                .filter { it.endsWith(".md") }
                .toList()

    /** The links of the body (outside the generated section). */
    val links: List<Link> get() = linksOf(withoutGeneratedLinks(body))
}

/** The files of a package, parsed. A file that cannot be parsed is listed in [unreadable] and has no entity. */
internal class PackageContent(
    val files: Map<String, String>,
) {
    val unreadable = mutableListOf<String>()
    val campaignHeader: YamlMap?
    val entities: List<EntityFile>

    init {
        val reader = YamlFrontMatter()

        fun parse(path: String): Pair<YamlMap, String>? =
            runCatching { reader.read(files.getValue(path)) }
                .onFailure { unreadable += "$path: ${it.message}" }
                .getOrNull()
                ?.let { it.header to it.body }
        campaignHeader = if (CAMPAIGN_FILE in files) parse(CAMPAIGN_FILE)?.first else null
        entities =
            files.keys.sorted().mapNotNull { path ->
                val folder = PackageFolder.entries.firstOrNull { path.startsWith(it.folder + "/") }
                if (folder == null || !path.endsWith(".md")) {
                    null
                } else {
                    parse(path)?.let { (header, body) -> EntityFile(path, folder, header, body) }
                }
            }
    }

    private val byPath = entities.associateBy { it.path }

    fun entity(path: String): EntityFile? = byPath[path]

    fun inFolder(folder: PackageFolder): List<EntityFile> = entities.filter { it.folder == folder }

    fun named(
        folder: PackageFolder,
        name: String,
    ): EntityFile? = inFolder(folder).firstOrNull { it.name == name && it.disambiguator == null }

    /** The path of the file a reference or a link written in [from] points to, or null when it points to nothing. */
    fun resolve(
        from: String,
        target: String,
    ): String? {
        val clean = target.substringBefore('#')
        val candidates =
            listOf(
                clean,
                runCatching { URLDecoder.decode(clean.replace("+", "%2B"), Charsets.UTF_8) }.getOrDefault(clean),
            )
        return candidates.firstNotNullOfOrNull { candidate ->
            listOf(candidate, relativeTo(from, candidate)).firstOrNull { it in files }
        }
    }

    private fun relativeTo(
        from: String,
        target: String,
    ): String {
        val segments = from.split("/").dropLast(1).toMutableList()
        for (part in target.split("/")) {
            when (part) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeLast()
                else -> segments += part
            }
        }
        return segments.joinToString("/")
    }

    /** The entity a reference points to. */
    fun target(
        from: EntityFile,
        reference: String,
    ): EntityFile? = resolve(from.path, reference)?.let { byPath[it] }
}

/** True for a link that leaves the package (a URL), which no file has to hold. */
internal fun isExternal(target: String): Boolean = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(target)
