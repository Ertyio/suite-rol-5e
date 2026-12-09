// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("SwallowedException", "ThrowsCount")

package io.github.ertyio.suiterol.adapters.markdown

import io.github.ertyio.suiterol.features.portability.domain.FrontMatter
import io.github.ertyio.suiterol.features.portability.domain.FrontMatterException
import io.github.ertyio.suiterol.features.portability.domain.FrontMatterResult
import io.github.ertyio.suiterol.features.portability.domain.OutMap
import io.github.ertyio.suiterol.features.portability.domain.YamlEntry
import io.github.ertyio.suiterol.features.portability.domain.YamlList
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlNode
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import org.snakeyaml.engine.v2.api.LoadSettings
import org.snakeyaml.engine.v2.api.lowlevel.Compose
import org.snakeyaml.engine.v2.common.ScalarStyle
import org.snakeyaml.engine.v2.exceptions.MarkedYamlEngineException
import org.snakeyaml.engine.v2.exceptions.YamlEngineException
import org.snakeyaml.engine.v2.nodes.MappingNode
import org.snakeyaml.engine.v2.nodes.Node
import org.snakeyaml.engine.v2.nodes.ScalarNode
import org.snakeyaml.engine.v2.nodes.SequenceNode

/**
 * The YAML header of the files of a package (spec 013 plan 2.5), over snakeyaml-engine.
 *
 * Reading is safe: the header is composed into plain nodes (never into objects), custom tags are errors, aliases are
 * limited and the tree is walked within a budget, so a header cannot expand into something huge (NFR-003). Every node
 * keeps its 1-based line in the file; a syntax error carries its line, in Spanish. Writing is deterministic and the
 * inverse of reading (see [YamlWriter]).
 */
class YamlFrontMatter : FrontMatter {
    override fun read(text: String): FrontMatterResult {
        val lines =
            text
                .removePrefix(BOM)
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .split("\n")
        if (lines.first().trimEnd() != DELIMITER) {
            throw FrontMatterException("falta la cabecera: el fichero debe empezar por una línea «---»", 1)
        }
        val close = (1 until lines.size).firstOrNull { lines[it].trimEnd() == DELIMITER || lines[it].trimEnd() == END }
        if (close == null) throw FrontMatterException("la cabecera no está cerrada: falta la segunda línea «---»", null)
        val header = parse(lines.subList(1, close).joinToString("\n"))
        val body = lines.drop(close + 1).joinToString("\n")
        return FrontMatterResult(header, body, close + 2)
    }

    override fun write(header: OutMap): String = YamlWriter.write(header)

    private fun parse(headerText: String): YamlMap {
        val settings =
            LoadSettings
                .builder()
                .setMaxAliasesForCollections(MAX_ALIASES)
                .setAllowRecursiveKeys(false)
                .build()
        val node =
            try {
                Compose(settings).composeString(headerText).orElse(null)
            } catch (e: MarkedYamlEngineException) {
                throw FrontMatterException(spanish(e), lineOf(e))
            } catch (_: YamlEngineException) {
                throw FrontMatterException("$NOT_YAML: $UNKNOWN_PROBLEM", null)
            } ?: return YamlMap(emptyList(), FIRST_LINE)
        val converter = Converter()
        val converted = converter.convert(node)
        return converted as? YamlMap
            ?: throw FrontMatterException("la cabecera debe ser una lista de claves con sus valores", converted.line)
    }

    private fun lineOf(e: MarkedYamlEngineException): Int? =
        (e.problemMark.orElse(null) ?: e.contextMark.orElse(null))?.let { it.line + FIRST_LINE }

    /**
     * The parser's problem as a Spanish phrase (spec 013 FR-017): its English text never reaches the DM; a kind of
     * problem not listed here reads [UNKNOWN_PROBLEM].
     */
    private fun spanish(e: MarkedYamlEngineException): String {
        val problem = e.problem.orEmpty()
        val context = e.context.orEmpty()
        val detail =
            when {
                "mapping values are not allowed" in problem -> "no se admite «:» aquí; ponga el valor entre comillas"
                "cannot start any token" in problem -> "carácter no permitido; ponga el valor entre comillas"
                "quoted scalar" in context -> "faltan las comillas de cierre"
                "']'" in problem || "flow sequence" in context -> "falta cerrar un «[» o una «,» entre sus elementos"
                "'}'" in problem || "flow mapping" in context -> "falta cerrar una «{» o una «,» entre sus elementos"
                "could not find expected ':'" in problem -> "falta «:» entre la clave y su valor"
                "<block end>" in problem -> "la sangría no cuadra con la de las líneas anteriores"
                else -> UNKNOWN_PROBLEM
            }
        return "$NOT_YAML: $detail"
    }

    /** Turns composed nodes into [YamlNode]s, counting them against a budget. */
    private class Converter {
        private var budget = MAX_NODES

        fun convert(node: Node): YamlNode {
            if (--budget < 0) throw FrontMatterException("la cabecera es demasiado grande", line(node))
            checkTag(node)
            return when (node) {
                is ScalarNode -> {
                    YamlScalar(node.value, node.scalarStyle != ScalarStyle.PLAIN, line(node))
                }

                is SequenceNode -> {
                    YamlList(node.value.map { convert(it) }, line(node))
                }

                is MappingNode -> {
                    map(node)
                }

                else -> {
                    throw FrontMatterException("la cabecera tiene un elemento que no se admite", line(node))
                }
            }
        }

        private fun map(node: MappingNode): YamlMap {
            val seen = HashSet<String>()
            val entries =
                node.value.map { tuple ->
                    val keyNode = tuple.keyNode
                    val key =
                        (keyNode as? ScalarNode)?.value
                            ?: throw FrontMatterException("las claves deben ser texto", line(keyNode))
                    if (!seen.add(key)) throw FrontMatterException("la clave «$key» está repetida", line(keyNode))
                    YamlEntry(key, line(keyNode), convert(tuple.valueNode))
                }
            return YamlMap(entries, line(node))
        }

        private fun checkTag(node: Node) {
            val tag = node.tag.value
            if (tag !in CORE_TAGS) {
                throw FrontMatterException("no se admiten etiquetas YAML personalizadas («$tag»)", line(node))
            }
        }

        private fun line(node: Node): Int = (node.startMark.orElse(null)?.line ?: 0) + FIRST_LINE
    }

    private companion object {
        const val BOM = ""
        const val DELIMITER = "---"
        const val END = "..."
        const val MAX_ALIASES = 50
        const val MAX_NODES = 50_000
        const val NOT_YAML = "la cabecera no es YAML válido"
        const val UNKNOWN_PROBLEM = "estructura incorrecta"
        val CORE_TAGS =
            setOf("str", "int", "float", "bool", "null", "seq", "map").map { "tag:yaml.org,2002:$it" }.toSet()

        /** The header starts on line 2 of the file, and snakeyaml counts lines from 0. */
        const val FIRST_LINE = 2
    }
}
