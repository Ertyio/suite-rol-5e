// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Steps of `portraits.feature` (contracts: plan 012 §2.4, `PUT`/`DELETE …/portrait` and `portraitImageId`).
 * The images are those the scenario uploaded with the steps of [ImageSteps], called by name.
 */
class PortraitSteps {
    @Dado("que la imagen {string} es el retrato del PNJ {string}")
    fun givenNpcPortrait(
        image: String,
        npc: String,
    ) {
        putPortrait(Kind.NPC, npc, imageId(image))
        assertEquals(204, world().status, "setup of the portrait failed: ${world().body}")
    }

    @Dado("que la imagen {string} es el retrato del PJ {string}")
    fun givenPcPortrait(
        image: String,
        pc: String,
    ) {
        putPortrait(Kind.PC, pc, imageId(image))
        assertEquals(204, world().status, "setup of the portrait failed: ${world().body}")
    }

    @Cuando("pongo la imagen {string} como retrato del PNJ {string}")
    fun setNpcPortrait(
        image: String,
        npc: String,
    ) = putPortrait(Kind.NPC, npc, imageId(image))

    @Cuando("pongo la imagen {string} como retrato del PJ {string}")
    fun setPcPortrait(
        image: String,
        pc: String,
    ) = putPortrait(Kind.PC, pc, imageId(image))

    @Cuando("pongo la imagen {string} de la campaña {string} como retrato del PNJ {string}")
    fun setNpcPortraitFromOtherCampaign(
        image: String,
        campaign: String,
        npc: String,
    ) = putPortrait(Kind.NPC, npc, imageId(image, campaign))

    @Cuando("pongo una imagen desconocida como retrato del PNJ {string}")
    fun setUnknownImageAsNpcPortrait(npc: String) = putPortrait(Kind.NPC, npc, randomId())

    @Cuando("pongo una imagen desconocida como retrato del PJ {string}")
    fun setUnknownImageAsPcPortrait(pc: String) = putPortrait(Kind.PC, pc, randomId())

    @Cuando("pongo la imagen {string} como retrato de un PNJ desconocido")
    fun setPortraitOfUnknownNpc(image: String) =
        world().put(
            world().campaignPath("npcs", randomId(), "portrait"),
            jsonObject("imageId" to imageId(image)),
        )

    @Cuando("pongo el identificador {string} como retrato del PNJ {string}")
    fun setRawIdAsNpcPortrait(
        id: String,
        npc: String,
    ) = putPortrait(Kind.NPC, npc, id)

    @Cuando("quito el retrato del PNJ {string}")
    fun removeNpcPortrait(npc: String) = world().delete(portraitPath(Kind.NPC, npc))

    @Cuando("quito el retrato del PJ {string}")
    fun removePcPortrait(pc: String) = world().delete(portraitPath(Kind.PC, pc))

    @Cuando("quito el retrato de un PNJ desconocido")
    fun removeUnknownNpcPortrait() = world().delete(world().campaignPath("npcs", randomId(), "portrait"))

    @Entonces("el campo {string} de la respuesta es la imagen {string}")
    fun portraitIs(
        path: String,
        image: String,
    ) {
        var current: kotlinx.serialization.json.JsonElement? = world().json
        for (part in path.split(".")) current = (current as? JsonObject)?.get(part)
        assertEquals(imageId(image), current?.jsonPrimitive?.content, "field '$path'; body: ${world().body}")
    }

    /** In the last list answer, the item called [key] (the entry or its `npc`, `pc` or `member`) has the portrait. */
    @Entonces("en la lista, {string} lleva el retrato de la imagen {string}")
    fun listedWithPortrait(
        key: String,
        image: String,
    ) = assertEquals(
        imageId(image),
        portraitOfListed(key),
        "portrait of '$key' in ${world().body}",
    )

    @Entonces("en la lista, {string} no lleva retrato")
    fun listedWithoutPortrait(key: String) =
        assertEquals(null, portraitOfListed(key), "'$key' should have no portrait in ${world().body}")

    private fun portraitOfListed(key: String): String? {
        val item =
            responseEntries().firstNotNullOfOrNull { entry ->
                (listOf(entry) + WRAPPERS.mapNotNull { entry[it] as? JsonObject })
                    .firstOrNull { it["name"] != null && ServerWorld.display(it) == key }
            }
        val found = assertNotNull(item, "no '$key' in ${world().body}")
        return found["portraitImageId"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content
    }

    private fun putPortrait(
        kind: Kind,
        key: String,
        imageId: String,
    ) = world().put(portraitPath(kind, key), jsonObject("imageId" to imageId))

    private fun portraitPath(
        kind: Kind,
        key: String,
    ) = world().campaignPath(kind.path, world().entityId(kind.key, key), "portrait")

    private fun imageId(
        name: String,
        campaign: String? = world().currentCampaign,
    ): String =
        checkNotNull(world().imageIds[checkNotNull(campaign) to name]) {
            "no image '$name' in campaign '$campaign' in this scenario"
        }

    private companion object {
        val WRAPPERS = listOf("npc", "pc", "member")
    }
}
