// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Steps of `common-knowledge.feature` and the knowledge scenarios of the other features (contracts: plan 008 §2.5,
 * "Block", "Copies" and "PC"). The source of a block is named by its type word (organización, ubicación,
 * clase u oficio) and its key, as in `DeletionSteps`.
 */
class KnowledgeSteps {
    private val notedTimes = mutableMapOf<String, String>()

    // --- Blocks ---

    /** Any entity type of the scenarios by name (used by outlines over the three kinds of source). */
    @Dado("que existe el elemento de tipo {string} {string}")
    fun entityExists(
        type: String,
        name: String,
    ) = givenEntity(Kind.ofSpanish(type), jsonObject("name" to name))

    @Dado("que el conocimiento común del elemento de tipo {string} {string} es {string}")
    fun givenBlock(
        type: String,
        key: String,
        text: String,
    ) {
        writeBlock(type, key, text)
        assertEquals(200, world().status, "setup of the block failed: ${world().body}")
    }

    @Cuando("escribo en el conocimiento común del elemento de tipo {string} {string} el texto {string}")
    fun writeBlock(
        type: String,
        key: String,
        text: String,
    ) {
        world().put(blockPath(type, key), jsonObject("text" to resolveMentions(text)))
        Thread.sleep(CLOCK_TICK_MS)
    }

    @Cuando("vacío el conocimiento común del elemento de tipo {string} {string}")
    fun emptyBlock(
        type: String,
        key: String,
    ) = writeBlock(type, key, "")

    @Cuando("consulto el conocimiento común del elemento de tipo {string} {string}")
    fun getBlock(
        type: String,
        key: String,
    ) = world().get(blockPath(type, key))

    @Cuando("consulto el conocimiento común de un elemento desconocido")
    fun getUnknownBlock() = world().get(world().campaignPath("common-knowledge", "blocks", randomId()))

    @Entonces("el PJ {string} figura en el bloque como {string}")
    fun assigneeState(
        pc: String,
        label: String,
    ) {
        val assignee =
            world()
                .json.jsonObject
                .getValue("assignees")
                .jsonArray
                .map { it.jsonObject }
        val found = assignee.firstOrNull { it.getValue("name").jsonPrimitive.content == pc }
        assertEquals(
            blockState(label),
            assertNotNull(found, "no assignee '$pc' in ${world().body}").text("state"),
        )
    }

    // --- Copies ---

    @Dado("que el PJ {string} tiene la copia del conocimiento común del elemento de tipo {string} {string}")
    fun givenCopy(
        pc: String,
        type: String,
        key: String,
    ) {
        copy(type, key, listOf(pc))
        assertEquals(200, world().status, "setup of the copy failed: ${world().body}")
        Thread.sleep(CLOCK_TICK_MS)
    }

    @Dado("que los PJs {string} tienen la copia del conocimiento común del elemento de tipo {string} {string}")
    fun givenCopies(
        pcs: String,
        type: String,
        key: String,
    ) {
        copy(type, key, splitList(pcs).map { it.trim() })
        assertEquals(200, world().status, "setup of the copies failed: ${world().body}")
        Thread.sleep(CLOCK_TICK_MS)
    }

    @Cuando("actualizo la copia del PJ {string} del conocimiento común del elemento de tipo {string} {string}")
    fun updateCopy(
        pc: String,
        type: String,
        key: String,
    ) {
        copy(type, key, listOf(pc))
        Thread.sleep(CLOCK_TICK_MS)
    }

    /** [pcs] is a `;`-separated list of PC keys. */
    @Cuando("actualizo el conocimiento común del elemento de tipo {string} {string} para los PJs {string}")
    fun updateCopies(
        type: String,
        key: String,
        pcs: String,
    ) = copy(type, key, splitList(pcs).map { it.trim() })

    /** The checked PCs are the active ones, as the shortcut "Los activos" of the dialog selects them (FR-014). */
    @Cuando("actualizo el conocimiento común del elemento de tipo {string} {string} para los PJs activos")
    fun updateForActive(
        type: String,
        key: String,
    ) {
        val w = world()
        w.get(w.campaignPath("player-characters"))
        val active =
            responseEntries()
                .filter { it.getValue("active").jsonPrimitive.boolean }
                .map { ServerWorld.display(it) }
        copy(type, key, active)
    }

