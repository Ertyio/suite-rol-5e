// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado

/** Steps of `organizations.feature` (contracts: plan 005 §2.5, "Organization"). */
class OrganizationSteps {
    @Dado("que existe la organización {string}")
    fun organizationExists(name: String) = givenEntity(Kind.ORGANIZATION, jsonObject("name" to name))

    @Dado("que existe la organización {string} con el distintivo {string}")
    fun organizationExistsWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = givenEntity(Kind.ORGANIZATION, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Dado("que existe la organización {string} con los tipos {string}")
    fun organizationExistsWithTypes(
        name: String,
        types: String,
    ) = givenEntity(Kind.ORGANIZATION, jsonObject("name" to name, "types" to splitList(types)))

    @Dado("que existe la organización {string} con la descripción {string}")
    fun organizationExistsWithDescription(
        name: String,
        description: String,
    ) = givenEntity(Kind.ORGANIZATION, jsonObject("name" to name, "description" to description))

    @Dado("que existe la organización {string} con los tipos {string} y la descripción {string}")
    fun organizationExistsWithTypesAndDescription(
        name: String,
        types: String,
        description: String,
    ) = givenEntity(
        Kind.ORGANIZATION,
        jsonObject("name" to name, "types" to splitList(types), "description" to description),
    )

    @Cuando("creo la organización {string}")
    fun createOrganization(name: String) = createEntity(Kind.ORGANIZATION, jsonObject("name" to name))

    @Cuando("creo la organización {string} con el distintivo {string}")
    fun createOrganizationWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = createEntity(Kind.ORGANIZATION, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Cuando("creo la organización {string} con los tipos {string}")
    fun createOrganizationWithTypes(
        name: String,
        types: String,
    ) = createEntity(Kind.ORGANIZATION, jsonObject("name" to name, "types" to splitList(types)))

    /** [field] is one of name, disambiguator, description or types (one type of that length). */
    @Cuando("intento crear una organización con el campo {string} de {int} caracteres")
    fun createOrganizationWithLongField(
        field: String,
        length: Int,
    ) {
        val text = "x".repeat(length)
        val payload =
            when (field) {
                "types" -> jsonObject("name" to "Gremio", "types" to listOf(text))
                "name" -> jsonObject("name" to text)
                else -> jsonObject("name" to "Gremio", field to text)
            }
        createEntity(Kind.ORGANIZATION, payload)
    }

    /** [types] is `;`-separated and sent untrimmed. */
    @Cuando("completo la organización {string} con la descripción {string} y los tipos {string}")
    fun completeOrganization(
        key: String,
        description: String,
        types: String,
    ) = patchEntity(Kind.ORGANIZATION, key, jsonObject("description" to description, "types" to splitList(types)))

    @Cuando("renombro la organización {string} como {string}")
    fun renameOrganization(
        key: String,
        newName: String,
    ) = patchEntity(Kind.ORGANIZATION, key, jsonObject("name" to newName))

    @Cuando("renombro la organización {string} como {string} con el distintivo {string}")
    fun renameOrganizationWithDisambiguator(
        key: String,
        newName: String,
        disambiguator: String,
    ) = patchEntity(Kind.ORGANIZATION, key, jsonObject("name" to newName, "disambiguator" to disambiguator))

    @Cuando("cambio el distintivo de la organización {string} a {string}")
    fun changeOrganizationDisambiguator(
        key: String,
        disambiguator: String,
    ) = patchEntity(Kind.ORGANIZATION, key, jsonObject("disambiguator" to disambiguator))

    @Cuando("consulto la organización {string}")
    fun getOrganization(key: String) =
        world().get(
            world().campaignPath("organizations", world().entityId("organization", key)),
        )

    @Cuando("consulto una organización desconocida")
    fun getUnknownOrganization() = world().get(world().campaignPath("organizations", randomId()))

    @Cuando("consulto la lista de organizaciones")
    fun listOrganizations() = world().get(world().campaignPath("organizations"))

    @Cuando("consulto los tipos de organización que empiezan por {string}")
    fun suggestTypes(prefix: String) =
        world().get(
            world().campaignPath("organization-types") + "?prefix=" + urlEncode(prefix),
        )
}
