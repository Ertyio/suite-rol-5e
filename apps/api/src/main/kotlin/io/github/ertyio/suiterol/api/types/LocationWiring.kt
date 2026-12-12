// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.persistencesqlite.locations.SqliteLocationRepository
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.features.links.domain.ParentLink
import io.github.ertyio.suiterol.features.locations.application.AllLocations
import io.github.ertyio.suiterol.features.locations.application.CreateLocation
import io.github.ertyio.suiterol.features.locations.application.DeleteLocation
import io.github.ertyio.suiterol.features.locations.application.DescendantsOf
import io.github.ertyio.suiterol.features.locations.application.EntityRenamed
import io.github.ertyio.suiterol.features.locations.application.GetLocation
import io.github.ertyio.suiterol.features.locations.application.LocationCommonKnowledge
import io.github.ertyio.suiterol.features.locations.application.LocationDeletionImpact
import io.github.ertyio.suiterol.features.locations.application.LocationDeletionLinks
import io.github.ertyio.suiterol.features.locations.application.LocationDocumentRemover
import io.github.ertyio.suiterol.features.locations.application.LocationKnowledge
import io.github.ertyio.suiterol.features.locations.application.LocationLinkTies
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import io.github.ertyio.suiterol.features.locations.application.LocationRenamedOrMoved
import io.github.ertyio.suiterol.features.locations.application.LocationRepository
import io.github.ertyio.suiterol.features.locations.application.LocationSearchIndexer
import io.github.ertyio.suiterol.features.locations.application.LocationTree
import io.github.ertyio.suiterol.features.locations.application.LocationType
import io.github.ertyio.suiterol.features.locations.application.LocationUseCases
import io.github.ertyio.suiterol.features.locations.application.RewriteLocationText
import io.github.ertyio.suiterol.features.locations.application.SuggestLocationTypes
import io.github.ertyio.suiterol.features.locations.application.TextMentions
import io.github.ertyio.suiterol.features.locations.application.UpdateLocation
import io.github.ertyio.suiterol.features.locations.domain.Location
import io.github.ertyio.suiterol.features.locations.domain.LocationRef
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.links.application.LocationTree as LinkedLocationTree

/** The locations. */
internal object LocationWiring : EntityTypeWiring<LocationUseCases> {
    override val type: EntityType = EntityType.LOCATION

    override fun wire(context: CampaignContext): WiredEntityType<LocationUseCases> {
        val repository = SqliteLocationRepository(context.connection.database)
        val block = LocationBlock(context.blocks)
        val useCases = useCases(context, repository, block)
        return WiredEntityType(LocationType(repository, block) { useCases.rewriteText }, useCases)
    }

    override fun detached(plainText: MarkdownPlainText): EntityTypeDefinition =
        LocationType(unavailable(), unavailable()) { noUseCase() }

    private fun useCases(
        context: CampaignContext,
        repository: LocationRepository,
        block: LocationCommonKnowledge,
    ): LocationUseCases {
        val transactions = context.transactions
        val clock = context.clock
        val locations = OwnedEntities(type, context)
        val indexer = LocationSearchIndexer(context::index)
        val reindexCharacters = LocationRenamedOrMoved { reindexCharacters(context, it) }
        val mentions = TextMentions(locations::syncMentions)
        val links = LocationLinks(locations)
        val knowledge = LocationCopies(context.sourceKnowledge)
        return LocationUseCases(
            create =
                CreateLocation(
                    repository,
                    indexer,
                    block,
                    mentions,
                    transactions,
                    clock,
                    LocationRenamedOrMoved(context::reindexRelations),
                ),
            get = GetLocation(repository),
            tree = LocationTree(repository),
            update =
                UpdateLocation(
                    repository,
                    indexer,
                    block,
                    mentions,
                    EntityRenamed(locations::renamed),
                    transactions,
                    clock,
                    reindexCharacters,
                ),
            typeSuggestions = SuggestLocationTypes(repository),
            descendantsOf = DescendantsOf(repository),
            rewriteText = RewriteLocationText(repository, indexer, block, transactions),
            delete =
                DeleteLocation(
                    repository,
                    links,
                    knowledge,
                    LocationDocumentRemover(locations::removeDocument),
                    reindexCharacters,
                    transactions,
                ),
            deletionImpact = LocationDeletionImpact(repository, links, knowledge),
            all = AllLocations(repository),
        )
    }

    /** The search documents of the NPCs and PCs of a location hold its path, and its relations its name. */
    private fun reindexCharacters(
        context: CampaignContext,
        locationId: Uuid,
    ) {
        context.links
            .npcsOfLocation(locationId, includeContained = true)
            .map { it.npc.ref }
            .distinct()
            .forEach(context::reindex)
        context.links
            .pcsOfLocation(locationId)
            .map { it.ref }
            .forEach(context::reindex)
        context.reindexRelations(locationId)
    }
}

private class LocationBlock(
    private val blocks: BlockSearchText,
) : LocationCommonKnowledge {
    override fun text(id: Uuid): String? = blocks.text(id)

    override fun emphasis(id: Uuid): String? = blocks.emphasis(id)
}

private class LocationCopies(
    private val knowledge: SourceKnowledge,
) : LocationKnowledge {
    override fun copiesKept(id: Uuid): Int = knowledge.copiesKept(id)

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) = knowledge.sourceRemoved(id, lastName)
}

private class LocationLinks(
    private val locations: OwnedEntities,
) : LocationDeletionLinks {
    override fun ties(entityId: Uuid) =
        locations.linkImpact(entityId).run {
            LocationLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn, locatedIn)
        }

    override fun removeAll(entityId: Uuid) = locations.removeLinks(entityId)
}

/** The `links` view of the location hierarchy, over the locations use cases (ADR-0002: no feature imports another). */
internal class LocationHierarchy(
    private val locationsProvider: () -> LocationUseCases,
) : LinkedLocationTree {
    private val locations get() = locationsProvider()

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

    override fun parentLinks(): List<ParentLink> {
        val all = locations.all()
        val byId = all.associateBy { it.id }
        return all.mapNotNull { child ->
            val parent = child.parentId?.let(byId::get) ?: return@mapNotNull null
            ParentLink(child.toSummary(), parent.toSummary(), child.updatedAt)
        }
    }

    override fun children(locationId: Uuid): List<EntitySummary> =
        try {
            locations.get(locationId).children.map { it.toSummary() }
        } catch (_: LocationNotFound) {
            emptyList()
        }
}

private fun Location.toSummary() =
    EntitySummary(EntityRef(EntityType.LOCATION, id), name, disambiguator, updatedAt = updatedAt)

private fun LocationRef.toSummary() = EntitySummary(EntityRef(EntityType.LOCATION, id), name, disambiguator)
