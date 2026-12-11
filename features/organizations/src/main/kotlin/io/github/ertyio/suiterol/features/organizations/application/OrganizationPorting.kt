// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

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
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.core.entitygraph.textList
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import kotlin.time.Instant

/** The section of the common knowledge block, owned by `knowledge` (spec 008). */
private const val COMMON_KNOWLEDGE_HEADING = "Conocimiento común"

private const val DESCRIPTION = "Descripción"
private const val SECRET = "Secreto (solo DM)"

/**
 * What the organizations contribute to the portable format (spec 013 plan 2.2): the `organizacion` keys and the
 * sections `Descripción` and `Secreto (solo DM)`.
 */
class OrganizationPorting(
    private val repository: OrganizationRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = KEYS.takeIf { type == EntityType.ORGANIZATION }.orEmpty()

    override fun sections(type: EntityType): List<PortableSection> =
        SECTIONS.takeIf { type == EntityType.ORGANIZATION }.orEmpty()

    override fun export(): List<PortablePart> =
        repository.all().sortedBy { it.id.toString() }.map { organization ->
            PortablePart(
                EntityRef(EntityType.ORGANIZATION, organization.id),
                portableHeader {
                    text("nombre", organization.name)
                    text("distintivo", organization.disambiguator)
                    textList("tipos", organization.types)
                    moment("creado", organization.createdAt)
                    moment("modificado", organization.updatedAt)
                },
                buildList {
                    organization.description?.let { add(PortableText(DESCRIPTION, it)) }
                    organization.secret?.let { add(PortableText(SECRET, it)) }
                },
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val own = parts.filter { it.ref.type == EntityType.ORGANIZATION }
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
                            "Otra organización del paquete se llama «$name»$sameDisambiguator",
                        )
                }
            }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts.filter { it.ref.type == EntityType.ORGANIZATION }) {
            val created = part.header.moment("creado") ?: now
            repository.insert(
                Organization(
                    id = part.ref.id,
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
                    secret = part.body(SECRET),
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                ),
            )
        }
    }

    override fun nameOf(part: PortablePart): String? =
        if (part.ref.type == EntityType.ORGANIZATION) part.header.text("nombre") else null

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
                PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre de la organización."),
                PortableKey(
                    "distintivo",
                    PortableKind.TEXT,
                    help = "Distintivo que separa organizaciones con el mismo nombre.",
                ),
                PortableKey(
                    "tipos",
                    PortableKind.TEXT_LIST,
                    help = "Tipos libres de la organización (gremio, culto…).",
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
                PortableSection(DESCRIPTION, MentionField.DESCRIPTION, "Descripción de la organización.", order = 10),
                PortableSection(
                    SECRET,
                    MentionField.SECRET,
                    "Parte secreta de la organización, solo para el DM.",
                    order = 90,
                ),
            )
    }
}
