// SPDX-License-Identifier: AGPL-3.0-or-later
// Test code: long scenarios and fixtures read better whole.
@file:Suppress("LongMethod", "NestedBlockDepth", "MaxLineLength", "MagicNumber")

package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.concepts.application.NewWorldConcept
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.items.application.NewItem
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import io.github.ertyio.suiterol.rest.CampaignServices
import java.nio.file.Files
import java.nio.file.Path
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import kotlin.uuid.Uuid

/**
 * Spec 013 NFR-004 (plan 013 section 4): a campaign with 1,000 entities and information items (200 NPCs, 200 PCs, 200
 * locations, 200 organizations, 200 concepts, 200 objects and 200 information items), 3,000 links and relations and 100 images of 1 MiB exports
 * in under 10 s, is checked in under 10 s and is imported in under 20 s. Each time is the best of the runs after a
 * warm-up; the times are printed. CI allows 3 times the limits.
 */
class PortabilityPerformanceTest {
    private val npcs = mutableListOf<Uuid>()
    private val pcs = mutableListOf<Uuid>()
    private val locations = mutableListOf<Uuid>()
    private val organizations = mutableListOf<Uuid>()
    private val classes = mutableListOf<Uuid>()
    private val concepts = mutableListOf<Uuid>()
    private val items = mutableListOf<Uuid>()

