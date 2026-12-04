// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.IndexDatabase
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignCatalog
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.SqliteSearchIndexStore
import io.github.ertyio.suiterol.core.campaign.application.CampaignContents
import io.github.ertyio.suiterol.core.campaign.application.CampaignNotFound
import io.github.ertyio.suiterol.core.campaign.application.CreateCampaign
import io.github.ertyio.suiterol.core.campaign.application.DeleteCampaign
import io.github.ertyio.suiterol.core.campaign.application.GetCampaign
import io.github.ertyio.suiterol.core.campaign.application.ListCampaigns
import io.github.ertyio.suiterol.core.campaign.application.OpenCampaign
import io.github.ertyio.suiterol.core.campaign.application.UpdateCampaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.rest.CampaignGateway
import io.github.ertyio.suiterol.rest.CampaignServices
import io.github.ertyio.suiterol.rest.CampaignUseCases
import java.nio.file.Path
import kotlin.time.Clock

/**
 * The wiring of the application (plan 004 section 2.5): opens `index.db` and the campaign databases
 * under [dataDir], builds the use cases and implements [CampaignGateway]. No DI library.
 */
class Composition(
    dataDir: Path,
    clock: Clock = Clock.System,
) : CampaignGateway,
    AutoCloseable {
    private val indexDriver = IndexDatabase.open(dataDir)
    private val databases = CampaignDatabases(dataDir)
    private val catalog = SqliteCampaignCatalog(indexDriver)
    private val storage = SqliteCampaignStorage(databases)

    // Counts stay empty until the NPC and location tasks add their repositories (T07, T08).
    private val contents =
        object : CampaignContents {
            override fun counts(id: CampaignId): Map<EntityType, Int> = emptyMap()
        }

    override val campaigns =
        CampaignUseCases(
            create = CreateCampaign(catalog, storage, clock),
            list = ListCampaigns(catalog),
            get = GetCampaign(catalog, contents),
            open = OpenCampaign(catalog, storage, clock),
            update = UpdateCampaign(catalog),
            delete = DeleteCampaign(catalog, storage),
        )

    override fun <T> inCampaign(
        campaignId: CampaignId,
        block: (CampaignServices) -> T,
    ): T {
        catalog.find(campaignId) ?: throw CampaignNotFound(campaignId)
        return databases.withCampaign(campaignId) { connection ->
            val searchStore = SqliteSearchIndexStore(connection.database, connection.driver)
            block(
                object : CampaignServices {
                    override val search = SearchEntities(searchStore)
                },
            )
        }
    }

    override fun close() {
        databases.close()
        indexDriver.close()
    }
}
