// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Steps of `memberships.feature`: members and "opera en" (contracts: plan 005 §2.5, "Members", "Operates in"). */
class MembershipSteps {
    @Dado("que el PNJ {string} es miembro de la organización {string}")
    fun givenNpcMember(
        npc: String,
        organization: String,
    ) {
        addMember(organization, "npc", npc)
        assertEquals(204, world().status, "setup of the membership failed: ${world().body}")
    }

    @Dado("que el PJ {string} es miembro de la organización {string}")
    fun givenPcMember(
        pc: String,
        organization: String,
    ) {
        addMember(organization, "pc", pc)
        assertEquals(204, world().status, "setup of the membership failed: ${world().body}")
    }

    @Dado("que la organización {string} opera en la ubicación {string}")
    fun givenOperatesIn(
        organization: String,
        location: String,
    ) {
        operatesIn(organization, location)
        assertEquals(204, world().status, "setup of 'opera en' failed: ${world().body}")
    }

    @Cuando("añado al PNJ {string} como miembro de la organización {string}")
    fun addNpcMember(
        npc: String,
        organization: String,
    ) = addMember(organization, "npc", npc)

    @Cuando("añado al PJ {string} como miembro de la organización {string}")
    fun addPcMember(
        pc: String,
        organization: String,
    ) = addMember(organization, "pc", pc)

    /** From the NPC's sheet ("Añadir organización"): the same link, written from the other side. */
    @Cuando("añado la organización {string} al PNJ {string}")
    fun addOrganizationToNpc(
        organization: String,
        npc: String,
    ) = addMember(organization, "npc", npc)

    @Cuando("añado la organización {string} al PJ {string}")
    fun addOrganizationToPc(
        organization: String,
        pc: String,
    ) = addMember(organization, "pc", pc)

    @Cuando("añado a un PNJ desconocido como miembro de la organización {string}")
    fun addUnknownMember(organization: String) =
        world().put(
            world().campaignPath(
                "organizations",
                world().entityId("organization", organization),
                "members",
                randomId(),
            ),
        )

    @Cuando("añado la ubicación {string} como miembro de la organización {string}")
    fun addLocationAsMember(
        location: String,
        organization: String,
    ) = addMember(organization, "location", location)

    @Cuando("quito al PNJ {string} de la organización {string}")
    fun removeNpcMember(
        npc: String,
        organization: String,
    ) = world().delete(memberPath(organization, "npc", npc))

    @Cuando("quito al PJ {string} de la organización {string}")
    fun removePcMember(
        pc: String,
        organization: String,
    ) = world().delete(memberPath(organization, "pc", pc))

    @Cuando("consulto los miembros de la organización {string}")
    fun getMembers(organization: String) =
        world().get(world().campaignPath("organizations", world().entityId("organization", organization), "members"))

    @Cuando("consulto las organizaciones del PNJ {string}")
    fun getNpcOrganizations(npc: String) =
        world().get(
            world().campaignPath("npcs", world().entityId("npc", npc), "organizations"),
        )

    @Cuando("consulto las organizaciones del PJ {string}")
    fun getPcOrganizations(pc: String) =
        world().get(
            world().campaignPath("player-characters", world().entityId("pc", pc), "organizations"),
        )

    @Cuando("indico que la organización {string} opera en la ubicación {string}")
    fun operatesIn(
        organization: String,
        location: String,
    ) = world().put(operatesInPath(organization, location))

    @Cuando("indico que una organización desconocida opera en la ubicación {string}")
    fun unknownOrganizationOperatesIn(location: String) =
        world().put(
            world().campaignPath("organizations", randomId(), "locations", world().entityId("location", location)),
        )

    @Cuando("quito la ubicación {string} a la organización {string}")
    fun removeOperatesIn(
        location: String,
        organization: String,
    ) = world().delete(operatesInPath(organization, location))

    @Cuando("consulto las ubicaciones donde opera la organización {string}")
    fun getOperatingLocations(organization: String) =
        world().get(world().campaignPath("organizations", world().entityId("organization", organization), "locations"))

    @Cuando("consulto las organizaciones de la ubicación {string}")
    fun getOrganizationsOfLocation(location: String) = world().get(locationOrganizations(location) + "false")

    @Cuando("consulto las organizaciones de la ubicación {string} incluyendo las contenidas")
    fun getOrganizationsOfLocationWithContained(location: String) =
        world().get(
            locationOrganizations(location) + "true",
        )

    @Entonces("la lista de miembros incluye al PNJ {string}")
    fun membersHaveNpc(npc: String) = member("NPC", npc)

    @Entonces("la lista de miembros incluye al PJ {string}")
    fun membersHavePc(pc: String) = member("PC", pc)

