// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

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
                assertEquals(setOf(EntityType.NPC, EntityType.LOCATION), describers.keys)
                assertEquals("Puerto Gris", describers.getValue(EntityType.LOCATION).summary(location.id)?.name)
                assertEquals("Elira", describers.getValue(EntityType.NPC).summary(npc.id)?.name)
            }
            val foundLocation = composition.inCampaign(campaign.id) { it.search("puerto") }
            assertEquals(listOf(location.id), foundLocation.map { it.ref.id })
            val foundNpc = composition.inCampaign(campaign.id) { it.search("elira") }
            assertEquals(listOf(npc.id), foundNpc.map { it.ref.id })
            val contents = composition.campaigns.get(campaign.id).contents
            assertEquals(1, contents[EntityType.LOCATION])
            assertEquals(1, contents[EntityType.NPC])
        }
    }
}
