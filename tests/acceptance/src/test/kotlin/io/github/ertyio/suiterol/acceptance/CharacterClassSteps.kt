// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.jsonObject
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Steps of `character-classes.feature` (contracts: plan 008 §2.5, "Classes" and "Holders" and "Roles"). A class or
 * trade is chosen for a PC or an NPC with `PUT /{player-characters|npcs}/{id}/classes/{classId}`.
 */
class CharacterClassSteps {
    @Dado("que existe la clase u oficio {string}")
    fun classExists(name: String) = givenEntity(Kind.CHARACTER_CLASS, jsonObject("name" to name))

    @Cuando("creo la clase u oficio {string}")
    fun createClass(name: String) = createEntity(Kind.CHARACTER_CLASS, jsonObject("name" to name))

    @Cuando("consulto la lista de clases y oficios")
    fun listClasses() = world().get(world().campaignPath("character-classes"))

    @Cuando("consulto la clase u oficio {string}")
    fun getClass(name: String) = world().get(world().campaignPath("character-classes", world().entityId("class", name)))

    @Cuando("consulto quién tiene la clase u oficio {string}")
    fun getHolders(name: String) =
        world().get(world().campaignPath("character-classes", world().entityId("class", name), "holders"))

    @Dado("que el PJ {string} tiene la clase u oficio {string}")
    fun pcHasClassGiven(
        pc: String,
        name: String,
    ) {
        setClass("player-characters", "pc", pc, name)
        assertEquals(204, world().status, "setup of the role link failed: ${world().body}")
    }

    @Dado("que el PNJ {string} tiene la clase u oficio {string}")
    fun npcHasClassGiven(
        npc: String,
        name: String,
    ) {
        setClass("npcs", "npc", npc, name)
        assertEquals(204, world().status, "setup of the role link failed: ${world().body}")
    }

    @Cuando("añado la clase u oficio {string} al PJ {string}")
    fun addClassToPc(
        name: String,
        pc: String,
    ) = setClass("player-characters", "pc", pc, name)

    @Cuando("añado la clase u oficio {string} al PNJ {string}")
    fun addClassToNpc(
        name: String,
        npc: String,
    ) = setClass("npcs", "npc", npc, name)

    @Cuando("quito la clase u oficio {string} al PJ {string}")
    fun removeClassFromPc(
        name: String,
        pc: String,
    ) = world().delete(classPath("player-characters", "pc", pc, name))

    @Cuando("quito la clase u oficio {string} al PNJ {string}")
    fun removeClassFromNpc(
        name: String,
        npc: String,
    ) = world().delete(classPath("npcs", "npc", npc, name))

    @Cuando("consulto las clases u oficios del PJ {string}")
    fun getPcClasses(pc: String) =
        world().get(world().campaignPath("player-characters", world().entityId("pc", pc), "classes"))

    @Cuando("consulto las clases u oficios del PNJ {string}")
    fun getNpcClasses(npc: String) = world().get(world().campaignPath("npcs", world().entityId("npc", npc), "classes"))

    /** [type] is PJ or PNJ, the label of the scenarios. */
    @Entonces("el titular {string} es de tipo {string}")
    fun holderType(
        key: String,
        type: String,
    ) {
        val holder = responseEntries().firstOrNull { ServerWorld.display(it) == key }
        assertEquals(
            Labels.searchType(type),
            assertNotNull(holder, "no holder '$key' in ${world().body}").text("type"),
        )
    }

    private fun setClass(
        resource: String,
        kind: String,
        character: String,
        name: String,
    ) = world().put(classPath(resource, kind, character, name))

    private fun classPath(
        resource: String,
        kind: String,
        character: String,
        name: String,
    ) = world().campaignPath(resource, world().entityId(kind, character), "classes", world().entityId("class", name))
}
