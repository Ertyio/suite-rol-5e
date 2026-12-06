// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Steps of `roles-and-known-locations.feature` (contracts: plan 008 §2.5, "Roles" and "Known locations"): the free
 * roles of PCs and the locations they frequent, with the routes of `{pcId}/frequented-locations/{locationId}`, as NPCs.
 */
class PcRoleSteps {
    @Dado("que existe el PJ {string} con los roles {string}")
    fun pcExistsWithRoles(
        name: String,
        roles: String,
    ) = givenEntity(Kind.PC, jsonObject("name" to name, "roles" to splitList(roles)))

    @Cuando("creo el PJ {string} con los roles {string}")
    fun createPcWithRoles(
        name: String,
        roles: String,
    ) = createEntity(Kind.PC, jsonObject("name" to name, "roles" to splitList(roles)))

    @Cuando("cambio los roles del PJ {string} a {string}")
    fun changePcRoles(
        key: String,
        roles: String,
    ) = patchEntity(Kind.PC, key, jsonObject("roles" to splitList(roles)))

    @Cuando("cambio los roles del PJ {string} a un rol de {int} caracteres")
    fun changePcRolesToLong(
        key: String,
        length: Int,
    ) = patchEntity(Kind.PC, key, jsonObject("roles" to listOf("x".repeat(length))))

    @Cuando("consulto los roles de PJ que empiezan por {string}")
    fun suggestPcRoles(prefix: String) =
        world().get(world().campaignPath("player-characters", "roles") + "?prefix=" + urlEncode(prefix))

    @Dado("que el PJ {string} frecuenta la ubicación {string}")
    fun pcFrequentsGiven(
        pc: String,
        location: String,
    ) {
        world().put(frequentsPath(pc, location))
        assertEquals(204, world().status, "setup of the known location failed: ${world().body}")
    }

    @Cuando("indico que el PJ {string} conoce la ubicación {string}")
    fun pcKnowsLocation(
        pc: String,
        location: String,
    ) = world().put(frequentsPath(pc, location))

    @Cuando("indico que el PJ {string} conoce una ubicación desconocida")
    fun pcKnowsUnknownLocation(pc: String) =
        world().put(
            world().campaignPath("player-characters", world().entityId("pc", pc), "frequented-locations", randomId()),
        )

    @Cuando("quito la ubicación {string} al PJ {string}")
    fun removeKnownLocation(
        location: String,
        pc: String,
    ) = world().delete(frequentsPath(pc, location))

    @Cuando("consulto las ubicaciones conocidas del PJ {string}")
    fun getKnownLocations(pc: String) =
        world().get(world().campaignPath("player-characters", world().entityId("pc", pc), "frequented-locations"))

    @Entonces("la lista de ubicaciones del PJ incluye {string}")
    fun knownLocationsInclude(location: String) =
        assertTrue(location in knownLocations(), "'$location' is not listed in ${knownLocations()}")

    @Entonces("la lista de ubicaciones del PJ no incluye {string}")
    fun knownLocationsLack(location: String) =
        assertTrue(location !in knownLocations(), "'$location' should not be listed in ${knownLocations()}")

    private fun knownLocations(): List<String> = responseEntries().map { ServerWorld.display(it.getValue("location")) }

    private fun frequentsPath(
        pc: String,
        location: String,
    ) = world().campaignPath(
        "player-characters",
        world().entityId("pc", pc),
        "frequented-locations",
        world().entityId("location", location),
    )
}
