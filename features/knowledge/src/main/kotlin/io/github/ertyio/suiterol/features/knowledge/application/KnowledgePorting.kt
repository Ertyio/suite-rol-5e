// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortableCopy
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.body
import io.github.ertyio.suiterol.core.entitygraph.entries
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.knowledge.domain.BLOCK_TEXT_MAX
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeRoles
import kotlin.time.Instant
import kotlin.uuid.Uuid

private const val BLOCK_HEADING = "Conocimiento común"
private const val COPIES_HEADING = "Lo que sabe"
private const val COPIES_KEY = "sabe"
private const val BLOCK_MODIFIED = "conocimiento_comun_modificado"

/**
 * What the common knowledge contributes to the portable format (spec 013 plan 2.2): the block of locations,
 * organizations and classes (`conocimiento_comun_modificado` and the section `Conocimiento común`) and the copies of a
 * PC (`sabe` and the section `Lo que sabe`). Whether a copy is out of date is not written: it is computed on read
 * (spec 008 FR-015, spec 013 FR-020).
 *
 * A copy whose source no longer exists is written with `origen_id` and no `origen`, and its subsection has no path
 * (spec 013 FR-010). On import such a copy is kept as it is; the format does not carry the type of a deleted source,
 * so it is stored with the type `ORGANIZATION`, which nothing reads for a source that does not exist; an `origen_id`
 * that is an entity of the campaign takes that entity's type. Each entry of
 * `sabe` is paired with the subsection of the same source: by `origen` when the subsection resolved to a source,
 * otherwise by the name `nombre_origen`.
 */
class KnowledgePorting(
    private val repository: KnowledgeRepository,
    private val directory: KnowledgeDirectory,
    private val roles: KnowledgeRoles,
) : PortableContributor {
    private val copyKeys =
        listOf(
            PortableKey(
                COPIES_KEY,
                PortableKind.ENTRY_LIST,
                entry =
                    listOf(
                        PortableKey(
                            "origen",
                            PortableKind.REFERENCE,
                            targets = roles.sources,
                            help = "Fichero de la ubicación, organización, clase o concepto del que se copió.",
                        ),
                        PortableKey(
                            "origen_id",
                            PortableKind.TEXT,
                            help = "Id del origen cuando ya no existe en la campaña (sin «origen»).",
                        ),
                        PortableKey(
                            "nombre_origen",
                            PortableKind.TEXT,
                            required = true,
                            help = "Nombre del origen cuando se hizo la copia.",
                        ),
                        PortableKey(
                            "copiado",
                            PortableKind.MOMENT,
                            required = true,
                            help = "Cuándo se hizo la copia (ISO 8601, UTC).",
                        ),
                    ),
                help = "Copias que tiene el PJ; el texto está en la sección «$COPIES_HEADING».",
            ),
        )

    override fun keys(type: EntityType): List<PortableKey> =
        when (roles.roleOf(type)) {
            KnowledgeRole.SOURCE -> BLOCK_KEYS
            KnowledgeRole.HOLDER -> copyKeys
            KnowledgeRole.NONE -> emptyList()
        }

    override fun sections(type: EntityType): List<PortableSection> =
        when (roles.roleOf(type)) {
            KnowledgeRole.SOURCE -> BLOCK_SECTIONS
            KnowledgeRole.HOLDER -> COPY_SECTIONS
            KnowledgeRole.NONE -> emptyList()
        }

    override fun export(): List<PortablePart> {
        val blocks =
            repository.allBlocks().map { block ->
                PortablePart(
                    block.source,
                    portableHeader { moment(BLOCK_MODIFIED, block.updatedAt) },
                    listOf(PortableText(BLOCK_HEADING, block.text)),
                )
            }
        val copies =
            repository
                .allCopies()
                .groupBy { it.pc }
                .map { (pcId, list) -> copiesPart(pcId, list) }
        return (blocks + copies).sortedBy { it.ref.id.toString() }
    }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val problems = mutableListOf<PortableProblem>()
        val idsInPackage = packageRefs.associateBy { it.id }
        for (part in parts) {
            if (part.ref.type in roles.sources && (part.body(BLOCK_HEADING)?.length ?: 0) > BLOCK_TEXT_MAX) {
                problems += PortableProblem(part.ref, null, null, "el conocimiento común supera los 20 000 caracteres")
            }
            if (part.ref.type in roles.sources && part.body(BLOCK_HEADING).isNullOrBlank()) {
                val line = part.header[BLOCK_MODIFIED]?.line
                if (line != null) {
                    problems +=
                        PortableProblem(
                            part.ref,
                            BLOCK_MODIFIED,
                            line,
                            "No hay sección «$BLOCK_HEADING»: se ignora",
                            warning = true,
                        )
                }
            }
            if (part.ref.type == EntityType.PC) checkCopies(part, idsInPackage, problems)
        }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts) {
            if (part.ref.type in roles.sources) {
                val text = part.body(BLOCK_HEADING)?.takeIf { it.isNotBlank() } ?: continue
                repository.saveBlock(CommonKnowledgeBlock(part.ref, text, part.header.moment(BLOCK_MODIFIED) ?: now))
            } else if (part.ref.type == EntityType.PC) {
                importCopies(part, now)
            }
        }
    }

    override fun nameOf(part: PortablePart): String? = null

    private fun copiesPart(
        pcId: Uuid,
        list: List<CommonKnowledgeCopy>,
    ): PortablePart {
        val sorted = list.sortedWith(compareBy({ NameKey.of(it.sourceName).value }, { it.source.id.toString() }))
        val entries =
            sorted.map { copy ->
                val exists = directory.find(copy.source.id) != null
                PortableValue.Entry(
                    buildMap {
                        if (exists) {
                            put("origen", PortableValue.Reference(copy.source))
                        } else {
                            put("origen_id", PortableValue.Text(copy.source.id.toString()))
                        }
                        put("nombre_origen", PortableValue.Text(copy.sourceName))
                        put("copiado", PortableValue.Moment(copy.copiedAt))
                    },
                )
            }
        val subsections =
            sorted.map { copy ->
                val exists = directory.find(copy.source.id) != null
                PortableCopy(copy.source.takeIf { exists }, copy.source.id, copy.sourceName, copy.text)
            }
        return PortablePart(
            EntityRef(EntityType.PC, pcId),
            portableHeader { items(COPIES_KEY, entries) },
            listOf(PortableText(COPIES_HEADING, "", subsections)),
        )
    }

    private fun checkCopies(
        part: PortablePart,
        idsInPackage: Map<Uuid, EntityRef>,
        problems: MutableList<PortableProblem>,
    ) {
        val subsections = subsectionsOf(part)
        val seen = mutableSetOf<Uuid>()
        for (origin in originsOf(part, idsInPackage)) {
            problems += originProblems(part.ref, origin, seen, subsections, roles)
        }
        for (left in subsections) {
            val message = "La subsección «${left.sourceName}» de «$COPIES_HEADING» no está en «sabe»: se ignora"
            problems += PortableProblem(part.ref, null, null, message, warning = true)
        }
    }

    private fun importCopies(
        part: PortablePart,
        now: Instant,
    ) {
        val subsections = subsectionsOf(part)
        for (origin in originsOf(part, emptyMap())) {
            val subsection = takeSubsection(subsections, origin)
            val ref = origin.ref ?: origin.id?.let(::sourceOf)
            if (subsection != null && ref != null) {
                repository.saveCopy(
                    CommonKnowledgeCopy(
                        pc = part.ref.id,
                        source = ref,
                        sourceName = origin.name.orEmpty(),
                        text = subsection.markdown,
                        copiedAt = origin.copiedAt ?: now,
                    ),
                )
            }
        }
    }

    /** The source with this id when the campaign already has it, else a deleted one (see the class comment). */
    private fun sourceOf(id: Uuid): EntityRef = directory.find(id)?.ref ?: EntityRef(EntityType.ORGANIZATION, id)

    private companion object {
        val BLOCK_KEYS =
            listOf(
                PortableKey(
                    BLOCK_MODIFIED,
                    PortableKind.MOMENT,
                    help = "Cuándo se escribió por última vez (ISO 8601, UTC); si falta, la hora de importar.",
                ),
            )

        val BLOCK_SECTIONS =
            listOf(
                PortableSection(
                    BLOCK_HEADING,
                    MentionField.COMMON_KNOWLEDGE,
                    "Lo que sabe todo el mundo de esta ubicación, organización, clase o concepto.",
                    order = 50,
                ),
            )

        val COPY_SECTIONS =
            listOf(
                PortableSection(
                    COPIES_HEADING,
                    null,
                    "Una subsección por copia, con el texto copiado.",
                    copies = true,
                    order = 30,
                ),
            )
    }
}