    @Cuando("actualizo el conocimiento común de {string} {string} para un PJ desconocido y el PJ {string}")
    fun updateForUnknownAndKnown(
        type: String,
        key: String,
        pc: String,
    ) {
        val w = world()
        w.post(
            w.campaignPath("common-knowledge", "copies"),
            jsonObject(
                "sourceId" to w.entityId(typeKey(type), key),
                "pcIds" to listOf(randomId(), w.entityId("pc", pc)),
            ),
        )
    }

    @Cuando("actualizo el conocimiento común de un elemento desconocido para el PJ {string}")
    fun updateFromUnknownSource(pc: String) {
        val w = world()
        w.post(
            w.campaignPath("common-knowledge", "copies"),
            jsonObject("sourceId" to randomId(), "pcIds" to listOf(w.entityId("pc", pc))),
        )
    }

    @Cuando("actualizo las clases del PJ {string}")
    fun updateClasses(pc: String) =
        world().post(
            world().campaignPath("player-characters", world().entityId("pc", pc), "common-knowledge", "classes"),
        )

    @Cuando("consulto el conocimiento común del PJ {string}")
    fun getPcKnowledge(pc: String) =
        world().get(world().campaignPath("player-characters", world().entityId("pc", pc), "common-knowledge"))

    @Cuando("consulto el conocimiento común del PNJ {string} como si fuera un PJ")
    fun getNpcKnowledgeAsPc(npc: String) =
        world().get(world().campaignPath("player-characters", world().entityId("npc", npc), "common-knowledge"))

    @Cuando("actualizo el conocimiento común del elemento de tipo {string} {string} para el PNJ {string}")
    fun updateForNpc(
        type: String,
        key: String,
        npc: String,
    ) {
        val w = world()
        w.post(
            w.campaignPath("common-knowledge", "copies"),
            jsonObject("sourceId" to w.entityId(typeKey(type), key), "pcIds" to listOf(w.entityId("npc", npc))),
        )
    }

    @Cuando("quito al PJ {string} el conocimiento común del elemento de tipo {string} {string}")
    fun removeCopy(
        pc: String,
        type: String,
        key: String,
    ) = world().delete(
        world().campaignPath(
            "player-characters",
            world().entityId("pc", pc),
            "common-knowledge",
            world().entityId(typeKey(type), key),
        ),
    )

    @Cuando("anoto la hora de la copia del elemento de tipo {string} {string}")
    fun noteCopyTime(
        type: String,
        key: String,
    ) {
        notedTimes[key] = copyOf(type, key).getValue("copiedAt").jsonPrimitive.content
    }

    @Entonces("la copia del elemento de tipo {string} {string} tiene el texto con menciones {string}")
    fun copyText(
        type: String,
        key: String,
        expected: String,
    ) = assertEquals(
        resolveMentions(expected),
        copyOf(type, key).getValue("text").jsonPrimitive.content,
        "text of the copy of '$key'",
    )

    @Entonces("la copia del elemento de tipo {string} {string} está al día")
    fun copyUpToDate(
        type: String,
        key: String,
    ) = assertEquals(false, copyOf(type, key).getValue("outdated").jsonPrimitive.boolean, "copy of '$key' outdated")

    @Entonces("la copia del elemento de tipo {string} {string} está desactualizada")
    fun copyOutdated(
        type: String,
        key: String,
    ) = assertEquals(true, copyOf(type, key).getValue("outdated").jsonPrimitive.boolean, "copy of '$key' outdated")

    @Entonces("la hora de la copia del elemento de tipo {string} {string} no ha cambiado")
    fun copyTimeUnchanged(
        type: String,
        key: String,
    ) = assertEquals(
        notedTimes[key],
        copyOf(type, key).getValue("copiedAt").jsonPrimitive.content,
        "copy time of '$key'",
    )

    @Entonces("la copia del elemento de tipo {string} {string} conserva el nombre {string} y su fuente ya no existe")
    fun copyKeepsName(
        type: String,
        key: String,
        name: String,
    ) {
        val source = copyOf(type, key).getValue("source").jsonObject
        assertEquals(name, source.getValue("name").jsonPrimitive.content, "name of the source of '$key'")
        assertEquals(false, source.getValue("exists").jsonPrimitive.boolean, "source of '$key' exists")
    }

