// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.knowledge.domain.CopyState
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import io.github.ertyio.suiterol.features.locations.application.LocationChanges
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.organizations.application.OrganizationChanges
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.features.playercharacters.application.PcChanges
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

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
            composition.withDescribers(campaign.id) { describers ->
                assertEquals(EntityType.entries.toSet(), describers.keys)
                assertEquals("Puerto Gris", describers.getValue(EntityType.LOCATION).summary(location.id)?.name)
                assertEquals("Elira", describers.getValue(EntityType.NPC).summary(npc.id)?.name)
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

            composition.withDescribers(campaign.id) { describers ->
                val document = describers.getValue(EntityType.NPC).searchDocument(elira.id)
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
    fun `a document of each type carries the labels of its free relations, as read from it, on both ends`() {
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
            chain.zipWithNext().zip(words).forEach { (ends, word) ->
                val data = NewFreeRelation(ends.first, ends.second, "$word de", inverseLabel = "${word}ado por")
                composition.inCampaign(id) { it.freeRelations.create(data) }
            }

            val found = words.map { composition.found(id, it).map { hit -> hit.ref.id }.toSet() }
            assertEquals(setOf(npc, pc), found[0])
            assertEquals(setOf(pc, location), found[1])
            assertEquals(setOf(location, organization), found[2])
            assertEquals(setOf(organization, info), found[3])
            assertEquals(setOf(info, role), found[4])
            assertEquals("relations", composition.found(id, "alfa").first { it.ref.id == npc }.matchedField)

            // Updating an entity keeps what its relations contribute to its document.
            composition.inCampaign(id) { it.npcs.update(npc, NpcChanges(description = Change.Set("Una marinera"))) }
            assertEquals(setOf(npc, pc), composition.found(id, "alfa").map { it.ref.id }.toSet())

            val first = composition.inCampaign(id) { it.freeRelations.list() }.single { it.relation.label == "alfa de" }
            composition.inCampaign(id) { it.freeRelations.delete(first.relation.id) }
            assertEquals(emptyList(), composition.found(id, "alfa"))
        }
    }
}
