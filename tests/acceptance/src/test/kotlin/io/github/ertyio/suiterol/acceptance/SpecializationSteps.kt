// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.datatable.DataTable
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Steps of `character-classes/specializations.feature` (contracts: plan 014 §2.6). "X es especialización de Y" is
 * `PUT /character-classes/{X}/parents/{Y}`; the lineage of a class is `GET /character-classes/{id}/specializations`
 * (`parents`, `specializations`, `ancestorIds`, `descendantIds`); a cycle is `409 specialization-cycle` with the
 * extension `cycle: [{id, name}]` in path order.
 */
class SpecializationSteps {
    @Dado("que la clase u oficio {string} es especialización de {string}")
    fun givenSpecialization(
        child: String,
        parent: String,
    ) {
        specialize(child, parent)
        assertEquals(204, world().status, "setup of the specialization failed: ${world().body}")
    }

    @Cuando("indico que la clase u oficio {string} es especialización de {string}")
    fun specialize(
        child: String,
        parent: String,
    ) = world().put(parentPath(child, world().entityId("class", parent)))

    @Cuando("indico que la clase u oficio {string} es especialización de sí misma")
    fun specializeItself(child: String) = specialize(child, child)

    @Cuando("indico que la clase u oficio {string} es especialización de una clase desconocida")
    fun specializeUnknown(child: String) = world().put(parentPath(child, randomId()))

    @Cuando("indico que la clase u oficio {string} es especialización del PNJ {string}")
    fun specializeNpc(
        child: String,
        npc: String,
    ) = world().put(parentPath(child, world().entityId("npc", npc)))

    @Cuando("quito la especialización de la clase u oficio {string} respecto de {string}")
    fun unspecialize(
        child: String,
        parent: String,
    ) = world().delete(parentPath(child, world().entityId("class", parent)))

    @Cuando("consulto las especializaciones de la clase u oficio {string}")
    fun getLineage(name: String) =
        world().get(world().campaignPath("character-classes", world().entityId("class", name), "specializations"))

    @Entonces("los padres de la respuesta son {string}")
    fun parentsAre(names: String) = assertEquals(idsOf(names), summaries("parents"), "parents; ${world().body}")

    @Entonces("las especializaciones de la respuesta son {string}")
    fun specializationsAre(names: String) =
        assertEquals(idsOf(names), summaries("specializations"), "specializations; ${world().body}")

    @Entonces("las especializaciones de la respuesta, en este orden, son:")
    fun specializationsInOrder(table: DataTable) =
        assertEquals(
            table.asList().filterNotNull(),
            world()
                .json.jsonObject
                .getValue("specializations")
                .jsonArray
                .map {
                    it.jsonObject
                        .getValue("name")
                        .jsonPrimitive.content
                },
            "specializations in order",
        )

    @Entonces("los ascendientes de la respuesta son {string}")
    fun ancestorsAre(names: String) = assertEquals(idsOf(names), ids("ancestorIds"), "ancestors; ${world().body}")

    @Entonces("los descendientes de la respuesta son {string}")
    fun descendantsAre(names: String) = assertEquals(idsOf(names), ids("descendantIds"), "descendants; ${world().body}")

    /** The problem's `cycle` lists these classes, in this order: [path] is `Herrero → Forjador de ecos → Herrero`. */
    @Entonces("el problema nombra el ciclo {string}")
    fun problemNamesCycle(path: String) {
        val cycle =
            world()
                .json.jsonObject
                .getValue("cycle")
                .jsonArray
                .map { it.jsonObject }
        val names = path.split(ARROW)
        assertEquals(names, cycle.map { it.getValue("name").jsonPrimitive.content }, "cycle; ${world().body}")
        assertEquals(
            names.map { world().entityId("class", it) },
            cycle.map { it.getValue("id").jsonPrimitive.content },
            "ids of the cycle",
        )
        assertTrue(cycle.size >= 2, "a cycle has at least two entries")
    }

    private fun parentPath(
        child: String,
        parentId: String,
    ) = world().campaignPath("character-classes", world().entityId("class", child), "parents", parentId)

    /** [names] is a `;`-separated list of class names; an empty text is no class. */
    private fun idsOf(names: String): Set<String> =
        splitList(names).map { world().entityId("class", it.trim()) }.toSet()

    private fun summaries(field: String): Set<String> =
        list(field)
            .map {
                it.jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
            }.toSet()

    private fun ids(field: String): Set<String> = list(field).map { it.jsonPrimitive.content }.toSet()

    private fun list(field: String): JsonArray =
        world()
            .json.jsonObject
            .getValue(field)
            .jsonArray

    private companion object {
        const val ARROW = " → "
    }
}