    @Entonces("la lista de miembros no incluye a {string}")
    fun membersLack(key: String) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("member")) }
        assertFalse(key in listed, "'$key' should not be a member: $listed")
    }

    @Entonces("el miembro {string} figura como inactivo")
    fun memberInactive(key: String) =
        assertEquals(
            "true",
            memberEntry(key).getValue("inactive").toString(),
            "inactive flag of '$key'",
        )

    @Entonces("el miembro {string} no figura como inactivo")
    fun memberActive(key: String) {
        val inactive = memberEntry(key)["inactive"]?.toString()
        assertTrue(inactive == null || inactive == "false", "'$key' should not be inactive: ${world().body}")
    }

    @Entonces("los miembros están en este orden:")
    fun membersInOrder(table: DataTable) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("member")) }
        assertEquals(table.asList(), listed, "order of the members")
    }

    @Entonces("la lista de organizaciones incluye a {string}")
    fun organizationsHave(key: String) = assertNotNull(organizationEntry(key), "no '$key' in ${world().body}")

    @Entonces("la lista de organizaciones no incluye a {string}")
    fun organizationsLack(key: String) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("organization")) }
        assertFalse(key in listed, "'$key' should not be listed in $listed")
    }

    @Entonces("la organización {string} de la lista tiene los tipos {string} y la descripción {string}")
    fun organizationEntryDetails(
        key: String,
        types: String,
        description: String,
    ) {
        val entry = assertNotNull(organizationEntry(key), "no '$key' in ${world().body}")
        val actual =
            entry
                .getValue("types")
                .jsonArray
                .map { it.toString().trim('"') }
                .toSet()
        assertEquals(splitList(types).map { it.trim() }.toSet(), actual, "types of '$key'")
        assertEquals(description, entry.text("description"), "description of '$key'")
    }

    @Entonces("la lista de ubicaciones de la organización incluye {string} con la ruta {string}")
    fun operatingLocationHas(
        location: String,
        path: String,
    ) {
        val entry = responseEntries().firstOrNull { ServerWorld.display(it.getValue("location")) == location }
        assertNotNull(entry, "no location '$location' in ${world().body}")
        assertEquals(path, pathText(entry.getValue("path")))
    }

    @Entonces("la lista de ubicaciones de la organización no incluye {string}")
    fun operatingLocationLacks(location: String) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("location")) }
        assertFalse(location in listed, "'$location' should not be listed in $listed")
    }

    @Entonces("la lista incluye a la organización {string} en la ubicación {string}")
    fun locationHasOrganization(
        organization: String,
        location: String,
    ) = assertNotNull(locationEntry(organization, location), "no '$organization' at '$location' in ${world().body}")

    @Entonces("la lista incluye a la organización {string} en la ubicación {string} con la ruta relativa {string}")
    fun locationHasOrganizationWithPath(
        organization: String,
        location: String,
        relativePath: String,
    ) {
        val entry = locationEntry(organization, location)
        assertNotNull(entry, "no '$organization' at '$location' in ${world().body}")
        assertEquals(relativePath, pathText(entry.getValue("relativePath")))
    }

    @Entonces("la lista no incluye a la organización {string}")
    fun locationLacksOrganization(organization: String) {
        val listed = responseEntries().map { ServerWorld.display(it.getValue("organization")) }
        assertFalse(organization in listed, "'$organization' should not be listed in $listed")
    }

    private fun addMember(
        organization: String,
        kind: String,
        member: String,
    ) = world().put(memberPath(organization, kind, member))

    private fun memberPath(
        organization: String,
        kind: String,
        member: String,
    ) = world().campaignPath(
        "organizations",
        world().entityId("organization", organization),
        "members",
        world().entityId(kind, member),
    )

    private fun operatesInPath(
        organization: String,
        location: String,
    ) = world().campaignPath(
        "organizations",
        world().entityId("organization", organization),
        "locations",
        world().entityId("location", location),
    )

    private fun locationOrganizations(location: String) =
        world().campaignPath("locations", world().entityId("location", location), "organizations") +
            "?includeContained="

    private fun member(
        type: String,
        key: String,
    ) {
        val entry = memberEntry(key)
        assertEquals(type, entry.getValue("type").toString().trim('"'), "type of member '$key'")
    }

    private fun memberEntry(key: String): JsonObject {
        val found =
            responseEntries()
                .map { it.getValue("member").jsonObject }
                .firstOrNull { ServerWorld.display(it) == key }
        return assertNotNull(found, "no member '$key' in ${world().body}")
    }

    private fun organizationEntry(key: String): JsonObject? =
        responseEntries().firstOrNull { ServerWorld.display(it.getValue("organization")) == key }

    private fun locationEntry(
        organization: String,
        location: String,
    ): JsonObject? =
        responseEntries().firstOrNull {
            ServerWorld.display(it.getValue("organization")) == organization &&
                ServerWorld.display(it.getValue("location")) == location
        }
}
