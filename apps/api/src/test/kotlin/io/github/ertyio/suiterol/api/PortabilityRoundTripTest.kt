// SPDX-License-Identifier: AGPL-3.0-or-later
// Test code: long scenarios and fixtures read better whole.
@file:Suppress("LongMethod", "NestedBlockDepth", "MaxLineLength", "MagicNumber")

package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/**
 * Spec 013 FR-022: a campaign with every kind of data exported, imported and exported again gives the same package
 * (but for the campaign's name), and the imported campaign has the same entities, links and texts under the same ids.
 */
class PortabilityRoundTripTest {
    @Test
    fun `export, import and export again gives the same package`() {
        val dataDir = Files.createTempDirectory("suite-portability-roundtrip")
        try {
            Composition(dataDir).use { composition ->
                val world = PortabilityFixtures.seed(composition)
                val first = exportOf(composition, world.campaign.value)
                val imported = composition.portability.importPackage(inputOf(first))
                val second = exportOf(composition, imported.campaignId)
                val forjador =
                    PortabilityFixtures
                        .readZip(
                            first,
                        ).getValue("clases/Forjador de ecos.md")
                        .decodeToString()
                assertTrue(forjador.contains("especializacion_de"), "the specialization is in the file")
                assertTrue(forjador.contains("## Descripción"), "the class description is in the file")
                // Spec 016 FR-021, FR-023: the quantity is written raw, with a point and every digit.
                val elira = PortabilityFixtures.readZip(first).getValue("pnjs/Elira.md").decodeToString()
                assertTrue(elira.contains("tiene:") && elira.contains("cantidad: 2.50"), elira)
                val aguja = PortabilityFixtures.readZip(first).getValue("objetos/Aguja del Alba.md").decodeToString()
                assertTrue(aguja.contains("esta_en:") && aguja.contains("cantidad: 0.000001"), aguja)
                val before = PortabilityFixtures.readZip(first)
                val after = PortabilityFixtures.readZip(second)
                assertEquals(before.keys.toList(), after.keys.toList(), "files and their order")
                for ((path, bytes) in before) {
                    if (path == "Campaña.md") continue
                    assertContentEquals(bytes, after.getValue(path), "'$path' changed in the round trip")
                }
                assertEquals(
                    before
                        .getValue(
                            "Campaña.md",
                        ).decodeToString()
                        .replace("La Costa Rota", "La Costa Rota (importada)"),
                    after.getValue("Campaña.md").decodeToString(),
                )
                assertSameEntities(composition, world.campaign, CampaignId(imported.campaignId), world)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a package in format 2 without objects still imports`() {
        val dataDir = Files.createTempDirectory("suite-portability-v2-no-objects")
        try {
            Composition(dataDir).use { composition ->
                val world = PortabilityFixtures.seed(composition)
                val files = PortabilityFixtures.readZip(exportOf(composition, world.campaign.value))
                assertTrue(files.keys.any { it.startsWith("objetos/") }, "the export has objects")
                assertTrue(files.getValue("Campaña.md").decodeToString().contains("formato: 2"))
                val withoutObjects = files.filterKeys { !it.startsWith("objetos/") }
                val imported = composition.portability.importPackage(inputOf(PortabilityFixtures.zipOf(withoutObjects)))
                val copy = CampaignId(imported.campaignId)
                assertEquals(emptyList(), composition.inCampaign(copy) { it.items.list() })
                assertEquals(
                    composition.inCampaign(world.campaign) { it.concepts.get(world.lenguaMareas) },
                    composition.inCampaign(copy) { it.concepts.get(world.lenguaMareas) },
                )
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a package in format 1, without concepts, still imports`() {
        val dataDir = Files.createTempDirectory("suite-portability-v1")
        try {
            Composition(dataDir).use { composition ->
                val world = PortabilityFixtures.seed(composition)
                val files = PortabilityFixtures.readZip(exportOf(composition, world.campaign.value))
                assertTrue(files.keys.any { it.startsWith("conceptos/") }, "the export has concepts")
                assertTrue(files.getValue("Campaña.md").decodeToString().contains("formato: 2"))
                val v1 = LinkedHashMap<String, ByteArray>()
                for ((path, bytes) in files) {
                    if (path.startsWith("conceptos/")) continue
                    v1[path] =
                        if (path == "Campaña.md") {
                            bytes.decodeToString().replace("formato: 2", "formato: 1").encodeToByteArray()
                        } else {
                            bytes
                        }
                }
                val imported = composition.portability.importPackage(inputOf(PortabilityFixtures.zipOf(v1)))
                val copy = CampaignId(imported.campaignId)
                assertEquals(
                    emptyList(),
                    composition.inCampaign(copy) { it.concepts.list() },
                    "a format 1 package has no concepts",
                )
                assertEquals(
                    composition.inCampaign(world.campaign) { it.npcs.get(world.elira) },
                    composition.inCampaign(copy) { it.npcs.get(world.elira) },
                )
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a package in a newer format than 2 is refused`() {
        val dataDir = Files.createTempDirectory("suite-portability-v3")
        try {
            Composition(dataDir).use { composition ->
                val world = PortabilityFixtures.seed(composition)
                val files = PortabilityFixtures.readZip(exportOf(composition, world.campaign.value))
                files["Campaña.md"] =
                    files
                        .getValue(
                            "Campaña.md",
                        ).decodeToString()
                        .replace("formato: 2", "formato: 3")
                        .encodeToByteArray()
                val result =
                    runCatching { composition.portability.importPackage(inputOf(PortabilityFixtures.zipOf(files))) }
                assertTrue(result.isFailure)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun assertSameEntities(
        composition: Composition,
        original: CampaignId,
        copy: CampaignId,
        world: SeededWorld,
    ) {
        fun <T> both(read: (io.github.ertyio.suiterol.rest.CampaignServices) -> T): Pair<T, T> =
            composition.inCampaign(original, read) to composition.inCampaign(copy, read)

        for (id in listOf(world.elira, world.varo)) {
            val (a, b) = both { it.npcs.get(id) }
            assertEquals(a, b, "NPC $id")
        }
        val (kaelA, kaelB) = both { it.playerCharacters.get(world.kael) }
        assertEquals(kaelA, kaelB)
        // Link ids are in the format (G04): the relations, with their ids, are the same in both campaigns.
        val (relationsA, relationsB) = both { services -> services.freeRelations.list(FreeRelationFilter()) }
        assertTrue(relationsA.isNotEmpty())
        assertEquals(relationsA, relationsB)
        val (membersA, membersB) = both { it.links.membersOfOrganization(world.gremio).map { member -> member.member } }
        assertEquals(membersA, membersB)
        val (conceptA, conceptB) = both { it.concepts.get(world.lenguaMareas) }
        assertEquals(conceptA, conceptB)
        assertEquals(listOf("idioma", "tradición"), conceptA.types)
        val (itemA, itemB) = both { it.items.get(world.agujaDelAlba) }
        assertEquals(itemA, itemB)
        assertEquals(listOf("reliquia", "arma"), itemA.types)
        // Spec 016 FR-023: "Tiene" and "Está en" come back with every digit of their quantity.
        val (holdersA, holdersB) = both { it.links.holdersOfItem(world.agujaDelAlba) }
        assertEquals(holdersA, holdersB)
        assertEquals(listOf("2.50", null), holdersA.map { it.quantity })
        val (placesA, placesB) = both { it.links.locationsOfItem(world.agujaDelAlba) }
        assertEquals(placesA, placesB)
        assertEquals(listOf("0.000001"), placesA.map { it.quantity })
        val (blockA, blockB) = both { it.knowledge.getBlock(world.lenguaMareas) }
        assertEquals(blockA, blockB)
        val (infoA, infoB) = both { it.information.list().map { item -> item.item } }
        assertEquals(infoA, infoB)
        val (copiesA, copiesB) = both { it.knowledge.pcCommonKnowledge(world.kael) }
        assertEquals(copiesA, copiesB)
        val (mentionsA, mentionsB) =
            both {
                it.mentionedIn(world.puertoGris).map { entry ->
                    entry.source.ref to
                        entry.field
                }
            }
        assertEquals(mentionsA.toSet(), mentionsB.toSet())
        assertTrue(EntityRef(EntityType.NPC, world.elira) in mentionsA.map { it.first })
    }

    private fun exportOf(
        composition: Composition,
        campaign: Uuid,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        composition.portability.exportCampaign(campaign).use { exported ->
            exported.writeTo { buffer, offset, length -> out.write(buffer, offset, length) }
        }
        return out.toByteArray()
    }

    private fun inputOf(bytes: ByteArray): PackageInput {
        val stream = bytes.inputStream()
        return PackageInput { buffer -> stream.read(buffer) }
    }
}
