// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import kotlin.test.assertEquals

/** Steps of `npcs.feature` (contracts: plan 004 §2.6). */
class NpcSteps {
    @Dado("que existe el PNJ {string}")
    fun npcExists(name: String) = givenEntity(Kind.NPC, jsonObject("name" to name))

    @Dado("que existe el PNJ {string} con el distintivo {string}")
    fun npcExistsWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = givenEntity(Kind.NPC, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Dado("que existe el PNJ {string} con la descripción {string}")
    fun npcExistsWithDescription(
        name: String,
        description: String,
    ) = givenEntity(Kind.NPC, jsonObject("name" to name, "description" to description))

    @Dado("que existe el PNJ {string} con los roles {string}")
    fun npcExistsWithRoles(
        name: String,
        roles: String,
    ) = givenEntity(Kind.NPC, jsonObject("name" to name, "roles" to splitList(roles)))

    @Dado("que existen {int} PNJs con el nombre base {string}")
    fun manyNpcs(
        count: Int,
        base: String,
    ) {
        for (i in 1..count) givenEntity(Kind.NPC, jsonObject("name" to "$base ${"%02d".format(i)}"))
    }

    @Cuando("creo el PNJ {string}")
    fun createNpc(name: String) = createEntity(Kind.NPC, jsonObject("name" to name))

    @Cuando("creo el PNJ {string} con el distintivo {string}")
    fun createNpcWithDisambiguator(
        name: String,
        disambiguator: String,
    ) = createEntity(Kind.NPC, jsonObject("name" to name, "disambiguator" to disambiguator))

    @Cuando("creo el PNJ {string} con los roles {string}")
    fun createNpcWithRoles(
        name: String,
        roles: String,
    ) = createEntity(Kind.NPC, jsonObject("name" to name, "roles" to splitList(roles)))

    /** [field] is one of name, disambiguator, description, motivations or roles (one role of that length). */
    @Cuando("intento crear un PNJ con el campo {string} de {int} caracteres")
    fun createNpcWithLongField(
        field: String,
        length: Int,
    ) {
        val text = "x".repeat(length)
        val payload =
            when (field) {
                "roles" -> jsonObject("name" to "Elira", "roles" to listOf(text))
                "name" -> jsonObject("name" to text)
                else -> jsonObject("name" to "Elira", field to text)
            }
        createEntity(Kind.NPC, payload)
    }

    /** [roles] is `;`-separated and sent untrimmed. */
    @Cuando("completo el PNJ {string} con la descripción {string}, las motivaciones {string} y los roles {string}")
    fun completeNpc(
        key: String,
        description: String,
        motivations: String,
        roles: String,
    ) = patchEntity(
        Kind.NPC,
        key,
        jsonObject("description" to description, "motivations" to motivations, "roles" to splitList(roles)),
    )

    @Cuando("cambio la descripción del PNJ {string} a {string}")
    fun changeNpcDescription(
        key: String,
        description: String,
    ) = patchEntity(Kind.NPC, key, jsonObject("description" to description))

    @Cuando("renombro el PNJ {string} como {string}")
    fun renameNpc(
        key: String,
        newName: String,
    ) = patchEntity(Kind.NPC, key, jsonObject("name" to newName))

    @Cuando("renombro el PNJ {string} como {string} con el distintivo {string}")
    fun renameNpcWithDisambiguator(
        key: String,
        newName: String,
        disambiguator: String,
    ) = patchEntity(Kind.NPC, key, jsonObject("name" to newName, "disambiguator" to disambiguator))

    @Cuando("consulto la lista de PNJs")
    fun listNpcs() = world().get(world().campaignPath("npcs"))

    @Cuando("consulto el PNJ {string}")
    fun getNpc(key: String) = world().get(world().campaignPath("npcs", world().entityId("npc", key)))

    @Cuando("consulto el PNJ {string} de la campaña {string} desde la campaña actual")
    fun getNpcOfOtherCampaign(
        key: String,
        campaign: String,
    ) = world().get(world().campaignPath("npcs", world().entityId("npc", key, campaign)))

    @Cuando("consulto un PNJ desconocido")
    fun getUnknownNpc() =
        world().get(
            world().campaignPath(
                "npcs",
                java.util.UUID
                    .randomUUID()
                    .toString(),
            ),
        )

    @Cuando("hago una petición {string} a {string} con un PNJ de identificador mal formado")
    fun requestWithMalformedNpcId(
        method: String,
        path: String,
    ) = world().request(
        HttpMethod.parse(method),
        path.replace("{campaignId}", world().campaignId()).replace("{npcId}", "x"),
    )

    @Cuando("consulto los roles que empiezan por {string}")
    fun suggestRoles(prefix: String) =
        world().get(world().campaignPath("npc-roles") + "?prefix=" + URLEncoder.encode(prefix, Charsets.UTF_8))

    @Entonces("el PNJ {string} tiene el distintivo {string} en la lista")
    fun npcHasDisambiguatorInList(
        name: String,
        disambiguator: String,
    ) {
        val w = world()
        w.get(w.campaignPath("npcs"))
        val entries = w.json as kotlinx.serialization.json.JsonArray
        val found =
            entries.map { it.jsonObject }.any {
                it.getValue("name").jsonPrimitive.content == name &&
                    it["disambiguator"]?.jsonPrimitive?.content == disambiguator
            }
        assertEquals(true, found, "no NPC '$name' with disambiguator '$disambiguator' in ${w.body}")
    }
}
