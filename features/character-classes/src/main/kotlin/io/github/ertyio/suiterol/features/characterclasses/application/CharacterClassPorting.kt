// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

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
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.time.Instant

private const val DESCRIPTION = "Descripción"

/** The section of the common knowledge block, owned and limited by `knowledge` (20 000 characters). */
private const val BLOCK_HEADING = "Conocimiento común"

/**
 * What the classes contribute to the portable format (spec 013 plan 2.2, spec 014 FR-023): the `clase` keys and the
 * section `Descripción`, which goes before the common knowledge block that belongs to `features/knowledge`. Class
 * names are unique ignoring case and accents.
 */
class CharacterClassPorting(
    private val repository: CharacterClassRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> =
        KEYS.takeIf { type == EntityType.CHARACTER_CLASS }.orEmpty()

    override fun sections(type: EntityType): List<PortableSection> =
        SECTIONS.takeIf { type == EntityType.CHARACTER_CLASS }.orEmpty()

    override fun export(): List<PortablePart> =
        repository.all().sortedBy { it.id.toString() }.map { characterClass ->
            PortablePart(
                EntityRef(EntityType.CHARACTER_CLASS, characterClass.id),
                portableHeader {
                    text("nombre", characterClass.name)
                    moment("creado", characterClass.createdAt)
                    moment("modificado", characterClass.updatedAt)
                },
                listOfNotNull(characterClass.description?.let { PortableText(DESCRIPTION, it) }),
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val own = parts.filter { it.ref.type == EntityType.CHARACTER_CLASS && it.header.text("nombre") != null }
        val problems = mutableListOf<PortableProblem>()
        for (part in own) {
            val name = checkNotNull(part.header.text("nombre"))
            if (name.trim().length > TextRules.NAME_MAX) {
                val message = "«nombre» admite como máximo ${TextRules.NAME_MAX} caracteres"
                problems += PortableProblem(part.ref, "nombre", part.header["nombre"]?.line, message)
            }
        }
        for (part in parts.filter { it.ref.type == EntityType.CHARACTER_CLASS }) {
            for (text in part.texts.filter { it.heading != BLOCK_HEADING }) {
                if (text.markdown.length > TextRules.LONG_TEXT_MAX) {
                    val max = TextRules.LONG_TEXT_MAX
                    val message = "La sección «${text.heading}» admite como máximo $max caracteres"
                    problems += PortableProblem(part.ref, null, null, message)
                }
            }
        }
        own
            .groupBy { NameKey.of(checkNotNull(it.header.text("nombre"))) }
            .values
            .filter { it.size > 1 }
            .forEach { group ->
                group.sortedBy { it.ref.id.toString() }.drop(1).forEach { part ->
                    val name = checkNotNull(part.header.text("nombre"))
                    problems +=
                        PortableProblem(
                            part.ref,
                            "nombre",
                            part.header["nombre"]?.line,
                            "Otra clase del paquete se llama «$name» (sin contar mayúsculas ni acentos)",
                        )
                }
            }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts.filter { it.ref.type == EntityType.CHARACTER_CLASS }) {
            val created = part.header.moment("creado") ?: now
            repository.insert(
                CharacterClass(
                    id = part.ref.id,
                    name =
                        part.header
                            .text("nombre")
                            .orEmpty()
                            .trim(),
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                    description = part.body(DESCRIPTION),
                ),
            )
        }
    }

    override fun nameOf(part: PortablePart): String? =
        if (part.ref.type == EntityType.CHARACTER_CLASS) part.header.text("nombre") else null

    private companion object {
        val SECTIONS =
            listOf(
                PortableSection(DESCRIPTION, MentionField.DESCRIPTION, "Descripción de la clase u oficio.", order = 10),
            )

        val KEYS =
            listOf(
                PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre de la clase u oficio."),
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
    }
}
