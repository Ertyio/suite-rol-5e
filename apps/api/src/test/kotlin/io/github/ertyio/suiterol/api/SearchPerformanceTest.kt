// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.information.application.InfoItemChanges
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.rest.AppInfo
import io.github.ertyio.suiterol.rest.CampaignServices
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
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

    private fun nameOf(
        words: List<String>,
        index: Int,
    ) = "${words[index % words.size]} ${family[index / words.size % family.size]}"

    @Test
    fun `the fixed set of queries answers in under 300 ms with 2000 linked entities`() {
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
                }
            }
        }
    }

    private val locations = mutableListOf<Uuid>()
    private val npcs = mutableListOf<Uuid>()
    private val pcs = mutableListOf<Uuid>()
    private val organizations = mutableListOf<Uuid>()
    private val information = mutableListOf<Uuid>()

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
        val npc = services.npcs.create(NewNpc(nameOf(given, i), description = "Mercader del puerto $i"))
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
    }

    private fun seedInformation(
        services: CampaignServices,
        i: Int,
        npc: Uuid,
    ) {
        val title = if (i % 2 == 0) "Los mapas de Valther $i" else null
        val text = "Valther vende **mapas** falsos en el muelle del faro número $i"
        val about = if (i % 3 == 0) npc else null
        val item =
            services.information
                .create(NewInfoItem(text, title, about))
                .item.id
        information += item
        if (i % 4 == 1) services.information.update(item, InfoItemChanges(draft = Change.Set(true)))
        if (i % 5 == 1) services.information.update(item, InfoItemChanges(rumor = Change.Set(true)))
    }

    private fun measure(
        composition: Composition,
        campaign: CampaignId,
    ) {
        val queries =
            listOf(
                Query("exact", "Elira Valdor"),
                Query("prefix", "eli"),
                Query("several words", "elira gremio"),
                Query("approximate", "Elria Valdr"),
                Query("filtered by type", "elira", listOf("NPC", "PC")),
                Query("secret part", "tesoro faro"),
                Query("information text", "mapas faro"),
                Query("information filtered by type", "mapas", listOf("INFORMATION")),
            )
        val views =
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
        val medians = mutableMapOf<String, Long>()
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }

            suspend fun run(query: Query): Int {
                val response =
                    client.get("/api/campaigns/$campaign/search") {
                        parameter("q", query.text)
                        query.types.forEach { parameter("type", it) }
                    }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText().length
            }

            suspend fun runView(view: View): Int {
                val response =
                    client.get("/api/campaigns/$campaign/information") {
                        view.parameters.forEach { (name, value) -> parameter(name, value) }
                    }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText().length
            }

            suspend fun median(
                name: String,
                call: suspend () -> Int,
            ) {
                assertTrue(call() > 2, "the query '$name' should find something")
                repeat(WARM_UP_RUNS - 1) { call() }
                val times = List(RUNS) { measureTime { call() }.inWholeMilliseconds }.sorted()
                medians[name] = (times[RUNS / 2 - 1] + times[RUNS / 2]) / 2
            }
            queries.forEach { query -> median("search '${query.name}'") { run(query) } }
            views.forEach { view -> median(view.name) { runView(view) } }
        }
        medians.forEach { (name, millis) -> println("PERF $name median: $millis ms") }
        medians.forEach { (name, millis) ->
            assertTrue(millis.milliseconds < LIMIT, "the query '$name' took a median of $millis ms (limit $LIMIT)")
        }
    }

    private class View(
        val name: String,
        val parameters: Map<String, String>,
    )

    private class Query(
        val name: String,
        val text: String,
        val types: List<String> = emptyList(),
    )

    private companion object {
        const val WARM_UP_RUNS = 3
        const val RUNS = 10
        val LIMIT = 300.milliseconds
        const val BATCH = 10
    }
}