/** The source of an entry of `sabe`: the package entity it points to, or the id and name of a deleted one. */
private class Origin(
    val ref: EntityRef?,
    val id: Uuid?,
    val name: String?,
    val line: Int?,
    val copiedAt: Instant?,
)

private fun originsOf(
    part: PortablePart,
    idsInPackage: Map<Uuid, EntityRef>,
): List<Origin> =
    part.header.entries(COPIES_KEY).map { entry ->
        val id = entry.fields.text("origen_id")?.let { runCatching { Uuid.parse(it.trim()) }.getOrNull() }
        Origin(
            ref = entry.fields.reference("origen") ?: id?.let(idsInPackage::get),
            id = id,
            name = entry.fields.text("nombre_origen"),
            line = entry.line,
            copiedAt = entry.fields.moment("copiado"),
        )
    }

private fun subsectionsOf(part: PortablePart): MutableList<PortableCopy> =
    part.texts
        .firstOrNull { it.heading == COPIES_HEADING }
        ?.copies
        .orEmpty()
        .toMutableList()

/** Removes from [subsections] and returns the one of [origin]: by its source, or by its name for a deleted source. */
private fun takeSubsection(
    subsections: MutableList<PortableCopy>,
    origin: Origin,
): PortableCopy? {
    val found =
        subsections.firstOrNull {
            if (origin.ref != null) it.source == origin.ref else it.source == null && it.sourceName == origin.name
        }
    found?.let(subsections::remove)
    return found
}

private fun originProblems(
    pc: EntityRef,
    origin: Origin,
    seen: MutableSet<Uuid>,
    subsections: MutableList<PortableCopy>,
    roles: KnowledgeRoles,
): List<PortableProblem> {
    val sourceId = origin.ref?.id ?: origin.id
    val subsection = takeSubsection(subsections, origin)

    fun problem(
        message: String,
        warning: Boolean = false,
    ) = PortableProblem(pc, COPIES_KEY, origin.line, message, warning)
    return when {
        sourceId == null -> {
            listOf(problem("Una copia necesita «origen» u «origen_id»"))
        }

        else -> {
            listOfNotNull(
                problem("«sabe» repite el mismo origen").takeIf { !seen.add(sourceId) },
                problem("«origen» no puede tener conocimiento común")
                    .takeIf { origin.ref != null && origin.ref.type !in roles.sources },
                problem(
                    "No hay subsección de «$COPIES_HEADING» para la copia de «${origin.name}»: se ignora",
                    warning = true,
                ).takeIf { subsection == null },
            )
        }
    }
}
