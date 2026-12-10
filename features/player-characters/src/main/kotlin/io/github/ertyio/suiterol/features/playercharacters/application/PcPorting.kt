// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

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
import io.github.ertyio.suiterol.core.entitygraph.flag
import io.github.ertyio.suiterol.core.entitygraph.image
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.core.entitygraph.textList
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.time.Instant

private const val DESCRIPTION = "Descripción corta"
private const val BONDS = "Vínculos"

/**
 * What the PCs contribute to the portable format (spec 013 plan 2.2): the `pj` keys (`activo` is always written) and
 * the sections `Descripción corta` and `Vínculos` (the PC's bonds text). It writes through [repository], never
 * through the use cases, so nothing is synchronised or indexed here.
 */
class PcPorting(
    private val repository: PcRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = KEYS.takeIf { type == EntityType.PC }.orEmpty()

    override fun sections(type: EntityType): List<PortableSection> = SECTIONS.takeIf { type == EntityType.PC }.orEmpty()

    override fun export(): List<PortablePart> =
        repository.all().sortedBy { it.id.toString() }.map { pc ->
            PortablePart(
                EntityRef(EntityType.PC, pc.id),
                portableHeader {
                    text("nombre", pc.name)
                    text("distintivo", pc.disambiguator)
                    text("jugador", pc.player)
                    flag("activo", pc.active, always = true)
                    textList("roles", pc.roles)
                    image("retrato", pc.portraitImageId)
                    moment("creado", pc.createdAt)
                    moment("modificado", pc.updatedAt)
                },
                buildList {
                    pc.description?.let { add(PortableText(DESCRIPTION, it)) }
                    pc.bonds?.let { add(PortableText(BONDS, it)) }
                },
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val own = parts.filter { it.ref.type == EntityType.PC }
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
                            "Otro PJ del paquete se llama «$name»$sameDisambiguator",
                        )
                }
            }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts.filter { it.ref.type == EntityType.PC }) {
            val created = part.header.moment("creado") ?: now
            val pc =
                PlayerCharacter(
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
                    player =
                        part.header
                            .text("jugador")
                            ?.trim()
                            ?.ifEmpty { null },
                    description = part.body(DESCRIPTION),
                    bonds = part.body(BONDS),
                    active = part.header.flag("activo") ?: true,
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                    roles = part.header.textList("roles"),
                )
            repository.insert(pc)
            part.header.image("retrato")?.let { repository.setPortrait(pc.id, it) }
        }
    }

    override fun nameOf(part: PortablePart): String? =
        if (part.ref.type == EntityType.PC) part.header.text("nombre") else null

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
        tooLong("jugador", TextRules.NAME_MAX, part.header.text("jugador"))
        part.header.textList("roles").forEach { tooLong("roles", TextRules.TAG_MAX, it) }
        for (text in part.texts) {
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
                PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre del PJ."),
                PortableKey("distintivo", PortableKind.TEXT, help = "Distintivo que separa a PJs con el mismo nombre."),
                PortableKey("jugador", PortableKind.TEXT, help = "Nombre de la persona que lo juega."),
                PortableKey("activo", PortableKind.FLAG, help = "Si el PJ está activo; si falta, está activo."),
                PortableKey("roles", PortableKind.TEXT_LIST, help = "Roles libres del PJ."),
                PortableKey("retrato", PortableKind.IMAGE, help = "Imagen del retrato, de la carpeta imagenes/."),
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
                PortableSection(DESCRIPTION, MentionField.DESCRIPTION, "Descripción corta del PJ.", order = 10),
                PortableSection(BONDS, MentionField.BONDS, "Vínculos del PJ con el mundo, en texto libre.", order = 20),
            )
    }
}
