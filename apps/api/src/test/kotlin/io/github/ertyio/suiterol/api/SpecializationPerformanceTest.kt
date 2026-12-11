// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.features.links.application.SpecializationCycle
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime
import kotlin.uuid.Uuid

/**
 * Spec 014 NFR-004: with 1 000 classes and 2 000 specialization links, adding one more, including the cycle check,
 * takes under 200 ms (3 times that on CI).
 */
class SpecializationPerformanceTest {
    @Test
    fun `adding a specialization among 1000 classes and 2000 links takes under 200 ms`() {
        val dataDir = Files.createTempDirectory("suite-specialization-perf")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Clases", null).id
                val classes = mutableListOf<Uuid>()
                var links = 0
                composition.inCampaignTransaction(campaign) { services ->
                    repeat(CLASSES) { i -> classes += services.characterClasses.create("Clase $i").id }
                    // Class i specializes the classes i/2, i/3 and i-1 (all smaller than i, so there are no cycles).
                    for (i in 1 until CLASSES) {
                        for (p in linkedSetOf(i / 2, i / 3, i - 1)) {
                            if (links < LINKS) {
                                services.links.addSpecialization(classes[i], classes[p])
                                links++
                            }
                        }
                    }
                }
                assertEquals(LINKS, links, "the campaign should hold exactly $LINKS specialization links")
                val limit = if (System.getenv("CI") == "true") LIMIT_MS * 3 else LIMIT_MS
                // Warm up the code paths on a different pair, then measure a valid one and a cycle.
                composition.inCampaign(campaign) { it.links.addSpecialization(classes[CLASSES - 1], classes[5]) }
                val elapsed =
                    measureTime {
                        composition.inCampaign(
                            campaign,
                        ) { it.links.addSpecialization(classes[CLASSES - 2], classes[7]) }
                    }
                println("NFR-004 specialization add: ${elapsed.inWholeMilliseconds} ms (limit $limit ms)")
                assertTrue(elapsed < limit.milliseconds, "adding a specialization took $elapsed")
                val cycleTime =
                    measureTime {
                        assertFailsWith<SpecializationCycle> {
                            composition.inCampaign(campaign) {
                                it.links.addSpecialization(
                                    classes[1],
                                    classes[
                                        CLASSES -
                                            1,
                                    ],
                                )
                            }
                        }
                    }
                println("NFR-004 specialization cycle: ${cycleTime.inWholeMilliseconds} ms")
                assertTrue(cycleTime < limit.milliseconds, "the cycle check took $cycleTime")
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private companion object {
        const val CLASSES = 1000
        const val LINKS = 2000
        const val LIMIT_MS = 200L
    }
}
