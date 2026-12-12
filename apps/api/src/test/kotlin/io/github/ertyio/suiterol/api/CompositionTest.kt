// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.knowledge.domain.CopyState
import io.github.ertyio.suiterol.features.links.application.FreeRelationPatch
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import io.github.ertyio.suiterol.features.locations.application.ContainedMode
import io.github.ertyio.suiterol.features.locations.application.LocationChanges
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.organizations.application.OrganizationChanges
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.features.playercharacters.application.PcChanges
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.RelationResult
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The entities found by [query], as the searches of this test were before relations became results too. */
private fun SearchEntities.entities(query: String): List<EntityResult> = invoke(query).filterIsInstance<EntityResult>()

class CompositionTest {
    @Test
    fun `registers the describers, indexes writes and counts entities`() {
        Composition(Files.createTempDirectory("suite-composition-test")).use { composition ->
            val campaign = composition.campaigns.create("La Costa Rota", null)
            val location =
                composition.inCampaign(campaign.id) { it.locations.create(NewLocation("Puerto Gris")) }.location
            val newNpc = NewNpc("Elira", roles = listOf("mercader"))
            val npc = composition.inCampaign(campaign.id) { it.npcs.create(newNpc) }
            composition.withEntityTypes(campaign.id) { types ->
                assertEquals(EntityType.entries, types.all.map { it.type }.sorted())
                assertEquals("Puerto Gris", types[EntityType.LOCATION].describer.summary(location.id)?.name)
                assertEquals("Elira", types[EntityType.NPC].describer.summary(npc.id)?.name)
            }
            val foundLocation = composition.inCampaign(campaign.id) { it.search.entities("puerto") }
            assertEquals(listOf(location.id), foundLocation.map { it.ref.id })
            val foundNpc = composition.inCampaign(campaign.id) { it.search.entities("elira") }
            assertEquals(listOf(npc.id), foundNpc.map { it.ref.id })
            val kael = composition.inCampaign(campaign.id) { it.playerCharacters.create(NewPc("Kael")) }
            val gremio = composition.inCampaign(campaign.id) { it.organizations.create(NewOrganization("Gremio")) }
            assertEquals(
                listOf(kael.id),
                composition.inCampaign(campaign.id) { it.search.entities("kael") }.map { it.ref.id },
            )
            val foundGremio = composition.inCampaign(campaign.id) { it.search.entities("gremio") }
            assertEquals(listOf(gremio.id), foundGremio.map { it.ref.id })
            val note = composition.inCampaign(campaign.id) { it.information.create(NewInfoItem("Valther vende mapas")) }
            assertEquals("Valther vende mapas", note.displayName)
            assertEquals(
                listOf(note.item.id),
                composition.inCampaign(campaign.id) { it.search.entities("mapas") }.map { it.ref.id },
            )
            val contents = composition.campaigns.get(campaign.id).contents
            assertEquals(1, contents[EntityType.LOCATION])
            assertEquals(1, contents[EntityType.NPC])
            assertEquals(1, contents[EntityType.PC])
            assertEquals(1, contents[EntityType.ORGANIZATION])
            assertEquals(1, contents[EntityType.INFORMATION])
        }
    }

    @Test
    fun `links NPCs to locations, creating one from a location and reading the relative paths`() {
        Composition(Files.createTempDirectory("suite-composition-links-test")).use { composition ->
            val campaign = composition.campaigns.create("La Costa Rota", null)
            val port = composition.inCampaign(campaign.id) { it.locations.create(NewLocation("Puerto Gris")) }.location
            val newInn = NewLocation("La Sirena Varada", parentId = port.id)
            val inn = composition.inCampaign(campaign.id) { it.locations.create(newInn) }.location
            val elira = composition.inCampaign(campaign.id) { it.npcs.createAtLocation(inn.id, NewNpc("Elira")) }

            val frequented = composition.inCampaign(campaign.id) { it.links.frequentedLocations(elira.id) }
            assertEquals(listOf(inn.id), frequented.map { it.location.ref.id })
            assertEquals(listOf("Puerto Gris", "La Sirena Varada"), frequented.single().path.map { it.name })

            val below = composition.inCampaign(campaign.id) { it.links.npcsOfLocation(port.id, true) }
            assertEquals(listOf("La Sirena Varada"), below.single().relativePath.map { it.name })
            assertEquals(emptyList(), composition.inCampaign(campaign.id) { it.links.npcsOfLocation(port.id, false) })

            composition.withEntityTypes(campaign.id) { types ->
                val document = types[EntityType.NPC].describer.searchDocument(elira.id)
                val locations = document?.fields?.singleOrNull { it.key == "locations" }?.text
                assertEquals("Puerto Gris, La Sirena Varada", locations)
            }

            composition.inCampaign(campaign.id) { it.links.removeFrequents(elira.id, inn.id) }
            assertEquals(emptyList(), composition.inCampaign(campaign.id) { it.links.frequentedLocations(elira.id) })
        }
    }

