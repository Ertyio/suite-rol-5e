// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `information.feature`, `marks.feature` and `information-view.feature`
 * (contracts: plan 006 §2.6). An information item is named in the scenarios by its display name
 * (its title, or the start of its text when it has none).
 */
class InformationSteps {
    @Dado("que existe la información {string}")
    fun informationExists(text: String) = givenInformation(jsonObject("text" to text))

    @Dado("que existe la información {string} con el título {string}")
    fun informationExistsWithTitle(
        text: String,
        title: String,
    ) = givenInformation(jsonObject("title" to title, "text" to text))

    @Dado("que la información {string} es un borrador")
    fun informationIsDraft(key: String) = givenPatch(key, jsonObject("draft" to true))

    @Dado("que la información {string} es un rumor")
    fun informationIsRumor(key: String) = givenPatch(key, jsonObject("rumor" to true))

    @Dado("que la información {string} está vinculada a la entidad de tipo {string} {string}")
    fun informationLinkedGiven(
        key: String,
        kind: String,
        entity: String,
    ) {
        linkAbout(key, kind, entity)
        assertEquals(204, world().status, "setup of the about link failed: ${world().body}")
    }

    @Cuando("creo la información con el texto {string}")
    fun createInformation(text: String) = createInformation(jsonObject("text" to text))

    @Cuando("creo la información con el título {string} y el texto {string}")
    fun createInformationWithTitle(
        title: String,
        text: String,
    ) = createInformation(jsonObject("title" to title, "text" to text))

    @Cuando("creo la información con el texto {string} vinculada a la entidad de tipo {string} {string}")
    fun createInformationLinked(
        text: String,
        kind: String,
        entity: String,
    ) = createInformation(jsonObject("text" to text, "aboutEntityId" to entityId(kind, entity)))

    @Cuando("creo la información con el texto {string} vinculada a una entidad desconocida")
    fun createInformationLinkedToUnknown(text: String) =
        createInformation(jsonObject("text" to text, "aboutEntityId" to randomId()))

    /** [field] is `title` or `text`; the other field is sent valid. */
    @Cuando("intento crear una información con el campo {string} de {int} caracteres")
    fun createInformationWithLongField(
        field: String,
        length: Int,
    ) {
        val long = "x".repeat(length)
        val payload =
            if (field ==
                "title"
            ) {
                jsonObject("title" to long, "text" to "Texto")
            } else {
                jsonObject("text" to long)
            }
        createInformation(payload)
    }

    @Cuando("cambio el título de la información {string} a {string}")
    fun changeTitle(
        key: String,
        title: String,
    ) = patchInformation(key, jsonObject("title" to title))

    @Cuando("quito el título de la información {string}")
    fun clearTitle(key: String) = patchInformation(key, buildJsonObject { put("title", JsonNull) })

    @Cuando("cambio el texto de la información {string} a {string}")
    fun changeText(
        key: String,
        text: String,
    ) = patchInformation(key, jsonObject("text" to text))

    @Cuando("vacío el texto de la información {string}")
    fun blankText(key: String) = patchInformation(key, jsonObject("text" to "   "))

    @Cuando("marco la información {string} como borrador")
    fun markDraft(key: String) = patchInformation(key, jsonObject("draft" to true))

    @Cuando("quito la marca de borrador a la información {string}")
    fun unmarkDraft(key: String) = patchInformation(key, jsonObject("draft" to false))

    @Cuando("marco la información {string} como rumor")
    fun markRumor(key: String) = patchInformation(key, jsonObject("rumor" to true))

    @Cuando("quito la marca de rumor a la información {string}")
    fun unmarkRumor(key: String) = patchInformation(key, jsonObject("rumor" to false))

    @Cuando("vinculo la información {string} a la entidad de tipo {string} {string}")
    fun link(
        key: String,
        kind: String,
        entity: String,
    ) = linkAbout(key, kind, entity)

    @Cuando("vinculo la información {string} a una entidad desconocida")
    fun linkUnknown(key: String) {
        val w = world()
        w.put(w.campaignPath("information", infoId(key), "about", randomId()))
    }

    @Cuando("desvinculo la información {string} de la entidad de tipo {string} {string}")
    fun unlink(
        key: String,
        kind: String,
        entity: String,
    ) {
        val w = world()
        w.delete(w.campaignPath("information", infoId(key), "about", entityId(kind, entity)))
        tick()
    }

