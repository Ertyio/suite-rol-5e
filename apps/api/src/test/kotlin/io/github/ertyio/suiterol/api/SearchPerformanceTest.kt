// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.concepts.application.NewWorldConcept
import io.github.ertyio.suiterol.features.information.application.InfoItemChanges
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.items.application.NewItem
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.rest.AppInfo
import io.github.ertyio.suiterol.rest.CampaignServices
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime
import kotlin.uuid.Uuid

/**
 * NFR-004 (plan 005 section 4, plan 006 section 4): with 500 NPCs, 500 PCs, 500 locations, 500 organizations and
 * 500 information items, linked to each other, every query of a fixed set (searches and the information view,
 * unfiltered and with each filter) answers in under 300 ms, measured as the median of 10 requests after a warm-up. The
 * requests go through the real routes and the real composition, so the time is the server's, from request to
 * response.
 *
 * Spec 007 NFR-004 adds mentions to the seeded texts (every NPC and information item mentions another entity, and
 * 200 information items mention one NPC), a name-only suggestion query, the view filtered by the most mentioned
 * entity, and the rename of that entity, which rewrites the 200 texts and must answer in under 1 s. Deleting an NPC
 * mentioned in 200 texts and linked to 50 locations must also answer in under 1 s (T04).
 *
 * Spec 008 NFR-004 adds 500 classes, a common knowledge block on every fifth organization, location and class (with
 * a mention each), a search over the block text, giving one block to 50 PCs, and reading a PC with 30 copies; each
 * answers in under 300 ms.
 *
 * Spec 014 NFR-004 adds 500 world concepts, a block on every fifth, and two queries over them (by name with the type
 * filter and by type); each answers in under 300 ms.
 *
 * Spec 016 adds 500 objects (types `reliquia` and one of twenty) and two queries over them (by name with the type
 * filter and by type); each answers in under 300 ms.
 *
 * Spec 009 NFR-004 adds 1,000 free relations with 300 distinct labels (50 of them on the first NPC): the list,
 * unfiltered and filtered by that NPC, and the label suggestions each answer in under 300 ms (suggestions: 100 ms).
 *
 * Spec 010 NFR-003 adds 1,000 typed links (a class for each NPC and PC, on top of the members, frequented places,
 * operated places, attitudes and "dentro de" of the seed, which are thousands more): the list of rows, unfiltered and
 * filtered by one entity, the relation searches and the rename of an entity with 200 relations each answer in under
 * 300 ms.
 *
 * Spec 017 NFR-001 gives every NPC one alias in its description (`[el Corsario n]{.alias}`) and adds a search and a
 * mention suggestion query by alias; each answers in under 500 ms (the limit of the other queries).
 *
 * Spec 017 NFR-001 also filters a search by one role (the class of an NPC) and one type; each answers in under 500 ms.
 *
 * The owner raised every 300 ms limit above to 500 ms (2026-12-11, process audit P9: the test failed on CI runners
 * even with the 3× factor); the 100 ms and 1 s limits did not change.
 */
class SearchPerformanceTest {
    private val perType = 500
    private val given =
        listOf(
            "Elira",
            "Brunilda",
            "Kael",
            "Lyra",
            "Marla",
            "Zoe",
            "Bran",
            "Ágata",
            "Tomás",
            "Nerea",
            "Hugo",
            "Irene",
            "Dario",
            "Selene",
            "Ulises",
            "Wanda",
            "Yago",
            "Olga",
            "Pablo",
            "Rosa",
        )
    private val family =
        listOf(
            "Valdor",
            "Mareas",
            "Ceniza",
            "Faro",
            "Roca",
            "Bruma",
            "Salina",
            "Corsaria",
            "Ventura",
            "Alba",
            "Espuma",
            "Gaviota",
            "Brisa",
            "Tormenta",
            "Arrecife",
            "Bajío",
            "Ancla",
            "Cabo",
            "Duna",
            "Estrella",
            "Farol",
            "Gruta",
            "Isla",
            "Junco",
            "Lago",
        )
    private val organizationKinds =
        listOf(
            "Gremio",
            "Culto",
            "Hermandad",
            "Compañía",
            "Orden",
            "Cofradía",
            "Liga",
            "Clan",
            "Consejo",
            "Círculo",
            "Logia",
            "Banda",
            "Escuela",
            "Casa",
            "Alianza",
            "Sociedad",
            "Legión",
            "Tribunal",
            "Congregación",
            "Mesa",
        )

