// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.uuid.Uuid

/** The header values of the links of an entity, built from what is stored (spec 013 plan 2.2). */
internal object LinksEntries {
    fun references(
        key: String,
        fixed: List<Link>,
        holders: Map<Uuid, List<EntityRef>>,
    ): List<PortableValue> {
        val definition = FIXED_KEYS.first { it.name == key }
        return fixed
            .filter { it.kind == definition.kind && it.source.type in definition.sources }
            .map { link -> referenceItem(link, holders[link.id].orEmpty()) }
    }

    private fun referenceItem(
        link: Link,
        holders: List<EntityRef>,
    ): PortableValue =
        PortableValue.Entry(
            buildMap {
                put(LINK_ID, PortableValue.Text(link.id.toString()))
                put(DESTINATION, PortableValue.Reference(link.target))
                link.quantity?.let { put(QUANTITY_KEY, PortableValue.Text(it)) }
                link.unit?.let { put(UNIT_KEY, PortableValue.Text(it)) }
                if (holders.isNotEmpty()) put(HIGHLIGHTED_BY, referencesOf(holders))
            },
        )

    private fun referencesOf(refs: List<EntityRef>) = PortableValue.Items(refs.map { PortableValue.Reference(it) })

    fun attitudes(
        fixed: List<Link>,
        holders: Map<Uuid, List<EntityRef>>,
    ): List<PortableValue> =
        fixed
            .filter { it.kind == LinkKind.ATTITUDE_TOWARDS }
            .map { link ->
                val value = ATTITUDE_VALUES.getValue(AttitudeValue.valueOf(checkNotNull(link.attitude)))
                PortableValue.Entry(
                    buildMap {
                        put(LINK_ID, PortableValue.Text(link.id.toString()))
                        put("pj", PortableValue.Reference(link.target))
                        put("actitud", PortableValue.Text(value))
                        link.note?.takeIf { it.isNotEmpty() }?.let { put("nota", PortableValue.Text(it)) }
                        holders[link.id]?.let { put(HIGHLIGHTED_BY, referencesOf(it)) }
                    },
                )
            }

    fun relations(
        list: List<FreeRelation>,
        holders: Map<Uuid, List<EntityRef>>,
    ): List<PortableValue> =
        list.map { relation ->
            PortableValue.Entry(
                buildMap {
                    put(LINK_ID, PortableValue.Text(relation.id.toString()))
                    put(DESTINATION, PortableValue.Reference(relation.target))
                    put("etiqueta", PortableValue.Text(relation.label))
                    relation.inverseLabel?.let { put("etiqueta_inversa", PortableValue.Text(it)) }
                    if (relation.categories.isNotEmpty()) {
                        put("categorias", PortableValue.Items(relation.categories.map { PortableValue.Text(it) }))
                    }
                    VALIDITY_VALUES[relation.validity]?.let { put("vigencia", PortableValue.Text(it)) }
                    if (relation.draft) put("borrador", PortableValue.Flag(true))
                    if (relation.highlighted) put("destacada", PortableValue.Flag(true))
                    relation.description?.let { put("descripcion", PortableValue.Text(it)) }
                    holders[relation.id]?.let { put(HIGHLIGHTED_BY, referencesOf(it)) }
                    put("creado", PortableValue.Moment(relation.createdAt))
                    put("modificado", PortableValue.Moment(relation.updatedAt))
                },
            )
        }
}