    @Cuando("consulto la información {string}")
    fun getInformation(key: String) {
        val w = world()
        w.get(w.campaignPath("information", infoId(key)))
    }

    @Cuando("elimino la información {string}")
    fun deleteInformation(key: String) {
        val w = world()
        w.delete(w.campaignPath("information", infoId(key)))
    }

    @Cuando("elimino una información desconocida")
    fun deleteUnknownInformation() {
        val w = world()
        w.delete(w.campaignPath("information", randomId()))
    }

    @Cuando("consulto la lista de información")
    fun listInformation() = world().get(world().campaignPath("information"))

    /** Rows: `Canon`, `Rumor`, `Vínculos` or `Entidad`, then the value (`Borrador`, `Solo rumores`, `PNJ Elira`...). */
    @Cuando("consulto la lista de información con los filtros:")
    fun listInformationFiltered(table: DataTable) {
        val query =
            table.asLists(String::class.java).joinToString("&") {
                filterParameter(checkNotNull(it[0]), checkNotNull(it[1]))
            }
        world().get(world().campaignPath("information") + "?" + query)
    }

    @Entonces("la lista de información tiene {int} elementos")
    fun listSize(size: Int) = assertEquals(size, listRows().size, "rows of ${world().body}")

    @Entonces("la lista de información contiene a {string}")
    fun listContains(key: String) = assertTrue(key in names(), "list ${names()} lacks '$key'")

    @Entonces("la lista de información no contiene a {string}")
    fun listLacks(key: String) = assertTrue(key !in names(), "list ${names()} should not contain '$key'")

    @Entonces("la lista de información está en este orden:")
    fun listOrder(table: DataTable) = assertEquals(table.asList(), names(), "order of the list")

    @Entonces("en la lista de información, {string} tiene {string} igual a {string}")
    fun rowField(
        key: String,
        field: String,
        expected: String,
    ) = assertEquals(expected, row(key).getValue(field).jsonPrimitive.content, "'$field' of '$key'")

    @Entonces("en la lista de información, {string} trata de {string}")
    fun rowAbout(
        key: String,
        entity: String,
    ) {
        val about = row(key).getValue("about").jsonArray.map { ServerWorld.display(it) }
        assertTrue(entity in about, "'$key' is about $about, not '$entity'")
    }

    @Entonces("en la lista de información, {string} no trata de nada")
    fun rowAboutNothing(key: String) = assertEquals(JsonArray(emptyList()), row(key).getValue("about"))

    @Entonces("en la lista de información, {string} trata de {string} de tipo {string}")
    fun rowAboutType(
        key: String,
        entity: String,
        type: String,
    ) {
        val about = row(key).getValue("about").jsonArray.map { it.jsonObject }
        val found = about.firstOrNull { ServerWorld.display(it) == entity }
        assertEquals(type, assertNotNull(found, "'$key' is not about '$entity'").getValue("type").jsonPrimitive.content)
    }

    @Entonces("la información {string} trata de la entidad de tipo {string} {string}")
    fun isAbout(
        key: String,
        kind: String,
        entity: String,
    ) = assertTrue(aboutIds(key).contains(entityId(kind, entity)), "'$key' is not about '$entity'")

    @Entonces("la información {string} no trata de la entidad de tipo {string} {string}")
    fun isNotAbout(
        key: String,
        kind: String,
        entity: String,
    ) = assertTrue(!aboutIds(key).contains(entityId(kind, entity)), "'$key' should not be about '$entity'")

    @Entonces("la información {string} trata de {int} entidades")
    fun aboutCount(
        key: String,
        count: Int,
    ) = assertEquals(count, aboutIds(key).size, "links of '$key'")

    @Entonces("el resultado {string} tiene {string} igual a {string}")
    fun resultField(
        key: String,
        field: String,
        expected: String,
    ) {
        val results =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .map { it.jsonObject }
        val result = assertNotNull(results.firstOrNull { ServerWorld.display(it) == key }, "no result '$key'")
        assertEquals(expected, result.getValue(field).jsonPrimitive.content, "'$field' of result '$key'")
    }

