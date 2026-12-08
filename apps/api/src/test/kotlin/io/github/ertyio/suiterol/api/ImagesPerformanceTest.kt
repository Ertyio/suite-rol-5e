// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/**
 * Spec 012 NFR-004 (plan 012 section 4): uploading a 10 MiB image answers in under 2 s; the gallery with 200 images,
 * each used by up to 5 entities (600 uses in all), and the list of 200 NPCs with portraits answer in under 300 ms
 * (the bytes of the images are not part of those reads). Each is the median of the runs after a warm-up; CI allows 3
 * times the limit.
 */
class ImagesPerformanceTest {
    @Test
    fun `uploading 10 MiB, the gallery with 200 images and the list of 200 NPCs with portraits are fast`() {
        val dataDir = Files.createTempDirectory("suite-images-perf")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Retratos", null).id
                seed(composition, campaign)
                measure(composition, campaign)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    /**
     * 200 images; image `i` is used by `i % 5 + 1` entities, the first 200 of them NPCs and the other 400 PCs, so there
     * are 200 NPCs with a portrait.
     */
    private fun seed(
        composition: Composition,
        campaign: CampaignId,
    ) {
        composition.inCampaignTransaction(campaign) { services ->
            val images =
                List(IMAGES) {
                    services.images
                        .upload("imagen $it.png", ImageSamples.png(it))
                        .image.id
                }
            var entity = 0
            images.forEachIndexed { index, image ->
                repeat(index % MAX_USERS + 1) {
                    if (entity < NPCS) {
                        val npc = services.npcs.create(NewNpc("PNJ $entity")).id
                        services.npcs.setPortrait(npc, image)
                    } else {
                        val pc = services.playerCharacters.create(NewPc("PJ $entity")).id
                        services.playerCharacters.setPortrait(pc, image)
                    }
                    entity++
                }
            }
            assertEquals(NPCS + PCS, entity)
        }
    }

    private fun measure(
        composition: Composition,
        campaign: CampaignId,
    ) {
        val base = "/api/campaigns/$campaign"
        val medians = mutableMapOf<String, Duration>()
        var uploads = 0
        testApplication {
            application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
            medians["upload of 10 MiB"] =
                median(UPLOAD_RUNS, warmUp = 1) {
                    val bytes = ImageSamples.pngOfSize(TEN_MIB).also { it[it.size - 1] = uploads++.toByte() }
                    val response = client.uploadImage(campaign, "grande.png", bytes)
                    assertEquals(HttpStatusCode.Created, response.status, response.bodyAsText())
                }
            medians["gallery of 200 images"] = median(RUNS, WARM_UP_RUNS) { read(client, "$base/images") }
            medians["list of 200 NPCs with portraits"] = median(RUNS, WARM_UP_RUNS) { read(client, "$base/npcs") }
        }
        medians.forEach { (name, time) -> println("PERF $name median: ${time.inWholeMilliseconds} ms") }
        assertTrue(medians.getValue("upload of 10 MiB") < UPLOAD_LIMIT, "upload: ${medians["upload of 10 MiB"]}")
        listOf("gallery of 200 images", "list of 200 NPCs with portraits").forEach {
            assertTrue(medians.getValue(it) < READ_LIMIT, "$it took a median of ${medians[it]} (limit $READ_LIMIT)")
        }
    }

    private suspend fun read(
        client: HttpClient,
        path: String,
    ) {
        val response = client.get(path)
        assertEquals(HttpStatusCode.OK, response.status, "$path: ${response.bodyAsText()}")
    }

    private suspend fun median(
        runs: Int,
        warmUp: Int,
        action: suspend () -> Unit,
    ): Duration {
        repeat(warmUp) { action() }
        val times = List(runs) { measureTime { action() } }.sorted()
        return if (runs % 2 == 0) (times[runs / 2 - 1] + times[runs / 2]) / 2 else times[runs / 2]
    }

    private companion object {
        const val IMAGES = 200
        const val MAX_USERS = 5
        const val NPCS = 200
        const val PCS = 400
        const val TEN_MIB = 10 * 1024 * 1024
        const val UPLOAD_RUNS = 5
        const val WARM_UP_RUNS = 3
        const val RUNS = 10
        const val CI_FACTOR = 3
        private val factor = if (System.getenv("CI") == "true") CI_FACTOR else 1
        val UPLOAD_LIMIT = 2.seconds * factor
        val READ_LIMIT = 300.milliseconds * factor
    }
}
