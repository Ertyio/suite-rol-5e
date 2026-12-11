// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.body
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.core.entitygraph.textList
import io.github.ertyio.suiterol.features.locations.domain.Location
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** The section of the common knowledge block, owned by `knowledge` (spec 008). */
private const val COMMON_KNOWLEDGE_HEADING = "Conocimiento común"

private const val DESCRIPTION = "Descripción"
private const val SECRET = "Secreto (solo DM)"

/**
 * What the locations contribute to the portable format (spec 013 plan 2.2): the `ubicacion` keys (`dentro_de` is
 * the parent location) and the sections `Descripción` and `Secreto (solo DM)`. Import inserts parents first.
 */
class LocationPorting(
    private val repository: LocationRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = KEYS.takeIf { type == EntityType.LOCATION }.orEmpty()

    override fun sections(type: EntityType): List<PortableSection> =
        SECTIONS.takeIf { type == EntityType.LOCATION }.orEmpty()

    override fun export(): List<PortablePart> =
        repository.all().sortedBy { it.id.toString() }.map { location ->
            PortablePart(
                EntityRef(EntityType.LOCATION, location.id),
                portableHeader {
                    text("nombre", location.name)
                    text("distintivo", location.disambiguator)
                    textList("tipos", location.types)
                    reference("dentro_de", location.parentId?.let { EntityRef(EntityType.LOCATION, it) })
                    moment("creado", location.createdAt)
                    moment("modificado", location.updatedAt)
                },
                buildList {
                    location.description?.let { add(PortableText(DESCRIPTION, it)) }
                    location.secret?.let { add(PortableText(SECRET, it)) }
                },
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val own = parts.filter { it.ref.type == EntityType.LOCATION }
        val problems = own.flatMap { lengthProblems(it) }.toMutableList()
        own
            .filter { it.header.text("nombre") != null }
            .groupBy {
                NameKey.of(checkNotNull(it.header.text("nombre"))) to NameKey.of(it.header.text("distintivo").orEmpty())
            }.values
            .filter { it.size > 1 }
            .forEach { group ->
                group.sortedBy { it.ref.id.toString() }.drop(1).forEach { part ->
                    val name = checkNotNull(part.header.text("nombre"))
                    val sameDisambiguator =
                        part.header
                            .text("distintivo")
                            ?.let { " y distintivo «$it»" }
                            .orEmpty()
                    problems +=
                        PortableProblem(
                            part.ref,
                            "nombre",
                            part.header["nombre"]?.line,
                            "Otra ubicación del paquete se llama «$name»$sameDisambiguator",
                        )
                }
            }
        problems += cycleProblems(own)
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        val byId = parts.filter { it.ref.type == EntityType.LOCATION }.associateBy { it.ref.id }
        val done = mutableSetOf<Uuid>()

        fun insert(id: Uuid) {
            if (!done.add(id)) return
            val part = byId.getValue(id)
            val parent =
                part.header
                    .reference("dentro_de")
                    ?.id
                    ?.takeIf { it in byId }
            parent?.let(::insert)
            val created = part.header.moment("creado") ?: now
            repository.insert(
                Location(
                    id = id,
                    name =
                        part.header
                            .text("nombre")
                            .orEmpty()
                            .trim(),
                    disambiguator =
                        part.header
                            .text("distintivo")
                            ?.trim()
                            ?.ifEmpty { null },
                    description = part.body(DESCRIPTION),
                    types = part.header.textList("tipos"),
                    parentId = parent,
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                    secret = part.body(SECRET),
                ),
            )
        }
        byId.keys.sortedBy { it.toString() }.forEach(::insert)
    }

    override fun nameOf(part: PortablePart): String? =
        if (part.ref.type == EntityType.LOCATION) part.header.text("nombre") else null

    /** A location inside itself, or inside one inside it, is an error on each location of the cycle. */
    private fun cycleProblems(own: List<PortablePart>): List<PortableProblem> {
        val parentOf = own.associate { it.ref.id to it.header.reference("dentro_de")?.id }
        return own.mapNotNull { part ->
            val message = cycleMessage(part.ref.id, parentOf)
            message?.let { PortableProblem(part.ref, "dentro_de", part.header["dentro_de"]?.line, it) }
        }
    }

    private fun cycleMessage(
        id: Uuid,
        parentOf: Map<Uuid, Uuid?>,
    ): String? {
        val parent = parentOf[id]
        var current = parent
        val seen = mutableSetOf(id)
        while (current != null && seen.add(current)) current = parentOf[current]
        return when {
            parent == id -> "Una ubicación no puede estar dentro de sí misma"
            parent != null && current == id -> "Una ubicación no puede estar dentro de otra que está dentro de ella"
            else -> null
        }
    }

    private fun lengthProblems(part: PortablePart): List<PortableProblem> {
        val problems = mutableListOf<PortableProblem>()

        fun tooLong(
            key: String,
            max: Int,
            value: String?,
        ) {
            if (value != null && value.trim().length > max) {
                val line = part.header[key]?.line
                problems += PortableProblem(part.ref, key, line, "«$key» admite como máximo $max caracteres")
            }
        }
        tooLong("nombre", TextRules.NAME_MAX, part.header.text("nombre"))
        tooLong("distintivo", TextRules.DISAMBIGUATOR_MAX, part.header.text("distintivo"))
        part.header.textList("tipos").forEach { tooLong("tipos", TextRules.TAG_MAX, it) }
        // The block is checked by `knowledge` with its own limit of 20 000 (spec 014 FR-012, FR-024).
        for (text in part.texts.filter { it.heading != COMMON_KNOWLEDGE_HEADING }) {
            if (text.markdown.length > TextRules.LONG_TEXT_MAX) {
                val message = "La sección «${text.heading}» admite como máximo ${TextRules.LONG_TEXT_MAX} caracteres"
                problems += PortableProblem(part.ref, null, null, message)
            }
        }
        return problems
    }

    private companion object {
        val KEYS =
            listOf(
                PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre de la ubicación."),
                PortableKey(
                    "distintivo",
                    PortableKind.TEXT,
                    help = "Distintivo que separa ubicaciones con el mismo nombre.",
                ),
                PortableKey("tipos", PortableKind.TEXT_LIST, help = "Tipos libres de la ubicación (ciudad, taberna…)."),
                PortableKey(
                    "dentro_de",
                    PortableKind.REFERENCE,
                    targets = setOf(EntityType.LOCATION),
                    help = "Ubicación en la que está esta; sin valor, está en la raíz.",
                ),
                PortableKey(
                    "creado",
                    PortableKind.MOMENT,
                    help = "Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar.",
                ),
                PortableKey(
                    "modificado",
                    PortableKind.MOMENT,
                    help = "Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación.",
                ),
            )

        val SECTIONS =
            listOf(
                PortableSection(DESCRIPTION, MentionField.DESCRIPTION, "Descripción de la ubicación.", order = 10),
                PortableSection(
                    SECRET,
                    MentionField.SECRET,
                    "Parte secreta de la ubicación, solo para el DM.",
                    order = 90,
                ),
            )
    }
}
