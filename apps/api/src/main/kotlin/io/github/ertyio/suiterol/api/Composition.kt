// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.IndexDatabase
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignCatalog
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.adapters.persistencesqlite.locations.SqliteLocationRepository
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
import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.locations.application.CreateLocation
import io.github.ertyio.suiterol.features.locations.application.DescendantsOf
import io.github.ertyio.suiterol.features.locations.application.GetLocation
import io.github.ertyio.suiterol.features.locations.application.LocationDescriber
import io.github.ertyio.suiterol.features.locations.application.LocationSearchIndexer
import io.github.ertyio.suiterol.features.locations.application.LocationTree
import io.github.ertyio.suiterol.features.locations.application.LocationUseCases
import io.github.ertyio.suiterol.features.locations.application.SuggestLocationTypes
import io.github.ertyio.suiterol.features.locations.application.UpdateLocation
import io.github.ertyio.suiterol.features.search.application.IndexDocument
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
    private val clock: Clock = Clock.System,
) : CampaignGateway,
    AutoCloseable {
    private val indexDriver = IndexDatabase.open(dataDir)
    private val databases = CampaignDatabases(dataDir)
    private val catalog = SqliteCampaignCatalog(indexDriver)
    private val storage = SqliteCampaignStorage(databases)

    // Counts of the entities of a campaign; the NPC count is added by the NPC task (T08).
    private val contents =
        object : CampaignContents {
            override fun counts(id: CampaignId): Map<EntityType, Int> =
                databases.withCampaign(id) { connection ->
                    mapOf(EntityType.LOCATION to SqliteLocationRepository(connection.database).count())
                }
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
            val transactions = SqliteTransactionRunner(connection.database)
            val locationRepository = SqliteLocationRepository(connection.database)
            val locationIndexer = LocationSearchIndexer(IndexDocument(searchStore)::invoke)
            block(
                object : CampaignServices {
                    override val search = SearchEntities(searchStore)
                    override val locations =
                        LocationUseCases(
                            create = CreateLocation(locationRepository, locationIndexer, transactions, clock),
                            get = GetLocation(locationRepository),
                            tree = LocationTree(locationRepository),
                            update = UpdateLocation(locationRepository, locationIndexer, transactions, clock),
                            typeSuggestions = SuggestLocationTypes(locationRepository),
                            descendantsOf = DescendantsOf(locationRepository),
                        )
                },
            )
        }
    }

    /**
     * The describer registry of the campaign (ADR-0009): one [EntityDescriber] per entity type, bound to the
     * open database. The NPC describer is added by the NPC task (T08); `links` reads it from T09.
     */
    internal fun <T> withDescribers(
        campaignId: CampaignId,
        block: (Map<EntityType, EntityDescriber>) -> T,
    ): T =
        databases.withCampaign(campaignId) { connection ->
            val locationRepository = SqliteLocationRepository(connection.database)
            val describers: List<EntityDescriber> = listOf(LocationDescriber(locationRepository))
            block(describers.associateBy { it.type })
        }

    override fun close() {
        databases.close()
        indexDriver.close()
    }
}
