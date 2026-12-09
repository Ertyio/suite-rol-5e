// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkReading
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableValue

/**
 * One line of the generated `Vínculos` section: how the file reads its link to [other]. [inverted] marks a free
 * relation without inverse label seen from its target, which reads as the app shows it: `[other] → reading`.
 */
data class LinkLine(
    val reading: String,
    val other: EntityRef,
    val inverted: Boolean = false,
)

/**
 * The generated `Vínculos` section (spec 013 FR-007): every link and relation of each entity in both directions and
 * the mentions, read from the exported parts. Nothing of it is read on import.
 */
object LinksSection {
    private const val MENTIONS = "menciona"
    private const val MENTIONED = "la mencionan"
    private const val LABEL = "etiqueta"
    private const val INVERSE_LABEL = "etiqueta_inversa"
    private val PARENT = LinkReading("dentro de", "contiene")

    /**
     * The lines of every entity of [parts] (merged, one per entity). [keys] gives the declared keys of a type;
     * [mentions] are the entities each entity mentions in its texts.
     */
    fun linesOf(
        parts: List<PortablePart>,
        keys: (EntityType) -> List<PortableKey>,
        mentions: Map<EntityRef, Set<EntityRef>>,
    ): Map<EntityRef, List<LinkLine>> {
        val known = parts.map { it.ref }.toSet()
        val lines = LinkedHashMap<EntityRef, MutableSet<LinkLine>>()

        fun add(
            from: EntityRef,
            reading: String,
            to: EntityRef,
            inverted: Boolean = false,
        ) {
            if (to in known && from in known) {
                lines.getOrPut(from) { LinkedHashSet() } += LinkLine(reading, to, inverted)
            }
        }
        for (part in parts) {
            for (key in keys(part.ref.type)) {
                val value = part.header[key.name] ?: continue
                for (link in linksOf(key, value)) {
                    add(part.ref, link.fromSource, link.target)
                    add(link.target, link.fromTarget, part.ref, link.invertedOnTarget)
                }
            }
        }
        for ((source, targets) in mentions) {
            for (target in targets) {
                add(source, MENTIONS, target)
                add(target, MENTIONED, source)
            }
        }
        return lines.mapValues { it.value.toList() }
    }

    private class Link(
        val target: EntityRef,
        val fromSource: String,
        val fromTarget: String,
        val invertedOnTarget: Boolean = false,
    )

    private fun linksOf(
        key: PortableKey,
        value: PortableValue,
    ): List<Link> {
        val reading = key.reading ?: PARENT.takeIf { key.name == PackageLayout.PARENT_KEY }
        return when (key.kind) {
            PortableKind.REFERENCE -> {
                val ref = (value as? PortableValue.Reference)?.ref
                if (ref != null &&
                    reading != null
                ) {
                    listOf(Link(ref, reading.fromSource, reading.fromTarget))
                } else {
                    emptyList()
                }
            }

            PortableKind.REFERENCE_LIST, PortableKind.ENTRY_LIST -> {
                val items = (value as? PortableValue.Items)?.values.orEmpty()
                items.mapNotNull { item -> entryLink(key, reading, item) }
            }

            else -> {
                emptyList()
            }
        }
    }

    private fun entryLink(
        key: PortableKey,
        reading: LinkReading?,
        item: PortableValue,
    ): Link? {
        val fields = (item as? PortableValue.Entry)?.fields
        val target =
            when (item) {
                is PortableValue.Reference -> {
                    item.ref
                }

                is PortableValue.Entry -> {
                    key.entry.firstNotNullOfOrNull {
                        (
                            fields?.get(
                                it.name,
                            ) as? PortableValue.Reference
                        )?.ref
                    }
                }

                else -> {
                    null
                }
            } ?: return null
        val label = (fields?.get(LABEL) as? PortableValue.Text)?.value
        return when {
            label != null -> {
                val inverse = (fields?.get(INVERSE_LABEL) as? PortableValue.Text)?.value
                if (inverse != null) {
                    Link(target, label, inverse)
                } else {
                    Link(target, label, label, invertedOnTarget = true)
                }
            }

            reading != null -> {
                Link(target, reading.fromSource, reading.fromTarget)
            }

            else -> {
                null
            }
        }
    }
}
