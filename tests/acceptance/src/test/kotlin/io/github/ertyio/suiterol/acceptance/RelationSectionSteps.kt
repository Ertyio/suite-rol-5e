// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `relations/relations-section.feature` (contracts: plan 010 §2.6). `GET /relations` returns rows
 * `{source, target, relation?, typed: [...]}`. An end is written `<tipo>: <clave>` (`PNJ: Elira`); a typed kind
 * is named by its chip in the scenarios (`miembro de`, `frecuenta`, `conoce`, `opera en`, `dentro de`,
 * `actitud hacia`, `rol`).
 */
class RelationSectionSteps {
    // --- Read ---

    @Cuando("consulto las relaciones de la sección")
    fun listRows() = world().get(world().campaignPath("relations"))

    /** Table fields: `entidad`, `otra entidad`, `categoría`, `relación de ficha`, `vigencia`, `clase`. */
    @Cuando("consulto las relaciones de la sección con los filtros:")
    fun listRowsFiltered(table: DataTable) {
        val filters = table.asMaps().associate { it.getValue("campo").orEmpty() to it.getValue("valor").orEmpty() }
        val query =
            filters.entries.joinToString("&") { (field, value) ->
                when (field) {
                    "entidad" -> "entityId=" + filterEntity(value)
                    "otra entidad" -> "otherEntityId=" + filterEntity(value)
                    "categoría" -> "category=" + urlEncode(value)
                    "relación de ficha" -> "typedKind=" + (TYPED_KINDS[value] ?: urlEncode(value))
                    "vigencia" -> "validity=" + (VALIDITIES[value] ?: urlEncode(value))
                    "clase" -> "kind=" + (CLASSES[value] ?: urlEncode(value))
                    else -> error("unknown filter '$field' (expected entidad, otra entidad, categoría, ...)")
                }
            }
        world().get(world().campaignPath("relations") + "?" + query)
    }

    /** Two changes in the same millisecond would have no order; steps that need one wait a moment. */
    @Cuando("pasa un instante")
    fun aMomentPasses() = Thread.sleep(MOMENT_MS)

    // --- Rows ---

    @Entonces("la respuesta tiene {int} filas")
    fun rowCount(count: Int) = assertEquals(count, rows().size, "number of rows in ${world().body}")

    /** A row with no free relation, whose typed links are exactly [kind] (spec 010 FR-003: its own row). */
    @Entonces("hay una fila de {string} hacia {string} solo con la relación de ficha {string}")
    fun typedOnlyRow(
        source: String,
        target: String,
        kind: String,
    ) {
        val row =
            assertNotNull(
                pairRows(source, target).firstOrNull { it.relation() == null },
                "no typed-only row from '$source' to '$target' in ${world().body}",
            )
        assertEquals(listOf(typedKind(kind)), row.typedKinds(), "typed links of the row '$source' -> '$target'")
    }

    @Entonces("no hay ninguna fila de {string} hacia {string}")
    fun noRow(
        source: String,
        target: String,
    ) = assertEquals(emptyList(), pairRows(source, target), "rows from '$source' to '$target'")

    /** [kinds] is a `;`-separated list of chips, in any order; `ninguna` means no typed links. */
    @Entonces(
        "la fila de {string} hacia {string} con la relación libre {string} lleva las relaciones de ficha {string}",
    )
    fun freeRowChips(
        source: String,
        target: String,
        label: String,
        kinds: String,
    ) {
        val row =
            assertNotNull(
                pairRows(source, target).firstOrNull { it.relation()?.text("label") == label },
                "no row from '$source' to '$target' with the free relation '$label' in ${world().body}",
            )
        assertEquals(expectedKinds(kinds), row.typedKinds().sorted(), "typed links of the row with '$label'")
    }

    @Entonces("todas las filas tienen relación libre")
    fun everyRowIsFree() = assertTrue(rows().all { it.relation() != null }, "a typed-only row in ${world().body}")

    @Entonces("ninguna fila tiene relación libre")
    fun noRowIsFree() = assertTrue(rows().all { it.relation() == null }, "a free row in ${world().body}")

    @Entonces("ninguna fila lleva relaciones de ficha")
    fun noRowHasChips() =
        assertTrue(rows().all { it.typedKinds().isEmpty() }, "a row with typed links in ${world().body}")

    @Entonces("la relación de ficha {string} de la fila de {string} hacia {string} tiene la actitud {string}")
    fun typedAttitude(
        kind: String,
        source: String,
        target: String,
        attitude: String,
    ) = assertEquals(
        Labels.attitude(attitude),
        typedLink(kind, source, target).text("attitude"),
        "attitude of '$source' -> '$target'",
    )