    @Entonces("la copia del elemento de tipo {string} {string} muestra el nombre {string} de su fuente")
    fun copyShowsName(
        type: String,
        key: String,
        name: String,
    ) {
        val source = copyOf(type, key).getValue("source").jsonObject
        assertEquals(name, source.getValue("name").jsonPrimitive.content, "name of the source of '$key'")
        assertEquals(true, source.getValue("exists").jsonPrimitive.boolean, "source of '$key' exists")
    }

    @Entonces("el PJ no tiene copia del elemento de tipo {string} {string}")
    fun noCopy(
        type: String,
        key: String,
    ) = assertNull(findCopy(type, key), "no copy of '$key' expected in ${world().body}")

    @Entonces("la fuente del elemento de tipo {string} {string} figura como {string}")
    fun sourceState(
        type: String,
        key: String,
        label: String,
    ) {
        val source = findSource(type, key)
        assertEquals(
            sourceStateOf(label),
            assertNotNull(source, "no source '$key' in ${world().body}").text("state"),
            "state of the source '$key'",
        )
    }

    @Entonces("la fuente del elemento de tipo {string} {string} no figura")
    fun sourceAbsent(
        type: String,
        key: String,
    ) = assertNull(findSource(type, key), "source '$key' should not be listed in ${world().body}")

    @Entonces("la lista de menciones incluye a {string} de tipo {string} en el conocimiento común")
    fun mentionInBlock(
        key: String,
        type: String,
    ) {
        val rows = world().json.jsonArray.map { it.jsonObject }
        val row =
            rows.firstOrNull {
                ServerWorld.display(it.getValue("source")) == key && it.text("field") == "commonKnowledge"
            }
        val found = assertNotNull(row, "no row '$key' for the common knowledge in ${world().body}")
        assertEquals(Labels.searchType(type), found.getValue("source").jsonObject.text("type"))
    }

    private fun copy(
        type: String,
        key: String,
        pcs: List<String>,
    ) {
        val w = world()
        w.post(
            w.campaignPath("common-knowledge", "copies"),
            jsonObject("sourceId" to w.entityId(typeKey(type), key), "pcIds" to pcs.map { w.entityId("pc", it) }),
        )
    }

    private fun blockPath(
        type: String,
        key: String,
    ) = world().campaignPath("common-knowledge", "blocks", world().entityId(typeKey(type), key))

    private fun copies(): List<JsonObject> =
        world()
            .json.jsonObject
            .getValue("copies")
            .jsonArray
            .map { it.jsonObject }

    private fun findCopy(
        type: String,
        key: String,
    ): JsonObject? {
        val id = world().entityId(typeKey(type), key)
        return copies().firstOrNull {
            it
                .getValue("source")
                .jsonObject
                .getValue("id")
                .jsonPrimitive.content == id
        }
    }

    private fun copyOf(
        type: String,
        key: String,
    ): JsonObject = assertNotNull(findCopy(type, key), "no copy of '$key' in ${world().body}")

    private fun findSource(
        type: String,
        key: String,
    ): JsonObject? {
        val id = world().entityId(typeKey(type), key)
        val sources =
            world()
                .json.jsonObject
                .getValue("sources")
                .jsonArray
                .map { it.jsonObject }
        return sources.firstOrNull { it.getValue("sourceId").jsonPrimitive.content == id }
    }

    private fun blockState(label: String) =
        when (label) {
            "Al día" -> "UP_TO_DATE"
            "Desactualizado" -> "OUTDATED"
            else -> error("unknown block state '$label' (expected Al día or Desactualizado)")
        }

    private fun sourceStateOf(label: String) =
        when (label) {
            "Sin copia" -> "MISSING"
            "Desactualizada" -> "OUTDATED"
            "Al día" -> "UP_TO_DATE"
            else -> error("unknown source state '$label' (expected Sin copia, Desactualizada or Al día)")
        }

    private companion object {
        const val CLOCK_TICK_MS = 5L
    }
}
