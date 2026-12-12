// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.links.domain.Quantity
import io.github.ertyio.suiterol.features.links.domain.UNIT_MAX

// A message may name a file by the id of its entity as {ruta:<uuid>}; portability shows it as the file's path.
private const val PATH_MARK = "{ruta:"
private const val PATH_END = "}"

/** The checks of the entries of `tiene` and `esta_en` that only `links` can make (spec 016 FR-022). */
internal object HoldingChecks {
    /** The pair of a "Tiene" or an "Está en" is named by the file it points to; other keys keep their message. */
    fun repeatedMessage(
        key: String,
        item: Item,
    ): String =
        if (FIXED_KEYS.first { it.name == key }.amounts) {
            "«$key» repite el vínculo con $PATH_MARK${item.target.id}$PATH_END"
        } else {
            "«$key» repite el mismo destino"
        }

    /** The `cantidad` and the `unidad` of an entry of a key that has them. */
    fun amounts(
        part: PortablePart,
        key: String,
        item: Item,
        problems: MutableList<PortableProblem>,
    ) {
        if (!FIXED_KEYS.first { it.name == key }.amounts) return
        val quantity =
            item.fields
                .text(QUANTITY_KEY)
                ?.trim()
                ?.ifEmpty { null }
        if (quantity != null && Quantity.check(quantity) != null) {
            problems +=
                PortableProblem(part.ref, key, item.line, "«$QUANTITY_KEY» no es una cantidad válida: $quantity")
        }
        val unit = item.fields.text(UNIT_KEY)?.trim()
        if (unit != null && unit.length > UNIT_MAX) {
            problems += PortableProblem(part.ref, key, item.line, "«$UNIT_KEY» supera los $UNIT_MAX caracteres")
        }
    }
}
