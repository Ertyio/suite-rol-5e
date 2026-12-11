// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.application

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
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import kotlin.time.Instant

private const val DESCRIPTION = "Descripción"
private const val SECRET = "Secreto (solo DM)"

/** The section of the common knowledge block, owned and limited by `knowledge` (20 000 characters). */
private const val BLOCK_HEADING = "Conocimiento común"

/**
 * What the concepts contribute to the portable format (spec 013 plan 2.2): the `concepto` keys and the
 * sections `Descripción` and `Secreto (solo DM)`.
 */
class WorldConceptPorting(
    private val repository: WorldConceptRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = KEYS.takeIf { type == EntityType.WORLD_CONCEPT }.orEmpty()

    override fun sections(type: EntityType): List<PortableSection> =
        SECTIONS.takeIf { type == EntityType.WORLD_CONCEPT }.orEmpty()

    override fun export(): List<PortablePart> =
        repository.all().sortedBy { it.id.toString() }.map { concept ->
            PortablePart(
                EntityRef(EntityType.WORLD_CONCEPT, concept.id),
                portableHeader {
                    text("nombre", concept.name)
                    text("distintivo", concept.disambiguator)
                    textList("tipos", concept.types)
                    moment("creado", concept.createdAt)
                    moment("modificado", concept.updatedAt)
                },
                buildList {
                    concept.description?.let { add(PortableText(DESCRIPTION, it)) }
                    concept.secret?.let { add(PortableText(SECRET, it)) }
                },
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val own = parts.filter { it.ref.type == EntityType.WORLD_CONCEPT }
        val problems = own.flatMap { lengthProblems(it) }.toMutableList()
        own
            .filter { it.header.text("nombre")?.isBlank() == true }
            .forEach { part ->
                problems += PortableProblem(part.ref, "nombre", part.header["nombre"]?.line, "falta la clave «nombre»")
            }
        own
            .filter { it.header.text("nombre")?.isNotBlank() == true }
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
                            "Otro concepto del paquete se llama «$name»$sameDisambiguator",
                        )
                }
            }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts.filter { it.ref.type == EntityType.WORLD_CONCEPT }) {
            val created = part.header.moment("creado") ?: now
            repository.insert(
                WorldConcept(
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
                    types = importedTypes(part.header.textList("tipos")),
                    secret = part.body(SECRET),
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                ),
            )
        }
    }

    /** The types as the application keeps them: trimmed, no blank ones, the first spelling of each (by name key). */
    private fun importedTypes(types: List<String>): List<String> =
        types
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { NameKey.of(it) }

    override fun nameOf(part: PortablePart): String? =
        if (part.ref.type == EntityType.WORLD_CONCEPT) part.header.text("nombre") else null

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
        for (text in part.texts.filter { it.heading != BLOCK_HEADING }) {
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
                PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre del concepto."),
                PortableKey(
                    "distintivo",
                    PortableKind.TEXT,
                    help = "Distintivo que separa conceptos con el mismo nombre.",
                ),
                PortableKey(
                    "tipos",
                    PortableKind.TEXT_LIST,
                    help = "Tipos libres del concepto (idioma, cultura, material…).",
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
                PortableSection(DESCRIPTION, MentionField.DESCRIPTION, "Descripción del concepto.", order = 10),
                PortableSection(
                    SECRET,
                    MentionField.SECRET,
                    "Parte secreta del concepto, solo para el DM.",
                    order = 90,
                ),
            )
    }
}