    private fun mention(
        name: String,
        id: Uuid,
    ) = MentionTokens.render(name, id)

    private fun nameOf(
        words: List<String>,
        index: Int,
    ) = "${words[index % words.size]} ${family[index / words.size % family.size]}"

    @Test
    fun `the fixed set of queries answers in under 500 ms with 2000 linked entities`() {
        val dataDir = Files.createTempDirectory("suite-perf-test")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Rendimiento", null).id
                seed(composition, campaign)
                measure(composition, campaign)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun seed(
        composition: Composition,
        campaign: CampaignId,
    ) {
        // Loaded in many small transactions, not one: each commit adds index segments, as real use does (review F2).
        (0 until perType).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services -> batch.forEach { i -> seedEntities(services, i) } }
        }
        (0 until perType).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services ->
                batch.forEach { i ->
                    services.links.addFrequents(npcs[i], locations[i])
                    services.links.addMember(organizations[i], npcs[i])
                    services.links.addMember(organizations[(i + 1) % perType], pcs[i])
                    services.links.addOperatesIn(organizations[i], locations[(i * 3) % perType])
                    services.links.setAttitude(npcs[i], pcs[i], AttitudeValue.entries[i % 4], "Nota $i")
                    // Spec 016: "Tiene" and "Está en" with quantities, found through their readings.
                    services.links.setHolding(objects[i], npcs[i], "$i.5", "kg")
                    services.links.setHolding(objects[(i + 1) % perType], pcs[i], null, null)
                    services.links.setLocatedIn(objects[i], locations[i], "${i + 1}", "cajas")
                }
            }
        }
        (0 until FREE_RELATIONS).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services -> batch.forEach { r -> seedRelation(services, r) } }
        }
        (0 until perType).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services ->
                batch.forEach { i ->
                    services.links.setClass(EntityRef(EntityType.NPC, npcs[i]), characterClasses[i])
                    services.links.setClass(EntityRef(EntityType.PC, pcs[i]), characterClasses[(i + 1) % perType])
                }
            }
        }
        seedHub(composition, campaign)
    }

    /** An NPC with [HUB_OF_RENAME] free relations to as many PCs: the rename of an entity with 200 relations. */
    private fun seedHub(
        composition: Composition,
        campaign: CampaignId,
    ) {
        hub = composition.inCampaign(campaign) { it.npcs.create(NewNpc("Nodo Central")) }.id
        (0 until HUB_OF_RENAME).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services ->
                batch.forEach { r ->
                    services.freeRelations.create(NewFreeRelation(hub, pcs[r % perType], "vínculo $r de"))
                }
            }
        }
    }

    /** Relation [r]: the first [HUB_RELATIONS] start at the first NPC; the others spread over NPCs and orgs. */
    private fun seedRelation(
        services: CampaignServices,
        r: Int,
    ) {
        val (source, target) =
            if (r < HUB_RELATIONS) {
                npcs[0] to pcs[r + 1]
            } else {
                npcs[r % perType] to organizations[(r * 7 + r / perType) % perType]
            }
        val categories = listOf("amistad", "categoría ${r % 20}")
        val data = NewFreeRelation(source, target, "relación ${r % DISTINCT_LABELS} de", categories = categories)
        services.freeRelations.create(data)
    }

    private var hub = Uuid.NIL
    private val locations = mutableListOf<Uuid>()
    private val npcs = mutableListOf<Uuid>()
    private val pcs = mutableListOf<Uuid>()
    private val organizations = mutableListOf<Uuid>()
    private val information = mutableListOf<Uuid>()
    private val characterClasses = mutableListOf<Uuid>()
    private val worldConcepts = mutableListOf<Uuid>()
    private val objects = mutableListOf<Uuid>()

    private fun seedEntities(
        services: CampaignServices,
        i: Int,
    ) {
        val parent = if (i >= given.size) locations[i % given.size] else null
        val secret = if (i % 5 == 0) "El alcalde oculta un tesoro bajo el faro número $i" else null
        locations +=
            services.locations
                .create(NewLocation(nameOf(given, i), parentId = parent, secret = secret))
                .location.id
        val place = locations.last()
        val description =
            "Mercader del puerto $i, socio de ${mention(nameOf(given, i), place)}, a quien llaman " +
                "[el Corsario $i]{.alias}"
        val npc = services.npcs.create(NewNpc(nameOf(given, i), description = description))
        npcs += npc.id
        if (i % 4 == 0) {
            services.npcs.update(npc.id, NpcChanges(secret = Change.Set("Vigila el faro en secreto $i")))
        }
        val newPc = NewPc(nameOf(given, i), player = "Jugador$i", description = "Guerrero errante")
        pcs += services.playerCharacters.create(newPc).id
        val kind = nameOf(organizationKinds, i)
        val newOrganization = NewOrganization(kind, description = "Comercio", types = listOf("gremio"))
        organizations += services.organizations.create(newOrganization).id
        seedInformation(services, i, npc.id)
        characterClasses += services.characterClasses.create("Oficio $i").id
        val concept = NewWorldConcept("Concepto $i", types = listOf("idioma", "tipo ${i % 20}"))
        worldConcepts += services.concepts.create(concept).id
        objects += services.items.create(NewItem("Objeto $i", types = listOf("reliquia", "clase ${i % 20}"))).id
        if (i % BLOCK_EVERY == 0) seedBlocks(services, i, npc.id)
    }

    /** A block on the organization, the location and the class of index [i], each mentioning the NPC [npc]. */
    private fun seedBlocks(
        services: CampaignServices,
        i: Int,
        npc: Uuid,
    ) {
        val text = "Los marineros marcan el **faro** número $i, como ${mention(nameOf(given, i), npc)}"
        listOf(organizations[i], locations[i], characterClasses[i], worldConcepts[i]).forEach {
            services.knowledge.saveBlock(it, text)
        }
    }

    private fun seedInformation(
        services: CampaignServices,
        i: Int,
        npc: Uuid,
    ) {
        val title = if (i % 2 == 0) "Los mapas de Valther $i" else null
        val famous = if (i < MENTIONS_OF_ONE) " y habló con ${mention("Elira Valdor", npcs[0])}" else ""
        val text = "Valther vende **mapas** falsos en el muelle del faro número $i, según ${mention("X", npc)}$famous"
        val about = if (i % 3 == 0) npc else null
        val item =
            services.information
                .create(NewInfoItem(text, title, about))
                .item.id
        information += item
        if (i % 4 == 1) services.information.update(item, InfoItemChanges(draft = Change.Set(true)))
        if (i % 5 == 1) services.information.update(item, InfoItemChanges(rumor = Change.Set(true)))
    }

    /** The concept, object and alias queries must find something. */
    private fun mustFindResults(query: Query): Boolean =
        listOf("concept", "object", "alias", "with value").any { query.name.startsWith(it) }

    private fun searchQueries() =
        listOf(
            Query("exact", "Elira Valdor"),
            Query("prefix", "eli"),
            Query("several words", "elira gremio"),
            Query("approximate", "Elria Valdr"),
            Query("filtered by type", "elira", listOf("NPC", "PC")),
            Query("secret part", "tesoro faro"),
            Query("information text", "mapas faro"),
            Query("block text", "marineros marcan"),
            Query("block bold span", "faro", listOf("ORGANIZATION", "LOCATION", "CHARACTER_CLASS", "WORLD_CONCEPT")),
            Query("class by name", "oficio", listOf("CHARACTER_CLASS")),
            Query("concept by name", "concepto", listOf("WORLD_CONCEPT")),
            Query("concept by type", "idioma"),
            Query("object by name", "objeto", listOf("ITEM")),
            Query("object by type", "reliquia"),
            Query("information filtered by type", "mapas", listOf("INFORMATION")),
            Query("relations by label", "relación 5", listOf("RELATION")),
            Query("relations by label and end", "relación elira", listOf("RELATION")),
            Query("typed relations by reading and end", "miembro gremio", listOf("RELATION")),
            Query("entities and relations", "elira"),
            Query("alias", "corsario 5"),
            Query("role with value", "zoe", listOf("NPC"), extra = mapOf("value" to "Oficio 5")),
            Query("type with value", "gremio", listOf("ORGANIZATION"), extra = mapOf("value" to "GREMIO")),
            Query("alias suggestions", "el corsario", extra = mapOf("match" to "names", "limit" to "8")),
            Query("mention suggestions", "eli", extra = mapOf("match" to "names", "limit" to "8")),
            Query(
                "mention suggestions excluding one",
                "eli",
                extra =
                    mapOf(
                        "match" to "names",
                        "limit" to "8",
                        "exclude" to npcs[0].toString(),
                    ),
            ),
        )

    private fun views() =
        listOf(
            View("view unfiltered", emptyMap()),
            View("view canon=DRAFT", mapOf("canon" to "DRAFT")),
            View("view canon=CANON", mapOf("canon" to "CANON")),
            View("view rumor=true", mapOf("rumor" to "true")),
            View("view linked=true", mapOf("linked" to "true")),
            View("view linked=false", mapOf("linked" to "false")),
            View("view entityId", mapOf("entityId" to npcs[0].toString())),
            View("view rumor+draft+linked", mapOf("canon" to "DRAFT", "rumor" to "true", "linked" to "true")),
        )

    private fun measure(
        composition: Composition,
        campaign: CampaignId,
    ) {
        val queries = searchQueries()
        val views = views()
        val medians = mutableMapOf<String, Long>()
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }

            suspend fun search(query: Query): String {
                val response =
                    client.get("/api/campaigns/$campaign/search") {
                        parameter("q", query.text)
                        query.types.forEach { parameter("type", it) }
                        query.extra.forEach { (name, value) -> parameter(name, value) }
                    }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText()
            }

            suspend fun run(query: Query): Int = search(query).length

            // The concept queries must find concepts (an empty `results` is a short body that passes the length check).
            queries.filter { mustFindResults(it) }.forEach { query ->
                val results =
                    Json
                        .parseToJsonElement(search(query))
                        .jsonObject
                        .getValue("results")
                        .jsonArray
                assertTrue(results.isNotEmpty(), "the query '${query.name}' should find results")
            }

            suspend fun runView(view: View): Int {
                val response =
                    client.get("/api/campaigns/$campaign/information") {
                        view.parameters.forEach { (name, value) -> parameter(name, value) }
                    }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText().length
            }

            queries.forEach { query -> medians.median("search '${query.name}'") { run(query) } }
            views.forEach { view -> medians.median(view.name) { runView(view) } }
        }
        // Each application block runs inside a coroutine test with a time limit (60 s), which the slower CI runners
        // passed when every measurement shared one block: the renames and the knowledge and relation reads get their
        // own blocks.
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }

            // The rename rewrites the 200 texts that mention the first NPC; each run gives it a new name.
            suspend fun rename(round: Int): Int {
                val response =
                    client.patch("/api/campaigns/$campaign/npcs/${npcs[0]}") {
                        contentType(ContentType.Application.Json)
                        setBody("""{"name":"Elira Renombrada $round"}""")
                    }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText().length
            }
            var round = 0
            medians.median(RENAME) { rename(round++) }

            // The rename of the entity with 200 relations rebuilds their search documents.
            suspend fun renameHub(round: Int): Int {
                val response =
                    client.patch("/api/campaigns/$campaign/npcs/$hub") {
                        contentType(ContentType.Application.Json)
                        setBody("""{"name":"Nodo Renombrado $round"}""")
                    }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText().length
            }
            var hubRound = 0
            medians.median(RENAME_RELATIONS) { renameHub(hubRound++) }
        }
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }

            medians += knowledgeMedians(client, composition, campaign)
            medians += relationMedians(client, campaign)
        }
        // The deletion turns the 200 mentions into text and removes the 50 links; each run deletes a new NPC
        // prepared outside the measured time and outside the application block, whose coroutine test has a time limit.
        val victims = prepareVictims(composition, campaign)
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
            medians[DELETION] = deletionMedian(victims) { id -> client.delete("/api/campaigns/$campaign/npcs/$id") }
        }
        medians.forEach { (name, millis) -> println("PERF $name median: $millis ms") }
        medians.forEach { (name, millis) ->
            val limit = limitOf(name)
            assertTrue(millis.milliseconds < limit, "the query '$name' took a median of $millis ms (limit $limit)")
        }
    }

    /** Calls [call] once to check it finds something, warms it up, then stores the median of [RUNS] timed runs. */
    private suspend fun MutableMap<String, Long>.median(
        name: String,
        call: suspend () -> Int,
    ) {
        assertTrue(call() > 2, "the query '$name' should find something")
        repeat(WARM_UP_RUNS - 1) { call() }
        val times = List(RUNS) { measureTime { call() }.inWholeMilliseconds }.sorted()
        this[name] = (times[RUNS / 2 - 1] + times[RUNS / 2]) / 2
    }

    private fun limitOf(name: String) =
        when (name) {
            RENAME, DELETION -> RENAME_LIMIT
            RELATION_LABELS -> SUGGESTIONS_LIMIT
            else -> LIMIT
        }

    /**
     * Spec 009 NFR-004: the list of the 1,000 free relations, the list of the 50 of the first NPC (plus its others) and
     * the label suggestions over 300 distinct labels; the median of each, in ms.
     */
    private suspend fun relationMedians(
        client: HttpClient,
        campaign: CampaignId,
    ): Map<String, Long> {
        suspend fun read(path: String) {
            val response = client.get(path)
            assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
            assertTrue(response.bodyAsText().length > 2, "$path should find something")
        }

        suspend fun median(path: String): Long {
            repeat(WARM_UP_RUNS) { read(path) }
            val times = List(RUNS) { measureTime { read(path) }.inWholeMilliseconds }.sorted()
            return (times[RUNS / 2 - 1] + times[RUNS / 2]) / 2
        }
        val base = "/api/campaigns/$campaign"
        return mapOf(
            RELATIONS to median("$base/relations"),
            RELATIONS_OF_ONE to median("$base/relations?entityId=${npcs[0]}"),
            RELATIONS_OF_HUB to median("$base/relations?entityId=$hub"),
            RELATION_LABELS to median("$base/relation-labels?q=relaci%C3%B3n+1"),
        )
    }

    /**
     * Spec 008 NFR-004: giving one block to 50 PCs (the block changes before each run, outside the time, so every
     * copy is written) and reading the common knowledge of a PC with 30 copies; the median of each, in ms.
     */
    private suspend fun knowledgeMedians(
        client: HttpClient,
        composition: Composition,
        campaign: CampaignId,
    ): Map<String, Long> {
        val source = organizations[0]
        val copied = pcs.take(PCS_OF_ONE_BLOCK)
        var version = 0
        val copyTimes =
            List(WARM_UP_RUNS + RUNS) {
                val text = "Texto ${version++} del gremio"
                composition.inCampaign(campaign) { services -> services.knowledge.saveBlock(source, text) }
                measureTime { copyBlock(client, campaign, source, copied) }.inWholeMilliseconds
            }.drop(WARM_UP_RUNS).sorted()
        val reader = pcs[PCS_OF_ONE_BLOCK]
        val sources =
            listOf(organizations, locations, characterClasses).flatMap { all ->
                all.filterIndexed { i, _ -> i % BLOCK_EVERY == 0 }.take(COPIES_OF_ONE_PC / 3)
            }
        composition.inCampaign(campaign) { services ->
            sources.forEach { services.knowledge.copyToPcs(it, listOf(reader)).source }
        }

        suspend fun read() {
            val response = client.get("/api/campaigns/$campaign/player-characters/$reader/common-knowledge")
            assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
            assertTrue(response.bodyAsText().length > 2 * COPIES_OF_ONE_PC)
        }
        repeat(WARM_UP_RUNS) { read() }
        val readTimes = List(RUNS) { measureTime { read() }.inWholeMilliseconds }.sorted()
        return mapOf(
            COPY to (copyTimes[RUNS / 2 - 1] + copyTimes[RUNS / 2]) / 2,
            READ to (readTimes[RUNS / 2 - 1] + readTimes[RUNS / 2]) / 2,
        )
    }

    private suspend fun copyBlock(
        client: HttpClient,
        campaign: CampaignId,
        source: Uuid,
        copied: List<Uuid>,
    ) {
        val response =
            client.post("/api/campaigns/$campaign/common-knowledge/copies") {
                contentType(ContentType.Application.Json)
                setBody("""{"sourceId":"$source","pcIds":[${copied.joinToString(",") { "\"$it\"" }}]}""")
            }
        assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
    }

    /** NPCs that 200 information items mention and that frequent 50 locations, one per run of the deletion. */
    private fun prepareVictims(
        composition: Composition,
        campaign: CampaignId,
    ): List<Uuid> =
        List(WARM_UP_RUNS + RUNS) { round ->
            composition.inCampaign(campaign) { services ->
                val victim = services.npcs.create(NewNpc("Víctima $round")).id
                repeat(MENTIONS_OF_ONE) {
                    services.information.create(NewInfoItem("Se dice de ${mention("Víctima $round", victim)} $it"))
                }
                (0 until LINKS_OF_ONE).forEach { services.links.addFrequents(victim, locations[it]) }
                victim
            }
        }

    /** The median, in ms, of the requests that delete [victims]; the first runs warm up. */
    private suspend fun deletionMedian(
        victims: List<Uuid>,
        delete: suspend (Uuid) -> HttpResponse,
    ): Long {
        val times =
            victims.mapIndexed { round, id ->
                measureTime { assertEquals(HttpStatusCode.NoContent, delete(id).status) }
                    .inWholeMilliseconds
                    .takeIf { round >= WARM_UP_RUNS }
            }
        val sorted = times.filterNotNull().sorted()
        return (sorted[RUNS / 2 - 1] + sorted[RUNS / 2]) / 2
    }

    private class View(
        val name: String,
        val parameters: Map<String, String>,
    )

    private class Query(
        val name: String,
        val text: String,
        val types: List<String> = emptyList(),
        val extra: Map<String, String> = emptyMap(),
    )

    private companion object {
        const val WARM_UP_RUNS = 3
        const val RUNS = 10

        /**
         * The limits of the specs (spec 007 and 008 NFR-004) apply on the developer's machine. Shared CI runners
         * (`CI=true`, set by GitHub Actions) are slower and noisier, so CI allows [CI_FACTOR] times more (owner,
         * 2026-12-06: a general rule for performance tests).
         */
        const val CI_FACTOR = 3
        val FACTOR = if (System.getenv("CI") == "true") CI_FACTOR else 1
        val LIMIT = 500.milliseconds * FACTOR
        val RENAME_LIMIT = 1000.milliseconds * FACTOR
        val SUGGESTIONS_LIMIT = 100.milliseconds * FACTOR
        const val RELATIONS = "list of the rows of 1000 free relations and 1000 typed links"
        const val RELATIONS_OF_ONE = "list of the rows of one entity"
        const val RELATIONS_OF_HUB = "list of the rows of an entity with 200 relations"
        const val RENAME_RELATIONS = "rename of an entity with 200 relations"
        const val HUB_OF_RENAME = 200
        const val RELATION_LABELS = "label suggestions with 300 distinct labels"
        const val FREE_RELATIONS = 1000
        const val HUB_RELATIONS = 50
        const val DISTINCT_LABELS = 300
        const val RENAME = "rename of an entity mentioned in 200 texts"
        const val DELETION = "deletion of an NPC mentioned in 200 texts and linked to 50 locations"
        const val COPY = "copy of one block to 50 PCs"
        const val READ = "read of a PC with 30 copies"
        const val BLOCK_EVERY = 5
        const val PCS_OF_ONE_BLOCK = 50
        const val COPIES_OF_ONE_PC = 30
        const val LINKS_OF_ONE = 50
        const val MENTIONS_OF_ONE = 200
        const val BATCH = 10
    }
}
