// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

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
import io.github.ertyio.suiterol.core.entitygraph.image
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.core.entitygraph.textList
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import kotlin.time.Instant

/** The values of `relacion_con_la_party` in the portable format (the interface's labels, lowercase). */
private val STANCE_VALUES =
    mapOf(
        PartyStance.UNKNOWN to "desconocido",
        PartyStance.ALLY to "aliado",
        PartyStance.COMPANION to "acompañante",
        PartyStance.FORMER_COMPANION to "ex-acompañante",
        PartyStance.ENEMY to "enemigo",
    )

/** The values of `estado_narrativo` in the portable format. */
private val STATUS_VALUES =
    mapOf(
        NarrativeStatus.ALIVE to "vivo",
        NarrativeStatus.WOUNDED to "herido",
        NarrativeStatus.MISSING to "desaparecido",
        NarrativeStatus.DEAD to "muerto",
    )

private const val DESCRIPTION = "Descripción"
private const val MOTIVATIONS = "Motivaciones"
private const val SECRET = "Secreto (solo DM)"

/**
 * What the NPCs contribute to the portable format (spec 013 plan 2.2): the `pnj` keys and the sections
 * `Descripción`, `Motivaciones` and `Secreto (solo DM)`. It writes through [repository], never through the use
 * cases, so nothing is synchronised or indexed here.
 */
class NpcPorting(
    private val repository: NpcRepository,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = if (type == EntityType.NPC) KEYS else emptyList()

    override fun sections(type: EntityType): List<PortableSection> =
        if (type ==
            EntityType.NPC
        ) {
            SECTIONS
        } else {
            emptyList()
        }

    override fun export(): List<PortablePart> =
        repository.all().sortedBy { it.id.toString() }.map { npc ->
            PortablePart(
                EntityRef(EntityType.NPC, npc.id),
                portableHeader {
                    text("nombre", npc.name)
                    text("distintivo", npc.disambiguator)
                    textList("roles", npc.roles)
                    text("relacion_con_la_party", npc.partyStance?.let(STANCE_VALUES::getValue))
                    text("estado_narrativo", npc.narrativeStatus?.let(STATUS_VALUES::getValue))
                    image("retrato", npc.portraitImageId)
                    moment("creado", npc.createdAt)
                    moment("modificado", npc.updatedAt)
                },
                buildList {
                    npc.description?.let { add(PortableText(DESCRIPTION, it)) }
                    npc.motivations?.let { add(PortableText(MOTIVATIONS, it)) }
                    npc.secret?.let { add(PortableText(SECRET, it)) }
                },
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val own = parts.filter { it.ref.type == EntityType.NPC }
        val problems = mutableListOf<PortableProblem>()
        for (part in own) {
            problems += lengthProblems(part)
        }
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
                            "Otro PNJ del paquete se llama «$name»$sameDisambiguator",
                        )
                }
            }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts.filter { it.ref.type == EntityType.NPC }) {
            val created = part.header.moment("creado") ?: now
            val npc =
                Npc(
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
                    motivations = part.body(MOTIVATIONS),
                    roles = part.header.textList("roles"),
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                    partyStance = part.header.text("relacion_con_la_party")?.let { stanceOf(it) },
                    narrativeStatus = part.header.text("estado_narrativo")?.let { statusOf(it) },
                    secret = part.body(SECRET),
                )
            repository.insert(npc)
            part.header.image("retrato")?.let { repository.setPortrait(npc.id, it) }
        }
    }

    override fun nameOf(part: PortablePart): String? =
        if (part.ref.type == EntityType.NPC) part.header.text("nombre") else null

    private fun lengthProblems(part: PortablePart): List<PortableProblem> {
        val problems = mutableListOf<PortableProblem>()

        fun tooLong(
            key: String,
            what: String,
            max: Int,
            value: String?,
        ) {
            if (value != null && value.trim().length > max) {
                problems +=
                    PortableProblem(
                        part.ref,
                        key,
                        part.header[key]?.line,
                        "«$key» admite como máximo $max caracteres: $what",
                    )
            }
        }
        tooLong("nombre", "el nombre", TextRules.NAME_MAX, part.header.text("nombre"))
        tooLong("distintivo", "el distintivo", TextRules.DISAMBIGUATOR_MAX, part.header.text("distintivo"))
        part.header.textList("roles").forEach { tooLong("roles", "un rol", TextRules.TAG_MAX, it) }
        for (text in part.texts) {
            if (text.markdown.length > TextRules.LONG_TEXT_MAX) {
                problems +=
                    PortableProblem(
                        part.ref,
                        null,
                        null,
                        "La sección «${text.heading}» admite como máximo ${TextRules.LONG_TEXT_MAX} caracteres",
                    )
            }
        }
        return problems
    }

    private companion object {
        val KEYS =
            listOf(
                PortableKey("nombre", PortableKind.TEXT, required = true, help = "Nombre del PNJ."),
                PortableKey(
                    "distintivo",
                    PortableKind.TEXT,
                    help = "Distintivo que separa a PNJs con el mismo nombre.",
                ),
                PortableKey("roles", PortableKind.TEXT_LIST, help = "Roles libres del PNJ."),
                PortableKey(
                    "relacion_con_la_party",
                    PortableKind.CHOICE,
                    choices = STANCE_VALUES.values.toList(),
                    help = "Relación del PNJ con la party; sin valor es «sin indicar».",
                ),
                PortableKey(
                    "estado_narrativo",
                    PortableKind.CHOICE,
                    choices = STATUS_VALUES.values.toList(),
                    help = "Estado narrativo del PNJ; sin valor es «sin indicar».",
                ),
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
                PortableSection(DESCRIPTION, MentionField.DESCRIPTION, "Descripción del PNJ.", order = 10),
                PortableSection(MOTIVATIONS, null, "Motivaciones del PNJ.", order = 20),
                PortableSection(SECRET, MentionField.SECRET, "Parte secreta del PNJ, solo para el DM.", order = 90),
            )

        fun stanceOf(value: String): PartyStance? = STANCE_VALUES.entries.firstOrNull { it.value == value }?.key

        fun statusOf(value: String): NarrativeStatus? = STATUS_VALUES.entries.firstOrNull { it.value == value }?.key
    }
}
