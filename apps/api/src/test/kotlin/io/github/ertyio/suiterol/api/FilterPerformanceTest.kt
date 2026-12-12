// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.concepts.application.NewWorldConcept
import io.github.ertyio.suiterol.features.items.application.NewItem
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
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

/**
 * Spec 017 NFR-001: the values of a filter, and a list filtered by one value, answer in under 500 ms (3× on CI) with
 * 500 entities of each type that has types or roles, a class for each NPC and PC, and every NPC and PC with a text
 * role. Each is the median of 10 requests after a warm-up, through the real routes and the real composition.
 */
class FilterPerformanceTest {
    private val perType = 500

    @Test
    fun `the values of a filter and a filtered list answer in under 500 ms`() {
        val dataDir = Files.createTempDirectory("suite-filter-perf")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Filtros", null).id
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
        (0 until perType).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services ->
                batch.forEach { i ->
                    val types = listOf("tipo ${i % 20}", "Común")
                    services.locations.create(NewLocation("Lugar $i", types = types))
                    services.organizations.create(NewOrganization("Organización $i", types = types))
                    services.concepts.create(NewWorldConcept("Concepto $i", types = types))
                    services.items.create(NewItem("Objeto $i", types = types))
                    val roles = listOf("rol ${i % 20}", "Común")
                    val npc = services.npcs.create(NewNpc("PNJ $i", roles = roles)).id
                    val pc = services.playerCharacters.create(NewPc("PJ $i", roles = roles)).id
                    val characterClass = services.characterClasses.create("Oficio $i").id
                    services.links.setClass(EntityRef(EntityType.NPC, npc), characterClass)
                    services.links.setClass(EntityRef(EntityType.PC, pc), characterClass)
                }
            }
        }
    }

    private fun measure(
        composition: Composition,
        campaign: CampaignId,
    ) {
        val medians = mutableMapOf<String, Long>()
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }

            suspend fun get(
                path: String,
                vararg parameters: Pair<String, String>,
            ): String {
                val response =
                    client.get(
                        "/api/campaigns/$campaign/$path",
                    ) { parameters.forEach { parameter(it.first, it.second) } }
                assertEquals(HttpStatusCode.OK, response.status, response.bodyAsText())
                return response.bodyAsText()
            }

            fun count(body: String): Int = Json.parseToJsonElement(body).jsonArray.size

            for (type in EntityType.entries.filter { it.name in CLASSIFIED }) {
                val values = Json.parseToJsonElement(get("classification-values", "type" to type.name))
                assertTrue(
                    values.jsonObject
                        .getValue("values")
                        .jsonArray.size >= 20,
                    "the values of ${type.name}",
                )
                medians.median("values of ${type.name}") { get("classification-values", "type" to type.name).length }
            }
            for ((path, value) in LISTS) {
                assertTrue(count(get(path, "value" to value)) in 1 until perType, "the list $path by '$value'")
                medians.median("list $path by one value") { get(path, "value" to value).length }
            }
        }
        medians.forEach { (name, millis) -> println("PERF $name median: $millis ms") }
        medians.forEach { (name, millis) ->
            assertTrue(millis.milliseconds < LIMIT, "'$name' took a median of $millis ms (limit $LIMIT)")
        }
    }

    private suspend fun MutableMap<String, Long>.median(
        name: String,
        call: suspend () -> Int,
    ) {
        assertTrue(call() > 2, "'$name' should find something")
        repeat(WARM_UP_RUNS - 1) { call() }
        val times = List(RUNS) { measureTime { call() }.inWholeMilliseconds }.sorted()
        this[name] = (times[RUNS / 2 - 1] + times[RUNS / 2]) / 2
    }

    private companion object {
        const val WARM_UP_RUNS = 3
        const val RUNS = 10
        const val BATCH = 10

        // The limits of the spec apply locally; CI (`CI=true`) allows 3× (owner, 2026-12-06).
        const val CI_FACTOR = 3
        val LIMIT = 500.milliseconds * (if (System.getenv("CI") == "true") CI_FACTOR else 1)
        val CLASSIFIED = setOf("LOCATION", "ORGANIZATION", "WORLD_CONCEPT", "ITEM", "NPC", "PC")
        val LISTS =
            listOf(
                "locations" to "tipo 3",
                "organizations" to "tipo 3",
                "concepts" to "tipo 3",
                "items" to "tipo 3",
                "npcs" to "rol 3",
                "player-characters" to "Oficio 3",
            )
    }
}
