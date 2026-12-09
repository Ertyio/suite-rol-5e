// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Dado
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.test.assertEquals

/**
 * The example world of the portability scenarios (spec 013), built through the REST API in the current campaign.
 * It holds one of every kind of data the export has to carry, so a scenario only adds what it wants to change:
 *
 * - locations "Puerto Gris" (types `puerto`, description and secret) and "Faro Viejo" inside it;
 * - organization "Gremio de Mercaderes" (type `gremio`, description, secret) operating in "Puerto Gris", with the
 *   common knowledge "Comercian con sal y especias.", copied to the PC "Kael";
 * - class "Herrero" with the common knowledge "Conocen el hierro y el fuego.";
 * - NPC "Elira" (role `herrera`, description with a mention of "Puerto Gris", motivations, secret, ally, alive,
 *   portrait of the image "elira", frequents "Puerto Gris", member of the Gremio, class Herrero);
 * - NPC "Varo" (description, with the attitude "Confía" towards "Kael" and the note "Le debe un favor.");
 * - PCs "Kael" (player "Marta", role `pícaro`, description, bonds, knows "Puerto Gris", member of the Gremio) and
 *   "Lys" (inactive);
 * - information "El faro apagado" (rumor, about "Elira", mentions her) and an untitled draft;
 * - images "elira" (portrait) and "boceto" (unused).
 *
 * The free relations and the highlights are not part of it: the scenarios add them with the steps of specs 005 and 009.
 */
class ExampleWorldSteps {
    @Dado("que la campaña tiene el mundo de ejemplo")
    fun exampleWorld() {
        locations()
        organizationAndClass()
        images()
        characters()
        links()
        information()
        knowledge()
    }

    /** The description of the NPC is the text of the docstring, with its line breaks. */
    @Dado("que la descripción del PNJ {string} es:")
    fun npcDescriptionIs(
        key: String,
        text: String,
    ) {
        patchEntity(Kind.NPC, key, jsonObject("description" to text))
        assertEquals(200, world().status, "setting the description failed: ${world().body}")
    }

    private fun locations() {
        givenEntity(Kind.LOCATION, jsonObject("name" to "Puerto Gris"))
        patchEntity(
            Kind.LOCATION,
            "Puerto Gris",
            jsonObject(
                "types" to listOf("puerto"),
                "description" to "Puerto de pescadores y contrabandistas.",
                "secret" to "El faro oculta un alijo.",
            ),
        )
        givenEntity(
            Kind.LOCATION,
            jsonObject("name" to "Faro Viejo", "parentId" to world().entityId("location", "Puerto Gris")),
        )
    }

    private fun organizationAndClass() {
        givenEntity(Kind.ORGANIZATION, jsonObject("name" to "Gremio de Mercaderes"))
        patchEntity(
            Kind.ORGANIZATION,
            "Gremio de Mercaderes",
            jsonObject(
                "types" to listOf("gremio"),
                "description" to "Controla el comercio del puerto.",
                "secret" to "Paga a la guardia.",
            ),
        )
        givenEntity(Kind.CHARACTER_CLASS, jsonObject("name" to "Herrero"))
    }

    private fun images() {
        upload("elira.png")
        upload("boceto.png")
    }

    private fun characters() {
        givenEntity(Kind.NPC, jsonObject("name" to "Varo"))
        patchEntity(Kind.NPC, "Varo", jsonObject("description" to "Hermano de Elira."))
        givenEntity(Kind.NPC, jsonObject("name" to "Elira"))
        patchEntity(
            Kind.NPC,
            "Elira",
            jsonObject(
                "description" to resolveMentions("Vive en @[Puerto Gris]."),
                "motivations" to "Quiere reabrir la forja.",
                "secret" to "Debe dinero al Gremio.",
                "roles" to listOf("herrera"),
                "partyStance" to Labels.partyStance("Aliado"),
                "narrativeStatus" to Labels.narrativeStatus("Vivo"),
            ),
        )
        givenEntity(Kind.PC, jsonObject("name" to "Kael"))
        patchEntity(
            Kind.PC,
            "Kael",
            jsonObject(
                "player" to "Marta",
                "roles" to listOf("pícaro"),
                "description" to "Un pícaro del puerto.",
                "bonds" to "Le debe la vida a Varo.",
            ),
        )
        givenEntity(Kind.PC, jsonObject("name" to "Lys"))
        patchEntity(Kind.PC, "Lys", jsonObject("active" to false))
    }

