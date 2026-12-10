// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.entries
import io.github.ertyio.suiterol.core.entitygraph.items
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.core.entitygraph.textList
import io.github.ertyio.suiterol.features.links.domain.NOTE_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_CATEGORY_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_DESCRIPTION_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_LABEL_MAX
import io.github.ertyio.suiterol.features.links.domain.relationKey

/** The checks of the links read from a package: what only `links` can see (spec 013 plan 2.2). */
internal object LinksChecks {
    /** Every problem of the links, attitudes and relations of [parts]. */
    fun of(parts: List<PortablePart>): List<PortableProblem> {
        val problems = mutableListOf<PortableProblem>()
        for (part in parts) {
            for (fixed in FIXED_KEYS.filter { part.ref.type in it.sources }) {
                checkTargets(part, fixed.name, fixed.kind, part.header.items(fixed.name), problems)
            }
            if (part.ref.type in ATTITUDE_SOURCES) checkAttitudes(part, problems)
            checkRelations(part, problems)
        }
        checkIds(parts, problems)
        return problems
    }

    /** A malformed link id, and a link id that two entries of the package carry (each file that holds it gets it). */
    private fun checkIds(
        parts: List<PortablePart>,
        problems: MutableList<PortableProblem>,
    ) {
        val holders = mutableListOf<Triple<PortablePart, String, PortableValue.Entry>>()
        for (part in parts) {
            val keys =
                FIXED_KEYS.filter { part.ref.type in it.sources }.map { it.name } +
                    listOfNotNull(ATTITUDES.takeIf { part.ref.type in ATTITUDE_SOURCES }) + RELATIONS
            for (key in keys) part.header.entries(key).forEach { holders += Triple(part, key, it) }
        }
        for ((part, key, entry) in holders) {
            malformedIdOf(entry.fields)?.let {
                problems += PortableProblem(part.ref, key, entry.line, "«$LINK_ID» no es un UUID válido: «$it»")
            }
        }
        val repeated =
            holders
                .mapNotNull { holder -> idOf(holder.third.fields)?.let { it to holder } }
                .groupBy({ it.first }, { it.second })
                .filterValues { it.size > 1 }
        for ((id, entries) in repeated) {
            for ((part, key, entry) in entries) {
                val message = "El id de vínculo «$id» está repetido en el paquete"
                problems += PortableProblem(part.ref, key, entry.line, message)
            }
        }
    }

    private fun checkTargets(
        part: PortablePart,
        key: String,
        kind: LinkKind,
        values: List<PortableValue>,
        problems: MutableList<PortableProblem>,
    ) {
        val seen = mutableSetOf<EntityRef>()
        for (item in itemsOf(values)) {
            if (!kind.admits(part.ref.type, item.target.type)) {
                problems += PortableProblem(part.ref, key, item.line, "«$key» no admite un destino de ese tipo")
            } else if (!seen.add(item.target)) {
                problems += PortableProblem(part.ref, key, item.line, "«$key» repite el mismo destino")
            }
            checkHolders(part, key, item, problems)
        }
    }

    private fun checkHolders(
        part: PortablePart,
        key: String,
        item: Item,
        problems: MutableList<PortableProblem>,
    ) {
        val message = "«$HIGHLIGHTED_BY» solo admite un PJ que sea uno de los dos extremos del vínculo"
        item.holders
            .filter { it.type != EntityType.PC || (it != part.ref && it != item.target) }
            .forEach { problems += PortableProblem(part.ref, key, item.line, message) }
    }

    private fun checkAttitudes(
        part: PortablePart,
        problems: MutableList<PortableProblem>,
    ) {
        val seen = mutableSetOf<EntityRef>()
        for (entry in part.header.entries(ATTITUDES)) {
            val item = destinationOf(entry) ?: continue

            fun problem(message: String) {
                problems += PortableProblem(part.ref, ATTITUDES, entry.line, message)
            }
            if (!LinkKind.ATTITUDE_TOWARDS.admits(part.ref.type, item.target.type)) {
                problem("«pj» de una actitud debe ser un PJ")
            } else if (!seen.add(item.target)) {
                problem("«actitudes» repite el mismo PJ")
            }
            val note =
                entry.fields
                    .text("nota")
                    ?.trim()
                    .orEmpty()
            if (note.length > NOTE_MAX) problem("«nota» admite como máximo $NOTE_MAX caracteres")
            checkHolders(part, ATTITUDES, item, problems)
        }
    }

    private fun checkRelations(
        part: PortablePart,
        problems: MutableList<PortableProblem>,
    ) {
        val seen = mutableSetOf<Pair<EntityRef, String>>()
        for (entry in part.header.entries(RELATIONS)) {
            val target = entry.fields.reference(DESTINATION) ?: continue
            val found = relationProblems(part.ref, target, entry.fields)
            val label =
                entry.fields
                    .text("etiqueta")
                    ?.let(::oneLineOf)
                    .orEmpty()
            val repeated = label.isNotEmpty() && !seen.add(target to relationKey(label))
            val all =
                found +
                    listOfNotNull("Ya hay una relación con el mismo destino y la misma etiqueta".takeIf { repeated })
            all.forEach { problems += PortableProblem(part.ref, RELATIONS, entry.line, it) }
        }
    }

    private fun relationProblems(
        source: EntityRef,
        target: EntityRef,
        fields: Map<String, PortableValue>,
    ): List<String> =
        buildList {
            if (target == source) add("Una relación no puede ser de una entidad consigo misma")
            val label = fields.text("etiqueta")?.let(::oneLineOf).orEmpty()
            if (label.isEmpty() || label.length > RELATION_LABEL_MAX) {
                add("«etiqueta» debe tener entre 1 y $RELATION_LABEL_MAX caracteres")
            }
            if (fields
                    .text("etiqueta_inversa")
                    ?.let(::oneLineOf)
                    .orEmpty()
                    .length > RELATION_LABEL_MAX
            ) {
                add("«etiqueta_inversa» admite como máximo $RELATION_LABEL_MAX caracteres")
            }
            if (fields
                    .textList(
                        "categorias",
                    ).map(::oneLineOf)
                    .any { it.isEmpty() || it.length > RELATION_CATEGORY_MAX }
            ) {
                add("Cada categoría debe tener entre 1 y $RELATION_CATEGORY_MAX caracteres")
            }
            if (fields
                    .text("descripcion")
                    ?.trim()
                    .orEmpty()
                    .length > RELATION_DESCRIPTION_MAX
            ) {
                add("«descripcion» admite como máximo $RELATION_DESCRIPTION_MAX caracteres")
            }
            if (holdersOf(fields).any { it.type != EntityType.PC || (it != source && it != target) }) {
                add("«$HIGHLIGHTED_BY» solo admite un PJ que sea uno de los dos extremos de la relación")
            }
        }
}
