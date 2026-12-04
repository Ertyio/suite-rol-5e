// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompositionTest {
    @Test
    fun `registers the location describer, indexes writes and counts locations`() {
        Composition(Files.createTempDirectory("suite-composition-test")).use { composition ->
            val campaign = composition.campaigns.create("La Costa Rota", null)
            val location =
                composition.inCampaign(campaign.id) { it.locations.create(NewLocation("Puerto Gris")) }.location
            composition.withDescribers(campaign.id) { describers ->
                assertEquals(setOf(EntityType.LOCATION), describers.keys)
                assertEquals("Puerto Gris", describers.getValue(EntityType.LOCATION).summary(location.id)?.name)
            }
            val found = composition.inCampaign(campaign.id) { it.search("puerto") }
            assertEquals(listOf(location.id), found.map { it.ref.id })
            assertEquals(1, composition.campaigns.get(campaign.id).contents[EntityType.LOCATION])
            assertTrue(
                composition.campaigns
                    .get(campaign.id)
                    .contents
                    .containsKey(EntityType.LOCATION),
            )
        }
    }
}
