// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.IndexDatabase
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignCatalog
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteLinkRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.locations.SqliteLocationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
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
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.application.AddFrequents
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.FrequentedLocations
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.links.application.LocationTree
import io.github.ertyio.suiterol.features.links.application.NpcsOfLocation
import io.github.ertyio.suiterol.features.links.application.RemoveFrequents
import io.github.ertyio.suiterol.features.locations.application.CreateLocation
import io.github.ertyio.suiterol.features.locations.application.DescendantsOf
import io.github.ertyio.suiterol.features.locations.application.GetLocation
import io.github.ertyio.suiterol.features.locations.application.LocationDescriber
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import io.github.ertyio.suiterol.features.locations.application.LocationSearchIndexer
import io.github.ertyio.suiterol.features.locations.application.LocationUseCases
import io.github.ertyio.suiterol.features.locations.application.SuggestLocationTypes
import io.github.ertyio.suiterol.features.locations.application.UpdateLocation
import io.github.ertyio.suiterol.features.locations.domain.LocationRef
import io.github.ertyio.suiterol.features.npcs.application.CreateNpc
import io.github.ertyio.suiterol.features.npcs.application.CreateNpcAtLocation
import io.github.ertyio.suiterol.features.npcs.application.GetNpc
import io.github.ertyio.suiterol.features.npcs.application.ListNpcs
import io.github.ertyio.suiterol.features.npcs.application.NpcDescriber
import io.github.ertyio.suiterol.features.npcs.application.NpcLocationLinker
import io.github.ertyio.suiterol.features.npcs.application.NpcSearchIndexer
import io.github.ertyio.suiterol.features.npcs.application.NpcUseCases
import io.github.ertyio.suiterol.features.npcs.application.SuggestNpcRoles
import io.github.ertyio.suiterol.features.npcs.application.UpdateNpc
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.rest.CampaignGateway
import io.github.ertyio.suiterol.rest.CampaignServices
import io.github.ertyio.suiterol.rest.CampaignUseCases
import java.nio.file.Path
import kotlin.time.Clock
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.locations.application.LocationTree as LocationTreeUseCase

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

    // Counts of the entities of a campaign (FR-006).
    private val contents =
        object : CampaignContents {
            override fun counts(id: CampaignId): Map<EntityType, Int> =
                databases.withCampaign(id) { connection ->
                    mapOf(
                        EntityType.NPC to SqliteNpcRepository(connection.database).count(),
                        EntityType.LOCATION to SqliteLocationRepository(connection.database).count(),
                    )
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
            val npcRepository = SqliteNpcRepository(connection.database)
            val npcIndexer = NpcSearchIndexer(IndexDocument(searchStore)::invoke)
            val locations =
                LocationUseCases(
                    create = CreateLocation(locationRepository, locationIndexer, transactions, clock),
                    get = GetLocation(locationRepository),
                    tree = LocationTreeUseCase(locationRepository),
                    update = UpdateLocation(locationRepository, locationIndexer, transactions, clock),
                    typeSuggestions = SuggestLocationTypes(locationRepository),
                    descendantsOf = DescendantsOf(locationRepository),
                )
            val describers = describersOf(npcRepository, locationRepository)
            val linkRepository = SqliteLinkRepository(connection.database)
            val directory = EntityDirectory { ref -> describers[ref.type]?.summary(ref.id) }
            val addFrequents = AddFrequents(linkRepository, directory, transactions, clock)
            val locationTree = LocationHierarchy(locations)
            val createNpc = CreateNpc(npcRepository, npcIndexer, transactions, clock)
            block(
                object : CampaignServices {
                    override val search = SearchEntities(searchStore)
                    override val locations = locations
                    override val npcs =
                        NpcUseCases(
                            create = createNpc,
                            get = GetNpc(npcRepository),
                            list = ListNpcs(npcRepository),
                            update = UpdateNpc(npcRepository, npcIndexer, transactions, clock),
                            roleSuggestions = SuggestNpcRoles(npcRepository),
                            createAtLocation =
                                CreateNpcAtLocation(
                                    createNpc,
                                    NpcLocationLinker { npcId, locationId -> addFrequents(npcId, locationId) },
                                    transactions,
                                ),
                        )
                    override val links =
                        LinkUseCases(
                            addFrequents = addFrequents,
                            removeFrequents = RemoveFrequents(linkRepository, transactions),
                            frequentedLocations = FrequentedLocations(linkRepository, directory, locationTree),
                            npcsOfLocation = NpcsOfLocation(linkRepository, directory, locationTree),
                        )
                },
            )
        }
    }

    /**
     * The describer registry of the campaign (ADR-0009): one [EntityDescriber] per entity type, bound to the
     * open database; `links` reads it from T09.
     */
    internal fun <T> withDescribers(
        campaignId: CampaignId,
        block: (Map<EntityType, EntityDescriber>) -> T,
    ): T =
        databases.withCampaign(campaignId) { connection ->
            val locationRepository = SqliteLocationRepository(connection.database)
            val npcRepository = SqliteNpcRepository(connection.database)
            block(describersOf(npcRepository, locationRepository))
        }

    private fun describersOf(
        npcRepository: SqliteNpcRepository,
        locationRepository: SqliteLocationRepository,
    ): Map<EntityType, EntityDescriber> =
        listOf<EntityDescriber>(NpcDescriber(npcRepository), LocationDescriber(locationRepository))
            .associateBy { it.type }

    override fun close() {
        databases.close()
        indexDriver.close()
    }
}

/** The `links` view of the location hierarchy, over the locations use cases (ADR-0002: no feature imports another). */
private class LocationHierarchy(
    private val locations: LocationUseCases,
) : LocationTree {
    override fun path(locationId: Uuid): List<EntitySummary> =
        try {
            locations.get(locationId).path.map { it.toSummary() }
        } catch (_: LocationNotFound) {
            emptyList()
        }

    override fun descendants(locationId: Uuid): List<EntitySummary> =
        try {
            locations.descendantsOf(locationId).map { it.toSummary() }
        } catch (_: LocationNotFound) {
            emptyList()
        }
}

private fun LocationRef.toSummary() = EntitySummary(EntityRef(EntityType.LOCATION, id), name, disambiguator)
