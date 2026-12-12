// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.entries
import io.github.ertyio.suiterol.core.entitygraph.flag
import io.github.ertyio.suiterol.core.entitygraph.items
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.core.entitygraph.textList
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.relationKey
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * What the links contribute to the portable format (spec 013 plan 2.2): the fixed links (`frecuenta`, `conoce`,
 * `miembro_de`, `opera_en`, `sobre`, `clases`, and `tiene` and `esta_en` with their `cantidad` and `unidad`), the
 * attitudes of NPCs (`actitudes`) and the free relations (`relaciones`) in the file of their source, with the
 * highlights of PCs as `destacada_por`. It owns no entity and no section; mentions are not keys, they live in the
 * texts. Fixed links have no time in the format: each list is in creation order and import recreates that order
 * (creation times are the import time plus one millisecond per link).
 *
 * A `MENTION` link is never exported. No route offers a mention link's id, so a PC cannot highlight one.
 */
class LinksPorting(
    private val links: LinkRepository,
    private val relations: FreeRelationRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = LinksKeys.of(type)

    override fun sections(type: EntityType): List<PortableSection> = emptyList()

    override fun export(): List<PortablePart> {
        val holders =
            links.allHighlights().groupBy({ it.linkId }, { EntityRef(EntityType.PC, it.holderId) })
        val fixedBySource = links.ofKinds(FIXED_KINDS, null).groupBy { it.source }
        val relationsBySource =
            relations
                .list(FreeRelationFilter())
                .sortedWith(compareBy<FreeRelation>({ it.createdAt }, { it.target.id.toString() }, { it.labelKey }))
                .groupBy { it.source }
        return (fixedBySource.keys + relationsBySource.keys)
            .sortedBy { it.id.toString() }
            .map { ref ->
                val fixed = fixedBySource[ref].orEmpty()
                PortablePart(
                    ref,
                    portableHeader {
                        for (key in keys(ref.type)) {
                            when (key.name) {
                                ATTITUDES -> {
                                    items(key.name, LinksEntries.attitudes(fixed, holders))
                                }

                                RELATIONS -> {
                                    items(
                                        key.name,
                                        LinksEntries.relations(relationsBySource[ref].orEmpty(), holders),
                                    )
                                }

                                else -> {
                                    items(key.name, LinksEntries.references(key.name, fixed, holders))
                                }
                            }
                        }
                    },
                )
            }
    }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> = LinksChecks.of(parts)

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        val clock = LinkClock(now)
        val spellings = relations.categories().associateByTo(mutableMapOf()) { relationKey(it) }
        for (part in parts) {
            importFixed(part, clock)
            for (entry in part.header.entries(RELATIONS)) importRelation(part.ref, entry, spellings, clock)
        }
    }

    override fun nameOf(part: PortablePart): String? = null

    /** The creation times of the links of an import: the import time plus one millisecond per link. */
    private class LinkClock(
        val now: Instant,
    ) {
        private var tick = 0

        fun next(): Instant = now + (tick++).milliseconds
    }

    private fun importFixed(
        part: PortablePart,
        clock: LinkClock,
    ) {
        for (fixed in FIXED_KEYS.filter { part.ref.type in it.sources }) {
            for (item in itemsOf(part.header.items(fixed.name))) {
                val quantity =
                    item.fields
                        .text(QUANTITY_KEY)
                        ?.trim()
                        ?.ifEmpty { null }
                val unit =
                    item.fields
                        .text(UNIT_KEY)
                        ?.trim()
                        ?.ifEmpty { null }
                addLink(
                    Link(
                        item.id ?: Uuid.generateV7(),
                        fixed.kind,
                        part.ref,
                        item.target,
                        clock.next(),
                        quantity = quantity,
                        unit = unit,
                    ),
                    item.holders,
                    clock.now,
                )
            }
        }
        if (part.ref.type !in ATTITUDE_SOURCES) return
        for (entry in part.header.entries(ATTITUDES)) {
            val item = destinationOf(entry)
            val value = ATTITUDE_VALUES.entries.firstOrNull { it.value == entry.fields.text("actitud") }?.key
            if (item != null && value != null) {
                val note =
                    entry.fields
                        .text("nota")
                        ?.trim()
                        ?.ifEmpty { null }
                val kind = LinkKind.ATTITUDE_TOWARDS
                val id = item.id ?: Uuid.generateV7()
                val link = Link(id, kind, part.ref, item.target, clock.next(), value.name, note)
                addLink(link, item.holders, clock.now)
            }
        }
    }

    private fun addLink(
        link: Link,
        holders: List<EntityRef>,
        now: Instant,
    ) {
        if (links.insertIfAbsent(link)) holders.forEach { links.addHighlight(link.id, it.id, now) }
    }

    private fun importRelation(
        source: EntityRef,
        entry: PortableValue.Entry,
        spellings: MutableMap<String, String>,
        clock: LinkClock,
    ) {
        val fields = entry.fields
        val target = fields.reference(DESTINATION)
        val label = fields.text("etiqueta")?.let(::oneLineOf)
        if (target == null || label == null) return
        val created = fields.moment("creado") ?: clock.next()
        val relation =
            FreeRelation(
                id = idOf(fields) ?: Uuid.generateV7(),
                source = source,
                target = target,
                label = label,
                inverseLabel = fields.text("etiqueta_inversa")?.let(::oneLineOf)?.ifEmpty { null },
                categories =
                    fields
                        .textList("categorias")
                        .map(::oneLineOf)
                        .filter { it.isNotEmpty() }
                        .distinctBy { relationKey(it) }
                        .map { spellings.getOrPut(relationKey(it)) { it } },
                validity =
                    VALIDITY_VALUES.entries.firstOrNull { it.value == fields.text("vigencia") }?.key
                        ?: RelationValidity.UNSPECIFIED,
                draft = fields.flag("borrador") ?: false,
                description = fields.text("descripcion")?.trim()?.ifEmpty { null },
                highlighted = fields.flag("destacada") ?: false,
                createdAt = created,
                updatedAt = fields.moment("modificado") ?: created,
            )
        if (relations.findByEnds(source.id, target.id, relation.labelKey) == null) {
            relations.insert(relation)
            holdersOf(fields).forEach { links.addHighlight(relation.id, it.id, clock.now) }
        }
    }
}