    /** The whole fragment, highlighted or not, joined. */
    @Entonces("el fragmento del resultado {string} no contiene {string}")
    fun fragmentLacks(
        key: String,
        text: String,
    ) {
        val results =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .map { it.jsonObject }
        val result = assertNotNull(results.firstOrNull { ServerWorld.display(it) == key }, "no result '$key'")
        val fragment =
            assertNotNull(result["fragment"], "result '$key' has no fragment")
                .jsonArray
                .joinToString("") {
                    it.jsonObject
                        .getValue("text")
                        .jsonPrimitive.content
                }
        assertTrue(!fragment.contains(text), "fragment '$fragment' should not contain '$text'")
    }

    private fun givenInformation(payload: JsonObject) {
        createInformation(payload)
        assertEquals(201, world().status, "setup of information $payload failed: ${world().body}")
    }

    private fun createInformation(payload: JsonObject) {
        val w = world()
        w.post(w.campaignPath("information"), payload)
        if (w.status == 201) rememberInformation(w.json.jsonObject)
        tick()
    }

    private fun givenPatch(
        key: String,
        payload: JsonObject,
    ) {
        patchInformation(key, payload)
        assertEquals(200, world().status, "setup patch of '$key' failed: ${world().body}")
    }

    private fun patchInformation(
        key: String,
        payload: JsonObject,
    ) {
        val w = world()
        w.patch(w.campaignPath("information", infoId(key)), payload)
        if (w.status == 200) {
            w.forget(INFORMATION, key)
            rememberInformation(w.json.jsonObject)
        }
        tick()
    }

    private fun linkAbout(
        key: String,
        kind: String,
        entity: String,
    ) {
        val w = world()
        w.put(w.campaignPath("information", infoId(key), "about", entityId(kind, entity)))
        tick()
    }

    private fun rememberInformation(item: JsonObject) {
        val ref =
            buildJsonObject {
                put("id", item.getValue("id"))
                put("name", item.getValue("displayName"))
            }
        world().remember(INFORMATION, ref)
    }

    private fun infoId(key: String) = world().entityId(INFORMATION, key)

    private fun entityId(
        kind: String,
        key: String,
    ) = world().entityId(Kind.ofSpanish(kind).key, key)

    private fun aboutIds(key: String): List<String> {
        val w = world()
        w.get(w.campaignPath("information", infoId(key)))
        return w.json
            .jsonObject
            .getValue("about")
            .jsonArray
            .map {
                it.jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
            }
    }

    private fun filterParameter(
        name: String,
        value: String,
    ): String =
        when (name) {
            "Canon" -> {
                "canon=" + mapOf("Canon" to "CANON", "Borrador" to "DRAFT").getValue(value)
            }

            "Rumor" -> {
                "rumor=" + mapOf("Solo rumores" to "true", "Sin rumores" to "false").getValue(value)
            }

            "Vínculos" -> {
                "linked=" + mapOf("Vinculadas" to "true", "Sin vincular" to "false").getValue(value)
            }

            "Entidad" -> {
                // A kind label may hold spaces ("clase u oficio"): take the longest label the value starts with.
                val kind =
                    ENTITY_FILTER_KINDS.filter { value.startsWith("$it ") }.maxByOrNull { it.length }
                        ?: error("Entidad '$value' does not start with one of $ENTITY_FILTER_KINDS")
                "entityId=" + entityId(kind, value.removePrefix("$kind "))
            }

            else -> {
                error("unknown filter '$name' (expected Canon, Rumor, Vínculos or Entidad)")
            }
        }

    private fun listRows(): List<JsonObject> = world().json.jsonArray.map { it.jsonObject }

    private fun names(): List<String> = listRows().map { it.getValue("displayName").jsonPrimitive.content }

    private fun row(key: String): JsonObject =
        assertNotNull(
            listRows().firstOrNull { it.getValue("displayName").jsonPrimitive.content == key },
            "no row '$key' in ${world().body}",
        )

    /** Two changes in the same millisecond would have the same `updatedAt`, and the order is by it. */
    private fun tick() = Thread.sleep(CLOCK_TICK_MS)

    private companion object {
        const val INFORMATION = "information"
        const val CLOCK_TICK_MS = 5L
        val ENTITY_FILTER_KINDS =
            listOf("PNJ", "PJ", "ubicación", "organización", "clase u oficio", "concepto", "objeto")
    }
}