    private fun links() {
        val w = world()
        val puerto = w.entityId("location", "Puerto Gris")
        val gremio = w.entityId("organization", "Gremio de Mercaderes")
        val elira = w.entityId("npc", "Elira")
        val kael = w.entityId("pc", "Kael")
        putOk(w.campaignPath("npcs", elira, "portrait"), jsonObject("imageId" to imageId("elira")))
        putOk(w.campaignPath("npcs", elira, "frequented-locations", puerto))
        putOk(w.campaignPath("organizations", gremio, "members", elira))
        putOk(w.campaignPath("organizations", gremio, "members", kael))
        putOk(w.campaignPath("organizations", gremio, "locations", puerto))
        putOk(w.campaignPath("npcs", elira, "classes", w.entityId("class", "Herrero")))
        putOk(w.campaignPath("player-characters", kael, "frequented-locations", puerto))
        putOk(
            w.campaignPath("npcs", w.entityId("npc", "Varo"), "attitudes", kael),
            jsonObject("value" to Labels.attitude("Confía"), "note" to "Le debe un favor."),
        )
    }

    private fun information() {
        val w = world()
        val elira = w.entityId("npc", "Elira")
        w.post(
            w.campaignPath("information"),
            jsonObject(
                "title" to "El faro apagado",
                "text" to resolveMentions("El faro se apagó hace tres noches. @[Elira] lo vio."),
                "aboutEntityId" to elira,
            ),
        )
        markInformation("rumor")
        w.post(w.campaignPath("information"), jsonObject("text" to "Hay una sirena en la cala."))
        markInformation("draft")
    }

    /** Creating an item takes no marks (spec 006): the mark is a change of the item just created. */
    private fun markInformation(mark: String) {
        val w = world()
        assertEquals(201, w.status, "an information item of the example world failed: ${w.body}")
        val id =
            w.json.jsonObject
                .getValue("id")
                .jsonPrimitive.content
        w.patch(w.campaignPath("information", id), jsonObject(mark to true))
        assertEquals(200, w.status, "the mark '$mark' of the example world failed: ${w.body}")
        val item = w.json.jsonObject
        val ref =
            buildJsonObject {
                put("id", item.getValue("id"))
                put("name", item.getValue("displayName"))
            }
        w.remember(INFORMATION_KEY, ref)
    }

    private fun knowledge() {
        val w = world()
        val kael = w.entityId("pc", "Kael")
        val gremio = w.entityId("organization", "Gremio de Mercaderes")
        val herrero = w.entityId("class", "Herrero")
        putOk(
            w.campaignPath("common-knowledge", "blocks", gremio),
            jsonObject("text" to "Comercian con sal y especias."),
        )
        putOk(
            w.campaignPath("common-knowledge", "blocks", herrero),
            jsonObject("text" to "Conocen el hierro y el fuego."),
        )
        w.post(
            w.campaignPath("common-knowledge", "copies"),
            jsonObject("sourceId" to gremio, "pcIds" to listOf(kael)),
        )
        assertEquals(200, w.status, "the copy of the example world failed: ${w.body}")
    }

    private fun upload(fileName: String) {
        val w = world()
        val bytes = TestFiles.forName(fileName)
        w.uploadedFiles[fileName] = bytes
        w.upload(w.campaignPath("images"), fileName, bytes, TestFiles.mediaTypeOf(fileName))
        assertEquals(201, w.status, "the image '$fileName' of the example world failed: ${w.body}")
        val image: JsonObject =
            w.json.jsonObject
                .getValue("image")
                .jsonObject
        w.imageIds[checkNotNull(w.currentCampaign) to image.getValue("name").jsonPrimitive.content] =
            image.getValue("id").jsonPrimitive.content
    }

    private fun imageId(name: String): String =
        checkNotNull(
            world().imageIds[
                checkNotNull(world().currentCampaign) to
                    name,
            ],
        )

    private fun putOk(
        path: String,
        payload: JsonObject? = null,
    ) {
        val w = world()
        w.put(path, payload)
        check(w.status in OK_STATUSES) { "PUT $path failed with ${w.status}: ${w.body}" }
        Thread.sleep(CLOCK_TICK_MS)
    }

    private companion object {
        val OK_STATUSES = listOf(200, 201, 204)
        const val CLOCK_TICK_MS = 5L
    }
}
