// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals

/**
 * Steps of `concepts/world-concepts.feature` and the concept scenarios of the other features (contracts: plan 014
 * §2.6, "Routes"). A concept is `WORLD_CONCEPT` in the contract; its resource is `/concepts`, its type suggestions
 * `/concept-types?prefix=`. Concepts are also reached through the generic steps "elemento de tipo "concepto"".
 */
class ConceptSteps {
    @Dado("que existe el concepto {string}")
    fun conceptExists(name: String) = givenEntity(Kind.WORLD_CONCEPT, jsonObject("name" to name))

    @Dado("que existe el concepto {string} con el distintivo {string}")
    fun conceptExistsWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = givenEntity(Kind.WORLD_CONCEPT, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Dado("que existe el concepto {string} con los tipos {string}")
    fun conceptExistsWithTypes(
        name: String,
        types: String,
    ) = givenEntity(Kind.WORLD_CONCEPT, jsonObject("name" to name, "types" to splitList(types)))

    @Dado("que existe el concepto {string} con los tipos {string} y la descripción {string}")
    fun conceptExistsWithTypesAndDescription(
        name: String,
        types: String,
        description: String,
    ) = givenEntity(
        Kind.WORLD_CONCEPT,
        jsonObject("name" to name, "types" to splitList(types), "description" to description),
    )

    @Cuando("creo el concepto {string}")
    fun createConcept(name: String) = createEntity(Kind.WORLD_CONCEPT, jsonObject("name" to name))

    @Cuando("creo el concepto {string} con el distintivo {string}")
    fun createConceptWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = createEntity(Kind.WORLD_CONCEPT, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Cuando("creo el concepto {string} con los tipos {string}")
    fun createConceptWithTypes(
        name: String,
        types: String,
    ) = createEntity(Kind.WORLD_CONCEPT, jsonObject("name" to name, "types" to splitList(types)))

    /** [field] is one of name, disambiguator, description or types (one type of that length). */
    @Cuando("intento crear un concepto con el campo {string} de {int} caracteres")
    fun createConceptWithLongField(
        field: String,
        length: Int,
    ) {
        val text = "x".repeat(length)
        val payload =
            when (field) {
                "types" -> jsonObject("name" to "Idioma", "types" to listOf(text))
                "name" -> jsonObject("name" to text)
                else -> jsonObject("name" to "Idioma", field to text)
            }
        createEntity(Kind.WORLD_CONCEPT, payload)
    }

    /** [types] is `;`-separated and sent untrimmed. */
    @Cuando("completo el concepto {string} con la descripción {string} y los tipos {string}")
    fun completeConcept(
        key: String,
        description: String,
        types: String,
    ) = patchEntity(Kind.WORLD_CONCEPT, key, jsonObject("description" to description, "types" to splitList(types)))

    /** [types] is `;`-separated and sent untrimmed; the list replaces the previous one. */
    @Cuando("cambio los tipos del concepto {string} a {string}")
    fun changeConceptTypes(
        key: String,
        types: String,
    ) = patchEntity(Kind.WORLD_CONCEPT, key, jsonObject("types" to splitList(types)))

    @Cuando("indico una descripción de {int} caracteres en el elemento de tipo {string} {string}")
    fun setLongDescription(
        length: Int,
        type: String,
        key: String,
    ) = patchEntity(Kind.ofSpanish(type), key, jsonObject("description" to "d".repeat(length)))

    @Cuando("consulto el concepto {string}")
    fun getConcept(key: String) = world().get(world().campaignPath("concepts", world().entityId("concept", key)))

    @Cuando("consulto un concepto desconocido")
    fun getUnknownConcept() = world().get(world().campaignPath("concepts", randomId()))

    @Cuando("consulto la lista de conceptos")
    fun listConcepts() = world().get(world().campaignPath("concepts"))

    @Cuando("consulto los tipos de concepto que empiezan por {string}")
    fun suggestTypes(prefix: String) =
        world().get(world().campaignPath("concept-types") + "?prefix=" + urlEncode(prefix))

    /** The list of strings of the last response (suggestions) is exactly this one, in this order. */
    @Entonces("los elementos de la respuesta, en este orden, son:")
    fun stringsInOrder(table: DataTable) =
        assertEquals(
            table.asList().filterNotNull(),
            world().json.jsonArray.map { it.jsonPrimitive.content },
            "suggestions in order; body: ${world().body}",
        )

    /**
     * No typed relation has a concept as an end (FR-005): the membership route of an organization answers `404` when
     * the "organization" is a concept.
     */
    @Cuando("intento añadir al PJ {string} como miembro del concepto {string}")
    fun addMemberToConcept(
        pc: String,
        concept: String,
    ) = world().put(
        world().campaignPath(
            "organizations",
            world().entityId("concept", concept),
            "members",
            world().entityId("pc", pc),
        ),
    )
}
