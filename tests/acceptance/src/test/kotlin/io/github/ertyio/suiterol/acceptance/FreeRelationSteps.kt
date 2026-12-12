// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `relations/free-relations.feature` and the free-relation scenarios of the deletion and search features
 * (contracts: plan 009 §2.4). An entity end is written `<tipo>: <clave>` (`PNJ: Elira`, `información: El faro...`);
 * a relation is named in the scenarios by its label (the one the server answered when it was created or last
 * edited). The text of a relation as read from an end (spec 009 §4) is computed in the web, so the API steps check
 * source, target, label and inverse label, not a rendered text.
 */
class FreeRelationSteps {
    private val relationIds = mutableMapOf<String, String>()

    // --- Create ---

    @Dado("que existe la relación libre de {string} hacia {string} con la etiqueta {string}")
    fun givenRelation(
        source: String,
        target: String,
        label: String,
    ) = givenCreate(source, target, label)

    @Dado(
        "que existe la relación libre de {string} hacia {string} con la etiqueta {string} " +
            "y la etiqueta inversa {string}",
    )
    fun givenRelationWithInverse(
        source: String,
        target: String,
        label: String,
        inverse: String,
    ) = givenCreate(source, target, label, jsonObject("inverseLabel" to inverse))

    @Dado("que existe la relación libre de {string} hacia {string} con la etiqueta {string} y estos datos:")
    fun givenRelationWithData(
        source: String,
        target: String,
        label: String,
        table: DataTable,
    ) = givenCreate(source, target, label, dataPayload(table))

    @Cuando("creo la relación libre de {string} hacia {string} con la etiqueta {string}")
    fun createRelation(
        source: String,
        target: String,
        label: String,
    ) = create(source, target, label)

    @Cuando("creo la relación libre de {string} hacia {string} con la etiqueta {string} y la etiqueta inversa {string}")
    fun createRelationWithInverse(
        source: String,
        target: String,
        label: String,
        inverse: String,
    ) = create(source, target, label, jsonObject("inverseLabel" to inverse))

    @Cuando("creo la relación libre de {string} hacia {string} con la etiqueta {string} y estos datos:")
    fun createRelationWithData(
        source: String,
        target: String,
        label: String,
        table: DataTable,
    ) = create(source, target, label, dataPayload(table))

    /** [field] is `label` or `inverseLabel`; the other required fields are sent valid. */
    @Cuando("intento crear una relación libre de {string} hacia {string} con el campo {string} de {int} caracteres")
    fun createWithLongField(
        source: String,
        target: String,
        field: String,
        length: Int,
    ) {
        val long = "x".repeat(length)
        if (field == "label") {
            create(source, target, long)
        } else {
            create(source, target, "hermana de", jsonObject(field to long))
        }
    }

    @Cuando("intento crear una relación libre de {string} hacia {string} con una categoría de {int} caracteres")
    fun createWithLongCategory(
        source: String,
        target: String,
        length: Int,
    ) = create(source, target, "hermana de", jsonObject("categories" to listOf("x".repeat(length))))

    @Cuando("intento crear una relación libre de {string} hacia {string} con una etiqueta de dos líneas")
    fun createWithTwoLineLabel(
        source: String,
        target: String,
    ) = create(source, target, "hermana\nde")

    @Cuando("intento crear una relación libre de {string} hacia {string} con la etiqueta en blanco")
    fun createWithBlankLabel(
        source: String,
        target: String,
    ) = create(source, target, "   ")

    @Cuando("creo una relación libre de un elemento desconocido hacia {string} con la etiqueta {string}")
    fun createFromUnknown(
        target: String,
        label: String,
    ) = post(randomId(), endId(target), label, jsonObject())

    // --- Read ---

    @Cuando("consulto la relación {string}")
    fun readRelation(label: String) = world().get(relationPath(label))

    @Cuando("consulto una relación desconocida")
    fun readUnknownRelation() = world().get(world().campaignPath("relations", randomId()))

    @Cuando("consulto las relaciones libres")
    fun listRelations() = world().get(world().campaignPath("relations"))