    @Test
    fun `memberships and organization renames update the search documents of NPCs and PCs in the same transaction`() {
        Composition(Files.createTempDirectory("suite-composition-members-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val elira = composition.inCampaign(id) { it.npcs.create(NewNpc("Elira")) }
            val kael = composition.inCampaign(id) { it.playerCharacters.create(NewPc("Kael")) }
            val gremio = composition.inCampaign(id) { it.organizations.create(NewOrganization("Gremio de la Marea")) }
            composition.inCampaign(id) { it.links.addMember(gremio.id, elira.id) }
            composition.inCampaign(id) { it.links.addMember(gremio.id, kael.id) }

            val byOrganization = composition.found(id, "elira gremio").single()
            assertEquals(elira.id, byOrganization.ref.id)
            assertEquals("organizations", byOrganization.matchedField)
            assertEquals(listOf(kael.id), composition.found(id, "kael marea").map { it.ref.id })

            val rename = OrganizationChanges(name = Change.Set("Hermandad del Faro"))
            composition.inCampaign(id) { it.organizations.update(gremio.id, rename) }
            assertEquals(listOf(elira.id), composition.found(id, "elira hermandad").map { it.ref.id })
            assertEquals(listOf(kael.id), composition.found(id, "kael hermandad").map { it.ref.id })
            assertEquals(emptyList(), composition.found(id, "elira gremio"))

            val disambiguate = OrganizationChanges(disambiguator = Change.Set("de Ventormenta"))
            composition.inCampaign(id) { it.organizations.update(gremio.id, disambiguate) }
            assertEquals(listOf(elira.id), composition.found(id, "elira ventormenta").map { it.ref.id })

            // Updating the PC itself keeps what its organizations contribute.
            composition.inCampaign(id) { it.playerCharacters.update(kael.id, PcChanges(player = Change.Set("Marta"))) }
            assertEquals(listOf(kael.id), composition.found(id, "kael ventormenta").map { it.ref.id })

            composition.inCampaign(id) { it.links.removeMember(gremio.id, elira.id) }
            assertEquals(emptyList(), composition.found(id, "elira ventormenta"))
            assertEquals(listOf(elira.id), composition.found(id, "elira").map { it.ref.id })
        }
    }

    private fun Composition.found(
        campaign: CampaignId,
        query: String,
    ) = inCampaign(campaign) { it.search.entities(query) }

    @Test
    fun `renaming or moving a location updates the search documents of its NPCs in the same transaction`() {
        Composition(Files.createTempDirectory("suite-composition-reindex-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val port = composition.inCampaign(id) { it.locations.create(NewLocation("Puerto Gris")) }.location
            val storm = composition.inCampaign(id) { it.locations.create(NewLocation("Ventormenta")) }.location
            val inn =
                composition.inCampaign(id) { it.locations.create(NewLocation("La Sirena Varada", parentId = port.id)) }
            val elira = composition.inCampaign(id) { it.npcs.createAtLocation(inn.location.id, NewNpc("Elira")) }

            val byPort = composition.found(id, "elira puerto").single()
            assertEquals(elira.id, byPort.ref.id)
            assertEquals("locations", byPort.matchedField)

            val rename = LocationChanges(name = Change.Set("Puerto Ceniza"))
            composition.inCampaign(id) { it.locations.update(port.id, rename) }
            assertEquals(listOf(elira.id), composition.found(id, "elira ceniza").map { it.ref.id })
            assertEquals(emptyList(), composition.found(id, "elira gris"))

            val move = LocationChanges(parentId = Change.Set(storm.id))
            composition.inCampaign(id) { it.locations.update(inn.location.id, move) }
            assertEquals(listOf(elira.id), composition.found(id, "elira ventormenta").map { it.ref.id })
            assertEquals(emptyList(), composition.found(id, "elira ceniza"))

            composition.inCampaign(id) { it.links.removeFrequents(elira.id, inn.location.id) }
            assertEquals(emptyList(), composition.found(id, "elira ventormenta"))
            assertEquals(listOf(elira.id), composition.found(id, "elira").map { it.ref.id })
        }
    }

    @Test
    fun `updating an NPC keeps what its locations contribute to its search document`() {
        Composition(Files.createTempDirectory("suite-composition-npc-update-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val port = composition.inCampaign(id) { it.locations.create(NewLocation("Puerto Gris")) }.location
            val elira = composition.inCampaign(id) { it.npcs.createAtLocation(port.id, NewNpc("Elira")) }
            val changes = NpcChanges(description = Change.Set("Una marinera"))
            composition.inCampaign(id) { it.npcs.update(elira.id, changes) }
            assertEquals(listOf(elira.id), composition.found(id, "elira puerto").map { it.ref.id })
        }
    }

    @Test
    fun `a block is indexed with its source, weak in search, and follows a rename without outdating its copies`() {
        Composition(Files.createTempDirectory("suite-composition-block-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val gremio = composition.inCampaign(id) { it.organizations.create(NewOrganization("Gremio")) }
            val elira = composition.inCampaign(id) { it.npcs.create(NewNpc("Elira")) }
            val kael = composition.inCampaign(id) { it.playerCharacters.create(NewPc("Kael")) }
            val text = "Se saludan con tres golpes, como ${MentionTokens.render("Elira", elira.id)}"
            composition.inCampaign(id) { it.knowledge.saveBlock(gremio.id, text) }
            composition.inCampaign(id) { it.knowledge.copyToPcs(gremio.id, listOf(kael.id)) }

            val found = composition.found(id, "golpes").single()
            assertEquals(gremio.id, found.ref.id)
            assertEquals("commonKnowledge", found.matchedField)

            composition.inCampaign(id) { it.npcs.update(elira.id, NpcChanges(name = Change.Set("Elira Mar"))) }
            val block = composition.inCampaign(id) { it.knowledge.getBlock(gremio.id) }
            assertEquals("Se saludan con tres golpes, como ${MentionTokens.render("Elira Mar", elira.id)}", block.text)
            assertEquals(listOf(CopyState.UP_TO_DATE), block.assignees.map { it.state })

            val describe = OrganizationChanges(description = Change.Set("Mercaderes"))
            composition.inCampaign(id) { it.organizations.update(gremio.id, describe) }
            assertEquals(listOf(gremio.id), composition.found(id, "golpes").map { it.ref.id })

            composition.inCampaign(id) { it.organizations.delete(gremio.id) }
            assertEquals(emptyList(), composition.found(id, "golpes"))
            val copy = composition.inCampaign(id) { it.knowledge.pcCommonKnowledge(kael.id) }.copies.single()
            assertEquals("Gremio", copy.source.name)
            assertEquals(false, copy.source.exists)
        }
    }

    @Test
    fun `free relations are found as relations, never as the entities at their ends, and follow their edits`() {
        Composition(Files.createTempDirectory("suite-composition-relations-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val npc = composition.inCampaign(id) { it.npcs.create(NewNpc("Elira")) }.id
            val pc = composition.inCampaign(id) { it.playerCharacters.create(NewPc("Kael")) }.id
            val location = composition.inCampaign(id) { it.locations.create(NewLocation("Puerto Gris")) }.location.id
            val organization = composition.inCampaign(id) { it.organizations.create(NewOrganization("Gremio")) }.id
            val info = composition.inCampaign(id) { it.information.create(NewInfoItem("Valther vende mapas")) }.item.id
            val role = composition.inCampaign(id) { it.characterClasses.create("Pícaro") }.id
            // Each relation goes from one type to the next, so every type is an end of one at least.
            val chain = listOf(npc, pc, location, organization, info, role)
            val words = listOf("alfa", "beta", "gamma", "delta", "epsilon")
            val keys =
                chain.zipWithNext().zip(words).map { (ends, word) ->
                    val data = NewFreeRelation(ends.first, ends.second, "$word de", inverseLabel = "${word}ado por")
                    composition
                        .inCampaign(id) { it.freeRelations.create(data) }
                        .relation.id
                        .toString()
                }

            // The entities are not found by the labels of their relations (spec 010 FR-011); the relations are.
            words.forEachIndexed { i, word ->
                assertEquals(emptyList(), composition.found(id, word))
                assertEquals(listOf(keys[i]), composition.relations(id, word).map { it.key })
            }
            assertEquals(listOf(keys[0]), composition.relations(id, "elira alfa").map { it.key })
            assertEquals(listOf(keys[0]), composition.relations(id, "kael alfa").map { it.key })

            // Updating an entity changes nothing about its relations.
            composition.inCampaign(id) { it.npcs.update(npc, NpcChanges(description = Change.Set("Una marinera"))) }
            assertEquals(listOf(keys[0]), composition.relations(id, "alfa").map { it.key })

            val first =
                composition
                    .inCampaign(
                        id,
                    ) { it.freeRelations.rows() }
                    .single { it.relation?.label == "alfa de" }
            composition.inCampaign(id) { it.freeRelations.delete(first.relation!!.id) }
            assertEquals(emptyList(), composition.relations(id, "alfa"))
        }
    }

    @Test
    fun `an inversion changes the reading that matches`() {
        Composition(Files.createTempDirectory("suite-composition-inversion-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val elira = composition.inCampaign(id) { it.npcs.create(NewNpc("Elira")) }.id
            val varo = composition.inCampaign(id) { it.npcs.create(NewNpc("Varo")) }.id
            val data = NewFreeRelation(elira, varo, "hermana de", inverseLabel = "hermano de")
            val relation = composition.inCampaign(id) { it.freeRelations.create(data) }.relation
            assertEquals(false, composition.relations(id, "hermana").single().fromTarget)
            assertEquals(true, composition.relations(id, "hermano").single().fromTarget)

            composition.inCampaign(id) { it.freeRelations.update(relation.id, FreeRelationPatch(invert = true)) }
            assertEquals(true, composition.relations(id, "hermana").single().fromTarget)
            assertEquals(false, composition.relations(id, "hermano").single().fromTarget)
        }
    }

    @Test
    fun `the typed links of each family, renames and deletions update the relation index in the same transaction`() {
        Composition(Files.createTempDirectory("suite-composition-typed-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val npc = composition.inCampaign(id) { it.npcs.create(NewNpc("Elira")) }.id
            val pc = composition.inCampaign(id) { it.playerCharacters.create(NewPc("Kael")) }.id
            val port = composition.inCampaign(id) { it.locations.create(NewLocation("Puerto Gris")) }.location.id
            val guild = composition.inCampaign(id) { it.organizations.create(NewOrganization("Gremio")) }.id
            val rogue = composition.inCampaign(id) { it.characterClasses.create("Pícaro") }.id

            fun count(query: String) = composition.relations(id, query).size

            composition.inCampaign(id) { it.links.addMember(guild, npc) }
            assertEquals(1, count("miembro gremio"))
            composition.inCampaign(id) { it.links.removeMember(guild, npc) }
            assertEquals(0, count("miembro"))

            composition.inCampaign(id) { it.links.addFrequents(npc, port) }
            assertEquals(1, count("frecuenta puerto"))
            composition.inCampaign(id) { it.links.removeFrequents(npc, port) }
            assertEquals(0, count("frecuenta"))

            composition.inCampaign(id) { it.links.addPcFrequents(pc, port) }
            assertEquals(1, count("conoce puerto"))
            composition.inCampaign(id) { it.links.removePcFrequents(pc, port) }
            assertEquals(0, count("conoce"))

            composition.inCampaign(id) { it.links.addOperatesIn(guild, port) }
            assertEquals(1, count("opera puerto"))
            composition.inCampaign(id) { it.links.removeOperatesIn(guild, port) }
            assertEquals(0, count("opera"))

            composition.inCampaign(id) { it.links.setAttitude(npc, pc, AttitudeValue.TRUSTS, null) }
            assertEquals(1, count("actitud kael"))
            composition.inCampaign(id) { it.links.removeAttitude(npc, pc) }
            assertEquals(0, count("actitud"))

            composition.inCampaign(id) { it.links.setClass(EntityRef(EntityType.NPC, npc), rogue) }
            assertEquals(1, count("rol pícaro"))
            composition.inCampaign(id) { it.links.unsetClass(EntityRef(EntityType.NPC, npc), rogue) }
            assertEquals(0, count("rol"))

            // A rename and a new disambiguator change the names the documents carry; a deletion removes them.
            composition.inCampaign(id) { it.links.addMember(guild, npc) }
            composition.inCampaign(id) { it.npcs.update(npc, NpcChanges(name = Change.Set("Elira Mar"))) }
            assertEquals(1, count("miembro mar"))
            assertEquals(0, count("miembro posadera"))
            composition.inCampaign(id) { it.npcs.update(npc, NpcChanges(disambiguator = Change.Set("la Posadera"))) }
            assertEquals(1, count("miembro posadera"))
            composition.inCampaign(
                id,
            ) { it.organizations.update(guild, OrganizationChanges(name = Change.Set("Liga"))) }
            assertEquals(1, count("miembro liga"))
            composition.inCampaign(id) { it.npcs.delete(npc) }
            assertEquals(0, count("miembro"))
        }
    }

    @Test
    fun `moving a location or deleting its parent updates the relations dentro de`() {
        Composition(Files.createTempDirectory("suite-composition-inside-test")).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val port = composition.inCampaign(id) { it.locations.create(NewLocation("Puerto Gris")) }.location.id
            val storm = composition.inCampaign(id) { it.locations.create(NewLocation("Ventormenta")) }.location.id
            val inn = composition.inCampaign(id) { it.locations.create(NewLocation("La Sirena", parentId = port)) }

            fun count(query: String) = composition.relations(id, query).size
            assertEquals(1, count("dentro sirena puerto"))

            composition.inCampaign(
                id,
            ) { it.locations.update(port, LocationChanges(name = Change.Set("Puerto Ceniza"))) }
            assertEquals(1, count("dentro sirena ceniza"))
            assertEquals(0, count("dentro sirena gris"))

            val move = LocationChanges(parentId = Change.Set(storm))
            composition.inCampaign(id) { it.locations.update(inn.location.id, move) }
            assertEquals(1, count("dentro sirena ventormenta"))
            assertEquals(0, count("dentro sirena ceniza"))

            composition.inCampaign(id) { it.locations.delete(storm, ContainedMode.MOVE_UP) }
            assertEquals(0, count("dentro"))
        }
    }

    private fun oldCampaign(dataDir: Path): Pair<CampaignId, Path> =
        Composition(dataDir).use { composition ->
            val id = composition.campaigns.create("La Costa Rota", null).id
            val npc = composition.inCampaign(id) { it.npcs.create(NewNpc("Elira")) }.id
            val pc = composition.inCampaign(id) { it.playerCharacters.create(NewPc("Kael")) }.id
            val guild = composition.inCampaign(id) { it.organizations.create(NewOrganization("Gremio")) }.id
            composition.inCampaign(id) { it.freeRelations.create(NewFreeRelation(npc, pc, "hermana de")) }
            composition.inCampaign(id) { it.links.addMember(guild, npc) }
            id to dataDir.resolve("campaigns").resolve(id.toString()).resolve("campaign.db")
        }

    /**
     * What a campaign of 7.sqm looks like: user_version 8, no relation tables and (spec 012, 9.sqm) no images and no
     * portrait columns, (spec 014, 10.sqm) no concepts, class description or specialization index, and (spec 016,
     * 11.sqm) no objects, link quantity or unit and unique pairs of "Tiene" and "Está en", so that opening it runs
     * 8.sqm, 9.sqm, 10.sqm and 11.sqm again.
     */
    private fun makeLikeSpec009(file: Path) =
        sql(
            file,
            "PRAGMA user_version = 8",
            "DROP TABLE relation_search",
            "DROP TABLE relation_document",
            "DROP TABLE image",
            "DROP INDEX npc_portrait_image_id",
            "DROP INDEX player_character_portrait_image_id",
            "ALTER TABLE npc DROP COLUMN portrait_image_id",
            "ALTER TABLE player_character DROP COLUMN portrait_image_id",
            "DROP TABLE world_concept_type",
            "DROP TABLE world_concept",
            "DROP INDEX link_specializes_unique",
            "ALTER TABLE character_class DROP COLUMN description",
            "DROP TABLE item_type",
            "DROP TABLE item",
            "DROP INDEX link_holds_unique",
            "DROP INDEX link_located_in_unique",
            "ALTER TABLE link DROP COLUMN quantity",
            "ALTER TABLE link DROP COLUMN unit",
        )

    @Test
    fun `a campaign migrated from before the relation index finds its relations, and the rebuild runs once`() {
        val dataDir = Files.createTempDirectory("suite-composition-migrated-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            makeLikeSpec009(file)

            Composition(dataDir).use { composition ->
                assertEquals(1, composition.relations(campaign, "hermana").size)
                assertEquals(1, composition.relations(campaign, "miembro").size)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a campaign migrated by opening or reading it, then another one used, still finds its relations`() {
        val dataDir = Files.createTempDirectory("suite-composition-switch-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            makeLikeSpec009(file)

            Composition(dataDir).use { composition ->
                val other = composition.campaigns.create("Otra", null).id
                composition.campaigns.open(campaign)
                composition.campaigns.get(campaign)
                composition.inCampaign(other) { it.npcs.create(NewNpc("Ajeno")) }
                assertEquals(1, composition.relations(campaign, "hermana").size)
                assertEquals(1, composition.relations(campaign, "miembro").size)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `reading the contents of a campaign counts every type and does not check its relation index`() {
        val dataDir = Files.createTempDirectory("suite-composition-contents-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            // The index is empty and cannot be written: checking it would fail.
            sql(file, "DELETE FROM relation_document", "DROP TABLE relation_search")

            Composition(dataDir).use { composition ->
                val counts = composition.campaigns.get(campaign).contents
                assertEquals(EntityType.entries, counts.keys.toList())
                assertEquals(3, counts.values.sum())
                assertFailsWith<Exception> { composition.relations(campaign, "hermana") }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a rebuild that fails runs again on the next use`() {
        val dataDir = Files.createTempDirectory("suite-composition-retry-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            // The index table is missing, so the rebuild fails when it writes: nothing may be remembered.
            sql(file, "DELETE FROM relation_document", "DROP TABLE relation_search")

            Composition(dataDir).use { composition ->
                assertFailsWith<Exception> { composition.relations(campaign, "hermana") }
                sql(
                    file,
                    "CREATE VIRTUAL TABLE relation_search USING fts5(source_reading, target_reading, " +
                        "source_name, target_name, tokenize = 'unicode61 remove_diacritics 2')",
                )
                assertEquals(1, composition.relations(campaign, "hermana").size)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `the rebuild of a spec 009 campaign drops the old relations field from the entities`() {
        val dataDir = Files.createTempDirectory("suite-composition-oldfield-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            makeLikeSpec009(file)
            sql(
                file,
                "INSERT INTO search_entry(entity_type, entity_id, field, text) " +
                    "SELECT entity_type, entity_id, 'relations', 'hermana de' FROM search_entry " +
                    "WHERE field = 'name' AND text = 'Elira'",
            )

            Composition(dataDir).use { composition ->
                assertEquals(1, composition.relations(campaign, "hermana").size)
                val entities = composition.inCampaign(campaign) { it.search("hermana", relations = false) }
                assertEquals(emptyList(), entities)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a rolled back campaign transaction keeps the rebuilt relation index`() {
        val dataDir = Files.createTempDirectory("suite-composition-rollback-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            makeLikeSpec009(file)

            Composition(dataDir).use { composition ->
                assertFailsWith<IllegalStateException> {
                    composition.inCampaignTransaction(campaign) { error("rolled back") }
                }
                assertEquals(1, composition.relations(campaign, "hermana").size)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `an empty campaign and a built index are not rebuilt`() {
        val dataDir = Files.createTempDirectory("suite-composition-norebuild-test")
        try {
            val (campaign, file) = oldCampaign(dataDir)
            val empty =
                Composition(dataDir).use { composition ->
                    val id = composition.campaigns.create("Vacia", null).id
                    assertEquals(0, composition.relations(id, "hermana").size)
                    id
                }
            // One relation of the built index is lost: an index with documents is trusted and not rebuilt.
            sql(
                file,
                "DELETE FROM relation_search WHERE rowid = (SELECT MIN(id) FROM relation_document)",
                "DELETE FROM relation_document WHERE id = (SELECT MIN(id) FROM relation_document)",
            )
            Composition(dataDir).use { composition ->
                val found =
                    composition.relations(campaign, "hermana").size + composition.relations(campaign, "miembro").size
                assertEquals(1, found)
                assertEquals(0, composition.relations(empty, "hermana").size)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun sql(
        file: Path,
        vararg statements: String,
    ) = DriverManager.getConnection("jdbc:sqlite:$file").use { connection ->
        connection.createStatement().use { statement -> statements.forEach { statement.execute(it) } }
    }

    private fun Composition.relations(
        campaign: CampaignId,
        query: String,
    ) = inCampaign(campaign) { it.search(query, entities = false) }.filterIsInstance<RelationResult>()
}
