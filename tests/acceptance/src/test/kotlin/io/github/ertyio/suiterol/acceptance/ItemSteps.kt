// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.jsonObject
import kotlin.test.assertTrue

/**
 * Steps of `items/objects.feature` and the object scenarios of the other features (contracts: plan 016 §2.4,
 * "Routes"). An object is `ITEM` in the contract; its resource is `/items`, its type suggestions
 * `/item-types?prefix=`. Objects are also reached through the generic steps "elemento de tipo "objeto"".
 */
class ItemSteps {
    @Dado("que existe el objeto {string}")
    fun itemExists(name: String) = givenEntity(Kind.ITEM, jsonObject("name" to name))

    @Dado("que existe el objeto {string} con el distintivo {string}")
    fun itemExistsWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = givenEntity(Kind.ITEM, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Dado("que existe el objeto {string} con los tipos {string}")
    fun itemExistsWithTypes(
        name: String,
        types: String,
    ) = givenEntity(Kind.ITEM, jsonObject("name" to name, "types" to splitList(types)))

    @Dado("que existe el objeto {string} con los tipos {string} y la descripción {string}")
    fun itemExistsWithTypesAndDescription(
        name: String,
        types: String,
        description: String,
    ) = givenEntity(Kind.ITEM, jsonObject("name" to name, "types" to splitList(types), "description" to description))

    @Cuando("creo el objeto {string}")
    fun createItem(name: String) = createEntity(Kind.ITEM, jsonObject("name" to name))

    @Cuando("creo el objeto {string} con el distintivo {string}")
    fun createItemWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = createEntity(Kind.ITEM, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Cuando("creo el objeto {string} con los tipos {string}")
    fun createItemWithTypes(
        name: String,
        types: String,
    ) = createEntity(Kind.ITEM, jsonObject("name" to name, "types" to splitList(types)))

    /** [field] is one of name, disambiguator, description or types (one type of that length). */
    @Cuando("intento crear un objeto con el campo {string} de {int} caracteres")
    fun createItemWithLongField(
        field: String,
        length: Int,
    ) {
        val text = "x".repeat(length)
        val payload =
            when (field) {
                "types" -> jsonObject("name" to "Aguja", "types" to listOf(text))
                "name" -> jsonObject("name" to text)
                else -> jsonObject("name" to "Aguja", field to text)
            }
        createEntity(Kind.ITEM, payload)
    }

    /** [types] is `;`-separated and sent untrimmed. */
    @Cuando("completo el objeto {string} con la descripción {string} y los tipos {string}")
    fun completeItem(
        key: String,
        description: String,
        types: String,
    ) = patchEntity(Kind.ITEM, key, jsonObject("description" to description, "types" to splitList(types)))

    /** [types] is `;`-separated and sent untrimmed; the list replaces the previous one. */
    @Cuando("cambio los tipos del objeto {string} a {string}")
    fun changeItemTypes(
        key: String,
        types: String,
    ) = patchEntity(Kind.ITEM, key, jsonObject("types" to splitList(types)))

    @Cuando("consulto el objeto {string}")
    fun getItem(key: String) = world().get(world().campaignPath("items", world().entityId("item", key)))

    @Cuando("consulto un objeto desconocido")
    fun getUnknownItem() = world().get(world().campaignPath("items", randomId()))

    @Cuando("consulto la lista de objetos")
    fun listItems() = world().get(world().campaignPath("items"))

    @Cuando("consulto los tipos de objeto que empiezan por {string}")
    fun suggestItemTypes(prefix: String) =
        world().get(world().campaignPath("item-types") + "?prefix=" + urlEncode(prefix))

    /** The sheet of an object has no field of the kinds spec 016 FR-004 excludes. */
    @Entonces("la respuesta no tiene ningún campo de peso, valor, rareza, estado, portador ni ubicación")
    fun sheetHasNoAttributeFields() {
        val fields = world().json.jsonObject.keys
        val forbidden =
            listOf(
                "weight",
                "value",
                "rarity",
                "state",
                "attunement",
                "stats",
                "owner",
                "holder",
                "holders",
                "location",
                "locations",
                "commonKnowledge",
                "quantity",
                "unit",
            )
        assertTrue(fields.none { it in forbidden }, "the object has fields $fields; none of $forbidden is allowed")
    }

    /** No answer carries a total of quantities (FR-011): the body names no field such as `total` or `sum`. */
    @Entonces("la respuesta no tiene ningún total")
    fun responseHasNoTotal() {
        val body = world().body
        assertTrue(listOf("total", "sum", "totalQuantity").none { "\"$it\"" in body }, "a total in $body")
    }
}