    /** Table fields: `entidad`, `otra entidad`, `categoría`, `vigencia` (`desconocida`: an unknown entity). */
    @Cuando("consulto las relaciones libres con los filtros:")
    fun listRelationsFiltered(table: DataTable) {
        val filters = table.asMaps().associate { it.getValue("campo").orEmpty() to it.getValue("valor").orEmpty() }
        val query =
            filters.entries.joinToString("&") { (field, value) ->
                when (field) {
                    "entidad" -> "entityId=" + filterEntity(value)
                    "otra entidad" -> "otherEntityId=" + filterEntity(value)
                    "categoría" -> "category=" + urlEncode(value)
                    "vigencia" -> "validity=" + (VALIDITIES[value] ?: urlEncode(value))
                    else -> error("unknown filter '$field' (expected entidad, otra entidad, categoría, vigencia)")
                }
            }
        world().get(world().campaignPath("relations") + "?" + query)
    }

    @Cuando("consulto las etiquetas sugeridas para {string}")
    fun readLabelSuggestions(text: String) =
        world().get(world().campaignPath("relation-labels") + "?q=" + urlEncode(text))

    @Cuando("consulto las categorías sugeridas")
    fun readCategorySuggestions() = world().get(world().campaignPath("relation-categories"))

    // --- Edit ---

    @Cuando("cambio la etiqueta de la relación {string} a {string}")
    fun changeLabel(
        label: String,
        newLabel: String,
    ) = patch(label, jsonObject("label" to newLabel))

    @Cuando("cambio la etiqueta inversa de la relación {string} a {string}")
    fun changeInverse(
        label: String,
        inverse: String,
    ) = patch(label, jsonObject("inverseLabel" to inverse))

    @Cuando("quito la etiqueta inversa de la relación {string}")
    fun clearInverse(label: String) = patch(label, jsonObject("inverseLabel" to ""))

    @Cuando("cambio las categorías de la relación {string} a {string}")
    fun changeCategories(
        label: String,
        categories: String,
    ) = patch(label, jsonObject("categories" to splitList(categories)))

    @Cuando("cambio la vigencia de la relación {string} a {string}")
    fun changeValidity(
        label: String,
        validity: String,
    ) = patch(label, jsonObject("validity" to validity(validity)))

    @Cuando("cambio la descripción de la relación {string} a {string}")
    fun changeDescription(
        label: String,
        description: String,
    ) = patch(label, jsonObject("description" to description))

    @Cuando("marco la relación {string} como borrador")
    fun markDraft(label: String) = patch(label, jsonObject("draft" to true))

    @Cuando("leo desde el otro extremo la relación {string}")
    fun readFromOtherEnd(label: String) = patch(label, jsonObject("invert" to true))

    @Cuando("destaco la relación {string}")
    fun highlight(label: String) = patch(label, jsonObject("highlighted" to true))

    @Cuando("quito el destacado de la relación {string}")
    fun unhighlight(label: String) = patch(label, jsonObject("highlighted" to false))

    @Dado("que la relación {string} está destacada")
    fun givenHighlighted(label: String) {
        highlight(label)
        assertEquals(200, world().status, "setup highlight failed: ${world().body}")
    }

    @Cuando("elimino la relación {string}")
    fun deleteRelation(label: String) = world().delete(relationPath(label))

    // --- Assertions on a relation (single answer or an item of a list) ---

    @Entonces("la relación {string} de la respuesta va de {string} hacia {string}")
    fun relationGoesFromTo(
        label: String,
        source: String,
        target: String,
    ) {
        val relation = relationInResponse(label)
        assertEquals(
            endId(source),
            relation
                .getValue("source")
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content,
            "source",
        )
        assertEquals(
            endId(target),
            relation
                .getValue("target")
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content,
            "target",
        )
    }

    @Entonces("la relación {string} de la respuesta tiene la etiqueta inversa {string}")
    fun relationHasInverse(
        label: String,
        inverse: String,
    ) = assertEquals(inverse, relationInResponse(label).text("inverseLabel"), "inverse label of '$label'")

