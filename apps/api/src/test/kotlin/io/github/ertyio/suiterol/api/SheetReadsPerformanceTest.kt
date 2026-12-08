// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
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
 * Spec 011 NFR-003 (plan 011 section 4): with 200 links on an NPC and 200 on a location, every read their sheets make
 * (the reads of `web/src/features/npcs` and `web/src/features/locations` and of the shared blocks they use, plus the
 * free relations of one entity) answers in under 300 ms, and so does the PCs of a location with `includeContained`
 * over 100 contained locations. Each is the median of 10 requests after a warm-up; CI allows 3 times the limit.
 */
class SheetReadsPerformanceTest {
    private val pcs = mutableListOf<Uuid>()
    private var npc = Uuid.NIL
    private var location = Uuid.NIL

    @Test
    fun `the reads of the sheets with 200 links answer in under 300 ms`() {
        val dataDir = Files.createTempDirectory("suite-sheet-perf")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Fichas", null).id
                seed(composition, campaign)
                measure(composition, campaign)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    /**
     * An NPC with 200 links (60 known places, 60 attitudes, 40 memberships, 40 free relations) and a location with 200
     * links (100 contained locations, each known by a PC, plus 50 NPCs there and 50 organizations operating there).
     */
    private fun seed(
        composition: Composition,
        campaign: CampaignId,
    ) {
        composition.inCampaignTransaction(campaign) { services ->
            npc = services.npcs.create(NewNpc("Elira")).id
            location =
                services.locations
                    .create(NewLocation("Puerto Gris"))
                    .location.id
            repeat(PER_KIND) { i -> pcs += services.playerCharacters.create(NewPc("Heroe $i")).id }
        }
        val places = mutableListOf<Uuid>()
        composition.inCampaignTransaction(campaign) { services ->
            repeat(CONTAINED) { i ->
                places +=
                    services.locations
                        .create(NewLocation("Sitio $i", parentId = location))
                        .location.id
            }
            repeat(KNOWN_PLACES) { i -> services.links.addFrequents(npc, places[i]) }
            repeat(ATTITUDES) { i -> services.links.setAttitude(npc, pcs[i], AttitudeValue.entries[i % 4], "Nota $i") }
            repeat(MEMBERSHIPS) { i ->
                val org = services.organizations.create(NewOrganization("Gremio $i")).id
                services.links.addMember(org, npc)
                services.links.addOperatesIn(org, location)
            }
            repeat(FREE_RELATIONS) { i -> services.freeRelations.create(NewFreeRelation(npc, pcs[i], "vínculo $i de")) }
            repeat(NPCS_AT_LOCATION) { i ->
                val other = services.npcs.create(NewNpc("Vecino $i")).id
                services.links.addFrequents(other, location)
            }
            repeat(CONTAINED) { i -> services.links.addPcFrequents(pcs[i % pcs.size], places[i]) }
            repeat(PER_KIND - MEMBERSHIPS) { i ->
                val org = services.organizations.create(NewOrganization("Orden $i")).id
                services.links.addOperatesIn(org, location)
            }
        }
    }

    private fun measure(
        composition: Composition,
        campaign: CampaignId,
    ) {
        val base = "/api/campaigns/$campaign"
        val paths =
            linkedMapOf(
                "NPC sheet: npc" to "$base/npcs/$npc",
                "NPC sheet: npc-roles" to "$base/npc-roles?prefix=",
                "NPC sheet: frequented-locations" to "$base/npcs/$npc/frequented-locations",
                "NPC sheet: organizations" to "$base/npcs/$npc/organizations",
                "NPC sheet: attitudes" to "$base/npcs/$npc/attitudes",
                "NPC sheet: player-characters" to "$base/player-characters",
                "NPC sheet: mentioned-in" to "$base/entities/$npc/mentioned-in",
                "NPC sheet: information of the NPC" to "$base/information?entityId=$npc",
                "NPC sheet: free relations" to "$base/relations?entityId=$npc&kind=FREE",
                "Location sheet: location" to "$base/locations/$location",
                "Location sheet: locations" to "$base/locations",
                "Location sheet: location-types" to "$base/location-types",
                "Location sheet: npcs" to "$base/locations/$location/npcs?includeContained=false",
                "Location sheet: npcs with contained" to "$base/locations/$location/npcs?includeContained=true",
                "Location sheet: organizations" to "$base/locations/$location/organizations",
                "Location sheet: mentioned-in" to "$base/entities/$location/mentioned-in",
                "Location sheet: information of the location" to "$base/information?entityId=$location",
                "Location sheet: free relations" to "$base/relations?entityId=$location&kind=FREE",
                "PCs of the location" to "$base/locations/$location/player-characters?includeContained=false",
                "PCs of the location with 100 contained" to
                    "$base/locations/$location/player-characters?includeContained=true",
            )
        val medians = mutableMapOf<String, Long>()
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
            paths.forEach { (name, path) -> medians[name] = median(client, path) }
        }
        medians.forEach { (name, millis) -> println("PERF $name median: $millis ms") }
        medians.forEach { (name, millis) ->
            assertTrue(millis.milliseconds < LIMIT, "the read '$name' took a median of $millis ms (limit $LIMIT)")
        }
    }

    private suspend fun median(
        client: HttpClient,
        path: String,
    ): Long {
        suspend fun read() {
            val response = client.get(path)
            assertEquals(HttpStatusCode.OK, response.status, "$path: ${response.bodyAsText()}")
        }
        repeat(WARM_UP_RUNS) { read() }
        val times = List(RUNS) { measureTime { read() }.inWholeMilliseconds }.sorted()
        return (times[RUNS / 2 - 1] + times[RUNS / 2]) / 2
    }

    private companion object {
        const val WARM_UP_RUNS = 3
        const val RUNS = 10
        const val CI_FACTOR = 3
        val LIMIT = 300.milliseconds * (if (System.getenv("CI") == "true") CI_FACTOR else 1)
        const val PER_KIND = 60
        const val CONTAINED = 100
        const val KNOWN_PLACES = 60
        const val ATTITUDES = 60
        const val MEMBERSHIPS = 40
        const val FREE_RELATIONS = 40
        const val NPCS_AT_LOCATION = 50
    }
}
