// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Steps of `player-characters.feature` (contracts: plan 005 §2.5, "PlayerCharacter"). */
class PlayerCharacterSteps {
    @Dado("que existe el PJ {string}")
    fun pcExists(name: String) = givenEntity(Kind.PC, jsonObject("name" to name))

    @Dado("que existe el PJ {string} con el distintivo {string}")
    fun pcExistsWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = givenEntity(Kind.PC, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Dado("que existe el PJ {string} con el jugador {string}")
    fun pcExistsWithPlayer(
        name: String,
        player: String,
    ) = givenEntity(Kind.PC, jsonObject("name" to name, "player" to player))

    @Dado("que existe el PJ {string} inactivo")
    fun inactivePcExists(name: String) {
        givenEntity(Kind.PC, jsonObject("name" to name))
        patchEntity(Kind.PC, name, jsonObject("active" to false))
        assertEquals(200, world().status, "setup of the inactive PC failed: ${world().body}")
    }

    @Cuando("creo el PJ {string}")
    fun createPc(name: String) = createEntity(Kind.PC, jsonObject("name" to name))

    @Cuando("creo el PJ {string} con el distintivo {string}")
    fun createPcWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = createEntity(Kind.PC, jsonObject("name" to name, "disambiguator" to disambiguator))

    /** [field] is one of name, disambiguator, player, description or bonds. */
    @Cuando("intento crear un PJ con el campo {string} de {int} caracteres")
    fun createPcWithLongField(
        field: String,
        length: Int,
    ) {
        val text = "x".repeat(length)
        val payload = if (field == "name") jsonObject("name" to text) else jsonObject("name" to "Kael", field to text)
        createEntity(Kind.PC, payload)
    }

    @Cuando("completo el PJ {string} con el jugador {string}, la descripción {string} y los vínculos {string}")
    fun completePc(
        key: String,
        player: String,
        description: String,
        bonds: String,
    ) = patchEntity(Kind.PC, key, jsonObject("player" to player, "description" to description, "bonds" to bonds))

    @Cuando("marco el PJ {string} como inactivo")
    fun deactivatePc(key: String) = patchEntity(Kind.PC, key, jsonObject("active" to false))

    @Cuando("marco el PJ {string} como activo")
    fun activatePc(key: String) = patchEntity(Kind.PC, key, jsonObject("active" to true))

    @Cuando("consulto el PJ {string}")
    fun getPc(key: String) = world().get(world().campaignPath("player-characters", world().entityId("pc", key)))

    @Cuando("consulto un PJ desconocido")
    fun getUnknownPc() = world().get(world().campaignPath("player-characters", randomId()))

    @Cuando("consulto la lista de PJs")
    fun listPcs() = world().get(world().campaignPath("player-characters"))

    @Entonces("el PJ {string} figura como activo en la lista")
    fun pcListedActive(key: String) = assertEquals(true, listedActive(key), "'$key' should be active: ${world().body}")

    @Entonces("el PJ {string} figura como inactivo en la lista")
    fun pcListedInactive(key: String) =
        assertEquals(
            false,
            listedActive(key),
            "'$key' should be inactive: ${world().body}",
        )

    private fun listedActive(key: String): Boolean {
        val entry = responseEntries().firstOrNull { ServerWorld.display(it) == key }
        return assertNotNull(entry, "no PC '$key' in ${world().body}").getValue("active").toString().toBoolean()
    }
}