    @Entonces("la relación {string} de la respuesta no tiene etiqueta inversa")
    fun relationHasNoInverse(label: String) =
        assertEquals(null, relationInResponse(label).text("inverseLabel"), "inverse label of '$label'")

    @Entonces("la respuesta incluye la relación {string}")
    fun responseIncludes(label: String) {
        relationInResponse(label)
    }

    @Entonces("la respuesta no incluye la relación {string}")
    fun responseLacks(label: String) {
        val labels = responseRelations().map { it.text("label") }
        assertTrue(label !in labels, "relations $labels should not include '$label'")
    }

    @Entonces("las relaciones de la lista están en este orden:")
    fun relationsInOrder(table: DataTable) =
        assertEquals(table.asList(), responseRelations().map { it.text("label") }, "relation order")

    /** The validity as the scenarios name it ("Vigente", "Pasada", "Futura", "Sin indicar"). */
    @Entonces("la vigencia de la respuesta es {string}")
    fun responseValidityIs(validity: String) =
        assertEquals(validity(validity), world().json.jsonObject.text("validity"), "validity; body: ${world().body}")

    @Entonces("la vigencia de la relación {string} de la respuesta es {string}")
    fun relationValidityIs(
        label: String,
        validity: String,
    ) = assertEquals(validity(validity), relationInResponse(label).text("validity"), "validity of '$label'")

    // --- Assertions on suggestions ---

    @Entonces("las etiquetas sugeridas, en orden, son:")
    fun labelSuggestionsInOrder(table: DataTable) =
        assertEquals(table.asList(), suggestions().map { it.text("text") }, "suggested labels")

    @Entonces("las etiquetas sugeridas incluyen {string}")
    fun suggestionsInclude(text: String) = assertNotNull(suggestion(text), "no suggestion '$text' in ${world().body}")

    @Entonces("las etiquetas sugeridas no incluyen {string}")
    fun suggestionsLack(text: String) =
        assertEquals(null, suggestion(text), "'$text' should not be suggested: ${world().body}")

    @Entonces("la etiqueta sugerida {string} propone la inversa {string}")
    fun suggestionPairedWith(
        text: String,
        inverse: String,
    ) = assertEquals(inverse, assertNotNull(suggestion(text), "no suggestion '$text'").text("pairedWith"), "pairedWith")

    @Entonces("la etiqueta sugerida {string} no propone inversa")
    fun suggestionHasNoPair(text: String) =
        assertEquals(null, assertNotNull(suggestion(text), "no suggestion '$text'").text("pairedWith"), "pairedWith")

    @Entonces("la etiqueta sugerida {string} se ha usado {int} veces")
    fun suggestionUses(
        text: String,
        uses: Int,
    ) = assertEquals(
        uses,
        assertNotNull(suggestion(text), "no suggestion '$text'")
            .getValue("uses")
            .jsonPrimitive.content
            .toInt(),
        "uses of '$text'",
    )

    @Entonces("las primeras doce categorías sugeridas son las de siempre")
    fun firstTwelveCategories() = assertEquals(CATEGORIES, categories().take(CATEGORIES.size), "first categories")

    /** [expected] is `;`-separated, in order; an empty text means there are none. */
    @Entonces("después de las doce, las categorías sugeridas son {string}")
    fun categoriesAfterTwelve(expected: String) =
        assertEquals(splitList(expected), categories().drop(CATEGORIES.size), "categories after the twelve")

    // --- Helpers ---

    private fun givenCreate(
        source: String,
        target: String,
        label: String,
        extra: JsonObject = jsonObject(),
    ) {
        create(source, target, label, extra)
        assertEquals(201, world().status, "setup of relation '$label' failed: ${world().body}")
    }

    private fun create(
        source: String,
        target: String,
        label: String,
        extra: JsonObject = jsonObject(),
    ) = post(endId(source), endId(target), label, extra)

