// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.application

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
import io.github.ertyio.suiterol.core.entitygraph.moment
import io.github.ertyio.suiterol.core.entitygraph.portableHeader
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import io.github.ertyio.suiterol.features.information.domain.TEXT_MAX
import io.github.ertyio.suiterol.features.information.domain.TITLE_MAX
import kotlin.time.Instant

/**
 * What the information items contribute to the portable format (spec 013 plan 2.2): the `informacion` keys and the
 * text, which has no heading. [nameOf] is the display name of the item: its title or the first words of its text.
 */
class InfoItemPorting(
    private val repository: InfoItemRepository,
    private val plain: PlainText,
) : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = KEYS.takeIf { type == EntityType.INFORMATION }.orEmpty()

    override fun sections(type: EntityType): List<PortableSection> =
        SECTIONS.takeIf { type == EntityType.INFORMATION }.orEmpty()

    override fun export(): List<PortablePart> =
        repository.all(draft = null, rumor = null).sortedBy { it.id.toString() }.map { item ->
            PortablePart(
                item.ref,
                portableHeader {
                    text("titulo", item.title)
                    flag("borrador", item.draft)
                    flag("rumor", item.rumor)
                    moment("creado", item.createdAt)
                    moment("modificado", item.updatedAt)
                },
                listOf(PortableText(null, item.text)),
            )
        }

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        val problems = mutableListOf<PortableProblem>()
        for (part in parts.filter { it.ref.type == EntityType.INFORMATION }) {
            val title = part.header.text("titulo")
            if (title != null && title.trim().length > TITLE_MAX) {
                val message = "«titulo» admite como máximo $TITLE_MAX caracteres"
                problems += PortableProblem(part.ref, "titulo", part.header["titulo"]?.line, message)
            }
            val text = part.body(null)
            if (text.isNullOrBlank()) {
                problems += PortableProblem(part.ref, null, null, "Falta el texto de la información")
            } else if (text.trim().length > TEXT_MAX) {
                problems += PortableProblem(part.ref, null, null, "El texto admite como máximo $TEXT_MAX caracteres")
            }
        }
        return problems
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        for (part in parts.filter { it.ref.type == EntityType.INFORMATION }) {
            val created = part.header.moment("creado") ?: now
            repository.insert(
                InfoItem(
                    id = part.ref.id,
                    title =
                        part.header
                            .text("titulo")
                            ?.trim()
                            ?.ifEmpty { null },
                    text = part.body(null).orEmpty().trim(),
                    draft = part.header.flag("borrador") ?: false,
                    rumor = part.header.flag("rumor") ?: false,
                    createdAt = created,
                    updatedAt = part.header.moment("modificado") ?: created,
                ),
            )
        }
    }

    override fun nameOf(part: PortablePart): String? {
        if (part.ref.type != EntityType.INFORMATION) return null
        val now = Instant.fromEpochMilliseconds(0)
        val item =
            InfoItem(
                part.ref.id,
                part.header
                    .text("titulo")
                    ?.trim()
                    ?.ifEmpty { null },
                part.body(null).orEmpty(),
                draft = false,
                rumor = false,
                createdAt = now,
                updatedAt = now,
            )
        return item.displayName(plain::convert)
    }

    private companion object {
        val KEYS =
            listOf(
                PortableKey(
                    "titulo",
                    PortableKind.TEXT,
                    help = "Título; sin título, el nombre son las primeras palabras del texto.",
                ),
                PortableKey("borrador", PortableKind.FLAG, help = "Si todavía no es canon."),
                PortableKey("rumor", PortableKind.FLAG, help = "Si es una creencia o un rumor que puede ser falso."),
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
                PortableSection(
                    heading = "",
                    field = MentionField.TEXT,
                    help = "El texto de la información, sin encabezado; es obligatorio.",
                    order = 10,
                ),
            )
    }
}