    @Entonces("la relación de ficha {string} de la fila de {string} hacia {string} tiene la nota {string}")
    fun typedNote(
        kind: String,
        source: String,
        target: String,
        note: String,
    ) = assertEquals(note, typedLink(kind, source, target).text("note"), "note of '$source' -> '$target'")

    /** Rows as the section headers read them: `Elira — hermana de → Varo`; a typed-only row reads its kind. */
    @Entonces("las filas están en este orden:")
    fun rowsInOrder(table: DataTable) = assertEquals(table.asList(), rows().map { header(it) }, "row order")

    // --- Helpers ---

    private fun rows(): List<JsonObject> = world().json.jsonArray.map { it.jsonObject }

    private fun pairRows(
        source: String,
        target: String,
    ): List<JsonObject> {
        val (sourceId, targetId) = entityEnd(source) to entityEnd(target)
        return rows().filter { it.endId("source") == sourceId && it.endId("target") == targetId }
    }

    private fun typedLink(
        kind: String,
        source: String,
        target: String,
    ): JsonObject {
        val api = typedKind(kind)
        val rows = pairRows(source, target)
        return assertNotNull(
            rows
                .flatMap { it.getValue("typed").jsonArray.map { link -> link.jsonObject } }
                .firstOrNull { it.text("kind") == api },
            "no '$kind' link from '$source' to '$target' in ${world().body}",
        )
    }

    private fun header(row: JsonObject): String {
        val source = ServerWorld.display(row.getValue("source"))
        val target = ServerWorld.display(row.getValue("target"))
        val label =
            row.relation()?.text("label")
                ?: SOURCE_READINGS.getValue(row.typedKinds().first())
        return "$source — $label → $target"
    }

    private fun filterEntity(value: String): String = if (value == "desconocida") randomId() else entityEnd(value)

    private companion object {
        const val MOMENT_MS = 15L
        val TYPED_KINDS =
            mapOf(
                "miembro de" to "MEMBER_OF",
                "frecuenta" to "FREQUENTS",
                "conoce" to "KNOWS",
                "opera en" to "OPERATES_IN",
                "dentro de" to "INSIDE",
                "actitud hacia" to "ATTITUDE_TOWARDS",
                "rol" to "ROLE",
                "es especialización de" to "SPECIALIZES",
                "tiene" to "HOLDS",
                "está en" to "LOCATED_IN",
            )
        val VALIDITIES =
            mapOf("Vigente" to "CURRENT", "Pasada" to "PAST", "Futura" to "FUTURE", "Sin indicar" to "UNSPECIFIED")
        val CLASSES = mapOf("Todas" to "ALL", "Libres" to "FREE", "De ficha" to "TYPED")

        /** Readings from the source end (spec 010 §4), by API kind. */
        val SOURCE_READINGS =
            mapOf(
                "MEMBER_OF" to "miembro de",
                "FREQUENTS" to "frecuenta",
                "KNOWS" to "conoce",
                "OPERATES_IN" to "opera en",
                "INSIDE" to "dentro de",
                "ATTITUDE_TOWARDS" to "actitud hacia",
                "ROLE" to "tiene el rol",
                "SPECIALIZES" to "es especialización de",
                "HOLDS" to "tiene",
                "LOCATED_IN" to "está en",
            )

        fun typedKind(chip: String): String =
            checkNotNull(TYPED_KINDS[chip]) { "unknown typed relation '$chip' (expected ${TYPED_KINDS.keys})" }

        fun expectedKinds(kinds: String): List<String> =
            if (kinds == "ninguna") emptyList() else splitList(kinds).map { typedKind(it.trim()) }.sorted()
    }
}

private val END = Regex("""(PNJ|PJ|ubicación|organización|clase u oficio|concepto|objeto|información): (.+)""")

/** `PNJ: Elira` -> the id of that entity in the current campaign. */
internal fun entityEnd(end: String): String {
    val parts = checkNotNull(END.matchEntire(end)) { "unknown entity end '$end' (expected '<tipo>: <clave>')" }
    return world().entityId(typeKey(parts.groupValues[1]), parts.groupValues[2])
}

internal fun JsonObject.endId(field: String): String =
    getValue(field)
        .jsonObject
        .getValue("id")
        .jsonPrimitive.content

/** The free relation of a row or of a relation result, or null. */
internal fun JsonObject.relation(): JsonObject? = this["relation"]?.takeIf { it !is JsonNull }?.jsonObject

/** The API kinds of the typed links of a row (`typed`) or of a relation result (`relation.typed`). */
internal fun JsonObject.typedKinds(): List<String> =
    getValue("typed").jsonArray.map {
        it.jsonObject
            .getValue("kind")
            .jsonPrimitive.content
    }