    private fun post(
        sourceId: String,
        targetId: String,
        label: String,
        extra: JsonObject,
    ) {
        val w = world()
        val payload =
            buildJsonObject {
                put("sourceId", sourceId)
                put("targetId", targetId)
                put("label", label)
                for ((field, value) in extra) put(field, value)
            }
        w.post(w.campaignPath("relations"), payload)
        if (w.status == 201) remember(w.json.jsonObject)
        tick()
    }

    private fun patch(
        label: String,
        payload: JsonObject,
    ) {
        val w = world()
        w.patch(relationPath(label), payload)
        if (w.status == 200) {
            relationIds.remove(label)
            remember(w.json.jsonObject)
        }
        tick()
    }

    private fun remember(relation: JsonObject) {
        relationIds[relation.getValue("label").jsonPrimitive.content] = relation.getValue("id").jsonPrimitive.content
    }

    private fun relationPath(label: String): String {
        val id =
            checkNotNull(relationIds[label]) { "no relation '$label' in this scenario (known: ${relationIds.keys})" }
        return world().campaignPath("relations", id)
    }

    /** Table fields: `etiqueta inversa`, `categorías` (`;`-separated), `vigencia`, `borrador`, `descripción`. */
    private fun dataPayload(table: DataTable): JsonObject {
        val data = table.asMaps().associate { it.getValue("campo").orEmpty() to it.getValue("valor").orEmpty() }
        return buildJsonObject {
            for ((field, value) in data) {
                when (field) {
                    "etiqueta inversa" -> put("inverseLabel", value)
                    "categorías" -> put("categories", JsonArray(splitList(value).map { JsonPrimitive(it) }))
                    "vigencia" -> put("validity", validity(value))
                    "borrador" -> put("draft", value == "sí")
                    "descripción" -> put("description", value)
                    else -> error("unknown field '$field'")
                }
            }
        }
    }

    private fun validity(label: String): String =
        checkNotNull(VALIDITIES[label]) { "unknown validity '$label' (expected ${VALIDITIES.keys})" }

    /** `PNJ: Elira` -> the id of that entity in the current campaign. */
    private fun endId(end: String): String {
        val parts = checkNotNull(END.matchEntire(end)) { "unknown entity end '$end' (expected '<tipo>: <clave>')" }
        return world().entityId(typeKey(parts.groupValues[1]), parts.groupValues[2])
    }

    private fun filterEntity(value: String): String = if (value == "desconocida") randomId() else endId(value)

    /**
     * The free relations of the answer: the answer itself, or, for the list (rows since spec 010), the free relation
     * of each row; a row of typed links alone has none and is skipped.
     */
    private fun responseRelations(): List<JsonObject> {
        val json = world().json
        return if (json is JsonArray) {
            json.mapNotNull { (it.jsonObject["relation"] as? JsonObject) }
        } else {
            listOf(json.jsonObject)
        }
    }

    private fun relationInResponse(label: String): JsonObject =
        assertNotNull(
            responseRelations().firstOrNull { it.text("label") == label },
            "no relation '$label' in ${world().body}",
        )

    private fun suggestions(): List<JsonObject> = world().json.jsonArray.map { it.jsonObject }

    private fun suggestion(text: String): JsonObject? = suggestions().firstOrNull { it.text("text") == text }

    private fun categories(): List<String> = world().json.jsonArray.map { it.jsonPrimitive.content }

    private fun tick() = Thread.sleep(CLOCK_TICK_MS)

    private companion object {
        const val CLOCK_TICK_MS = 5L
        val END = Regex("""(PNJ|PJ|ubicación|organización|clase u oficio|concepto|objeto|información): (.+)""")
        val VALIDITIES =
            mapOf("Vigente" to "CURRENT", "Pasada" to "PAST", "Futura" to "FUTURE", "Sin indicar" to "UNSPECIFIED")
        val CATEGORIES =
            listOf(
                "parentesco",
                "amistad",
                "íntima",
                "profesional",
                "comercial",
                "política",
                "militar",
                "jerárquica",
                "ideológica o religiosa",
                "deuda u obligación",
                "enemistad",
                "rivalidad",
            )
    }
}