    @Test
    fun `a campaign of 1000 entities, 3000 links and 100 images exports, checks and imports within the limits`() {
        val dataDir = Files.createTempDirectory("suite-portability-perf")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Rendimiento", null).id
                seed(composition, campaign)
                measure(composition, campaign, dataDir)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun seed(
        composition: Composition,
        campaign: CampaignId,
    ) {
        (0 until PER_TYPE).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services -> batch.forEach { seedEntities(services, it) } }
        }
        (0 until PER_TYPE).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services -> batch.forEach { seedLinks(services, it) } }
        }
        (0 until FREE_RELATIONS).chunked(BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services ->
                batch.forEach { r ->
                    val source = if (r % 2 == 0) npcs[r % PER_TYPE] else pcs[r % PER_TYPE]
                    val target = organizations[(r * 7 + r / PER_TYPE) % PER_TYPE]
                    services.freeRelations.create(
                        NewFreeRelation(
                            source,
                            target,
                            "relación ${r % LABELS} de",
                            categories = listOf("amistad", "tipo ${r % 20}"),
                        ),
                    )
                }
            }
        }
        (0 until IMAGES).chunked(IMAGE_BATCH).forEach { batch ->
            composition.inCampaignTransaction(campaign) { services ->
                batch.forEach { i ->
                    val image =
                        services.images
                            .upload("imagen $i.png", imageBytes(i))
                            .image.id
                    services.npcs.setPortrait(npcs[i], image)
                }
            }
        }
    }

    private fun seedEntities(
        services: CampaignServices,
        i: Int,
    ) {
        val place =
            services.locations
                .create(
                    NewLocation("Lugar $i", parentId = locations.getOrNull(i / 10), secret = "Secreto $i"),
                ).location.id
        locations += place
        npcs +=
            services.npcs
                .create(
                    NewNpc("PNJ $i", description = "Vive en ${PortabilityFixtures.mention("Lugar $i", place)}."),
                ).id
        pcs += services.playerCharacters.create(NewPc("PJ $i", player = "Jugador $i")).id
        organizations += services.organizations.create(NewOrganization("Organización $i", types = listOf("gremio"))).id
        classes += services.characterClasses.create("Oficio $i").id
        concepts += services.concepts.create(NewWorldConcept("Concepto $i", types = listOf("idioma"))).id
        if (i % 5 == 0) services.knowledge.saveBlock(concepts.last(), "Concepto $i, conocido en la costa.")
        items +=
            services.items
                .create(
                    NewItem(
                        "Objeto $i",
                        description = "Guardado en ${PortabilityFixtures.mention("Lugar $i", place)}.",
                        types = listOf("reliquia"),
                    ),
                ).id
        services.information.create(
            NewInfoItem(
                "Información $i sobre ${PortabilityFixtures.mention("PNJ $i", npcs.last())}",
                "Dato $i",
                npcs.last(),
            ),
        )
    }

    private fun seedLinks(
        services: CampaignServices,
        i: Int,
    ) {
        services.links.addFrequents(npcs[i], locations[i])
        services.links.addMember(organizations[i], npcs[i])
        services.links.addMember(organizations[(i + 1) % PER_TYPE], pcs[i])
        services.links.addOperatesIn(organizations[i], locations[(i * 3) % PER_TYPE])
        services.links.setAttitude(npcs[i], pcs[i], AttitudeValue.entries[i % AttitudeValue.entries.size], "Nota $i")
        services.links.setHolding(items[i], npcs[i], "$i.50", "kg")
        services.links.setHolding(items[(i + 1) % PER_TYPE], pcs[i], null, "un saco")
        services.links.setLocatedIn(items[i], locations[(i * 7) % PER_TYPE], "0.000001", null)
        services.links.setClass(EntityRef(EntityType.NPC, npcs[i]), classes[i])
        services.links.setClass(EntityRef(EntityType.PC, pcs[i]), classes[(i + 1) % PER_TYPE])
    }

    /** A PNG-like file of 1 MiB whose bytes do not compress and differ from every other image. */
    private fun imageBytes(seed: Int): ByteArray =
        byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) + Random(seed).nextBytes(ONE_MIB - 8)

    private fun measure(
        composition: Composition,
        campaign: CampaignId,
        dataDir: Path,
    ) {
        val file = Files.createTempFile(dataDir, "paquete", ".zip")
        val times = mutableMapOf<String, Duration>()
        val export = {
            Files.newOutputStream(file).use { out ->
                composition.portability.exportCampaign(campaign.value).use { exported ->
                    exported.writeTo { buffer, offset, length -> out.write(buffer, offset, length) }
                }
            }
        }
        val input = {
            Files.newInputStream(file).let { stream ->
                PackageInput { buffer -> stream.read(buffer) } to
                    stream
            }
        }
        times["export"] = best(export)
        println("PERF package of ${Files.size(file) / ONE_MIB} MiB")
        times["check"] =
            best {
                val (source, stream) = input()
                stream.use { assertTrue(composition.portability.checkPackage(source).importable) }
            }
        times["import"] =
            best {
                val (source, stream) = input()
                stream.use { composition.portability.importPackage(source) }
            }
        times.forEach { (name, time) -> println("PERF $name: ${time.inWholeMilliseconds} ms") }
        assertTrue(times.getValue("export") < EXPORT_LIMIT, "export took ${times["export"]} (limit $EXPORT_LIMIT)")
        assertTrue(times.getValue("check") < CHECK_LIMIT, "check took ${times["check"]} (limit $CHECK_LIMIT)")
        assertTrue(times.getValue("import") < IMPORT_LIMIT, "import took ${times["import"]} (limit $IMPORT_LIMIT)")
    }

    /** One warm-up run, then the best of [RUNS]. */
    private fun best(action: () -> Unit): Duration {
        action()
        return List(RUNS) { measureTimedValue { action() }.duration }.min()
    }

    private companion object {
        const val PER_TYPE = 200
        const val BATCH = 50
        const val IMAGE_BATCH = 10
        const val IMAGES = 100
        const val FREE_RELATIONS = 1600
        const val LABELS = 300
        const val ONE_MIB = 1024 * 1024
        const val RUNS = 2
        const val CI_FACTOR = 3
        private val factor = if (System.getenv("CI") == "true") CI_FACTOR else 1
        val EXPORT_LIMIT = 10.seconds * factor
        val CHECK_LIMIT = 10.seconds * factor
        val IMPORT_LIMIT = 20.seconds * factor
    }
}
