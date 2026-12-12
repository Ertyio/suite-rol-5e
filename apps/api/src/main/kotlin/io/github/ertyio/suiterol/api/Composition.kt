// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.adapters.files.CampaignImageFiles
import io.github.ertyio.suiterol.adapters.files.ZipPackageArchives
import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignConnection
import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.IndexDatabase
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignCatalog
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.adapters.persistencesqlite.images.SqliteImageRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.knowledge.SqliteKnowledgeRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteFreeRelationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteLinkRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters.SqlitePcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.SqliteRelationIndexStore
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.SqliteSearchIndexStore
import io.github.ertyio.suiterol.api.types.BlockSearchText
import io.github.ertyio.suiterol.api.types.CampaignContext
import io.github.ertyio.suiterol.api.types.CharacterClassWiring
import io.github.ertyio.suiterol.api.types.ENTITY_TYPES
import io.github.ertyio.suiterol.api.types.EntityTypeWiring
import io.github.ertyio.suiterol.api.types.InformationWiring
import io.github.ertyio.suiterol.api.types.ItemWiring
import io.github.ertyio.suiterol.api.types.LocationHierarchy
import io.github.ertyio.suiterol.api.types.LocationWiring
import io.github.ertyio.suiterol.api.types.NpcWiring
import io.github.ertyio.suiterol.api.types.OrganizationWiring
import io.github.ertyio.suiterol.api.types.PcWiring
import io.github.ertyio.suiterol.api.types.SourceKnowledge
import io.github.ertyio.suiterol.api.types.WiredEntityTypes
import io.github.ertyio.suiterol.api.types.WorldConceptWiring
import io.github.ertyio.suiterol.api.types.detachedRegistry
import io.github.ertyio.suiterol.api.types.organizationDetails
import io.github.ertyio.suiterol.api.types.requireOneOfEachType
import io.github.ertyio.suiterol.core.campaign.application.CampaignContents
import io.github.ertyio.suiterol.core.campaign.application.CampaignNotFound
import io.github.ertyio.suiterol.core.campaign.application.CreateCampaign
import io.github.ertyio.suiterol.core.campaign.application.DeleteCampaign
import io.github.ertyio.suiterol.core.campaign.application.DiscardImportedCampaign
import io.github.ertyio.suiterol.core.campaign.application.GetCampaign
import io.github.ertyio.suiterol.core.campaign.application.ListCampaigns
import io.github.ertyio.suiterol.core.campaign.application.OpenCampaign
import io.github.ertyio.suiterol.core.campaign.application.PrepareImportedCampaign
import io.github.ertyio.suiterol.core.campaign.application.PublishImportedCampaign
import io.github.ertyio.suiterol.core.campaign.application.UpdateCampaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeRegistry
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassUseCases
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptUseCases
import io.github.ertyio.suiterol.features.images.application.DeleteImage
import io.github.ertyio.suiterol.features.images.application.ExportedImages
import io.github.ertyio.suiterol.features.images.application.ImageContent
import io.github.ertyio.suiterol.features.images.application.ImageExists
import io.github.ertyio.suiterol.features.images.application.ImageFiles
import io.github.ertyio.suiterol.features.images.application.ImageUseCases
import io.github.ertyio.suiterol.features.images.application.ImportImage
import io.github.ertyio.suiterol.features.images.application.ListImages
import io.github.ertyio.suiterol.features.images.application.RenameImage
import io.github.ertyio.suiterol.features.images.application.UploadImage
import io.github.ertyio.suiterol.features.information.application.InformationUseCases
import io.github.ertyio.suiterol.features.items.application.ItemUseCases
import io.github.ertyio.suiterol.features.knowledge.application.BlockStore
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgePorting
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeUseCases
import io.github.ertyio.suiterol.features.knowledge.application.PcKnowledgeSources
import io.github.ertyio.suiterol.features.knowledge.application.SourceReindex
import io.github.ertyio.suiterol.features.links.application.AboutSources
import io.github.ertyio.suiterol.features.links.application.AboutTargets
import io.github.ertyio.suiterol.features.links.application.AddAbout
import io.github.ertyio.suiterol.features.links.application.AddFrequents
import io.github.ertyio.suiterol.features.links.application.AddMember
import io.github.ertyio.suiterol.features.links.application.AddOperatesIn
import io.github.ertyio.suiterol.features.links.application.AddPcFrequents
import io.github.ertyio.suiterol.features.links.application.AddSpecialization
import io.github.ertyio.suiterol.features.links.application.AttitudesOfNpc
import io.github.ertyio.suiterol.features.links.application.AttitudesTowardsPc
import io.github.ertyio.suiterol.features.links.application.CategorySuggestions
import io.github.ertyio.suiterol.features.links.application.ClassHolders
import io.github.ertyio.suiterol.features.links.application.ClassLineage
import io.github.ertyio.suiterol.features.links.application.ClassNamesOfCharacters
import io.github.ertyio.suiterol.features.links.application.ClassesOf
import io.github.ertyio.suiterol.features.links.application.CountFreeRelations
import io.github.ertyio.suiterol.features.links.application.CreateFreeRelation
import io.github.ertyio.suiterol.features.links.application.DeleteFreeRelation
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.EntitySummaries
import io.github.ertyio.suiterol.features.links.application.FindEntity
import io.github.ertyio.suiterol.features.links.application.FreeRelationUseCases
import io.github.ertyio.suiterol.features.links.application.FrequentedLocations
import io.github.ertyio.suiterol.features.links.application.FrequentsChanged
import io.github.ertyio.suiterol.features.links.application.GetFreeRelation
import io.github.ertyio.suiterol.features.links.application.HighlightRelation
import io.github.ertyio.suiterol.features.links.application.HoldersOfItem
import io.github.ertyio.suiterol.features.links.application.InventoryOfNpc
import io.github.ertyio.suiterol.features.links.application.InventoryOfPc
import io.github.ertyio.suiterol.features.links.application.ItemsOfLocation
import io.github.ertyio.suiterol.features.links.application.KnowledgeSourcesOf
import io.github.ertyio.suiterol.features.links.application.LabelSuggestions
import io.github.ertyio.suiterol.features.links.application.LinkCounts
import io.github.ertyio.suiterol.features.links.application.LinkImpact
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.links.application.LinksPorting
import io.github.ertyio.suiterol.features.links.application.ListFreeRelations
import io.github.ertyio.suiterol.features.links.application.ListRelationRows
import io.github.ertyio.suiterol.features.links.application.LocationsOfItem
import io.github.ertyio.suiterol.features.links.application.LocationsOfOrganization
import io.github.ertyio.suiterol.features.links.application.MemberOrganizations
import io.github.ertyio.suiterol.features.links.application.MembersOfOrganization
import io.github.ertyio.suiterol.features.links.application.MembershipChanged
import io.github.ertyio.suiterol.features.links.application.MentionedIn
import io.github.ertyio.suiterol.features.links.application.MentionedTexts
import io.github.ertyio.suiterol.features.links.application.MentionsRenamed
import io.github.ertyio.suiterol.features.links.application.NpcsOfLocation
import io.github.ertyio.suiterol.features.links.application.OrganizationsOfLocation
import io.github.ertyio.suiterol.features.links.application.OrganizationsOfNpc
import io.github.ertyio.suiterol.features.links.application.OrganizationsOfPc
import io.github.ertyio.suiterol.features.links.application.PcFrequents
import io.github.ertyio.suiterol.features.links.application.PcsAtLocation
import io.github.ertyio.suiterol.features.links.application.PcsOfLocation
import io.github.ertyio.suiterol.features.links.application.RelationSearchDocuments
import io.github.ertyio.suiterol.features.links.application.RelationsByKey
import io.github.ertyio.suiterol.features.links.application.RelationsChanged
import io.github.ertyio.suiterol.features.links.application.RelationsRemoved
import io.github.ertyio.suiterol.features.links.application.RemoveAbout
import io.github.ertyio.suiterol.features.links.application.RemoveAttitude
import io.github.ertyio.suiterol.features.links.application.RemoveEntityLinks
import io.github.ertyio.suiterol.features.links.application.RemoveFrequents
import io.github.ertyio.suiterol.features.links.application.RemoveHolding
import io.github.ertyio.suiterol.features.links.application.RemoveLocatedIn
import io.github.ertyio.suiterol.features.links.application.RemoveMember
import io.github.ertyio.suiterol.features.links.application.RemoveOperatesIn
import io.github.ertyio.suiterol.features.links.application.RemovePcFrequents
import io.github.ertyio.suiterol.features.links.application.RemoveSpecialization
import io.github.ertyio.suiterol.features.links.application.SetAttitude
import io.github.ertyio.suiterol.features.links.application.SetClass
import io.github.ertyio.suiterol.features.links.application.SetHolding
import io.github.ertyio.suiterol.features.links.application.SetLocatedIn
import io.github.ertyio.suiterol.features.links.application.SyncMentions
import io.github.ertyio.suiterol.features.links.application.UnhighlightRelation
import io.github.ertyio.suiterol.features.links.application.UnsetClass
import io.github.ertyio.suiterol.features.links.application.UpdateFreeRelation
import io.github.ertyio.suiterol.features.links.domain.RelationSearchText
import io.github.ertyio.suiterol.features.locations.application.LocationUseCases
import io.github.ertyio.suiterol.features.npcs.application.NpcUseCases
import io.github.ertyio.suiterol.features.organizations.application.OrganizationUseCases
import io.github.ertyio.suiterol.features.playercharacters.application.PcUseCases
import io.github.ertyio.suiterol.features.portability.application.CampaignIndex
import io.github.ertyio.suiterol.features.portability.application.CampaignInfo
import io.github.ertyio.suiterol.features.portability.application.CampaignPorting
import io.github.ertyio.suiterol.features.portability.application.CheckCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ExportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ImportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.MentionLinks
import io.github.ertyio.suiterol.features.portability.application.PortingContext
import io.github.ertyio.suiterol.features.search.application.ClassifiedIds
import io.github.ertyio.suiterol.features.search.application.FilterValues
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.IndexRelations
import io.github.ertyio.suiterol.features.search.application.RemoveDocument
import io.github.ertyio.suiterol.features.search.application.ResultSummaries
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.domain.RelationDocument
import io.github.ertyio.suiterol.features.search.domain.TraitSearchRules
import io.github.ertyio.suiterol.rest.CampaignGateway
import io.github.ertyio.suiterol.rest.CampaignServices
import io.github.ertyio.suiterol.rest.CampaignUseCases
import io.github.ertyio.suiterol.rest.ListFilter
import io.github.ertyio.suiterol.rest.ListFilters
import io.github.ertyio.suiterol.rest.PortabilityUseCases
import java.nio.file.Path
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * The wiring of the application (plan 004 section 2.5): opens `index.db` and the campaign databases
 * under [dataDir], builds the use cases and implements [CampaignGateway]. No DI library.
 */
class Composition internal constructor(
    private val dataDir: Path,
    private val clock: Clock,
    private val entityTypes: List<EntityTypeWiring<*>>,
) : CampaignGateway,
    CampaignPorting,
    AutoCloseable {
    constructor(dataDir: Path, clock: Clock = Clock.System) : this(dataDir, clock, ENTITY_TYPES)

    init {
        // Before any file is opened: an entity type without a definition stops the start (spec 015 FR-002).
        requireOneOfEachType(entityTypes)
    }

    private val detachedTypes by lazy { detachedRegistry(entityTypes) }
    private val indexDriver = IndexDatabase.open(dataDir)
    private val databases = CampaignDatabases(dataDir)
    private val catalog = SqliteCampaignCatalog(indexDriver)
    private val storage = SqliteCampaignStorage(databases)

    // Counts of the entities of a campaign (FR-006). They do not check the relation index, unlike [wiringOf].
    private val contents =
        object : CampaignContents {
            override fun counts(id: CampaignId): Map<EntityType, Int> =
                databases.withCampaign(id) { connection ->
                    val types = wire(connection, id).entityTypes
                    EntityType.entries.associateWith { types[it].census.count() }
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

    // Export and import (spec 013 plan 2.7): the zips live in `<data folder>/tmp/`, emptied at start-up.
    internal val importedCampaigns =
        CampaignsForImport(
            PrepareImportedCampaign(catalog, storage, clock),
            PublishImportedCampaign(catalog),
            DiscardImportedCampaign(storage),
        )
    internal val packageArchives = ZipPackageArchives(dataDir.resolve("tmp"))
    internal val frontMatter = YamlFrontMatter()

    override val portability =
        PortabilityUseCases(
            ExportCampaignPackage(this, packageArchives, frontMatter),
            CheckCampaignPackage(this, packageArchives, frontMatter),
            ImportCampaignPackage(this, packageArchives, frontMatter, importedCampaigns, clock),
        )

    override fun <T> run(
        campaignId: Uuid,
        block: (PortingContext) -> T,
    ): T {
        val id = CampaignId(campaignId)
        val campaign = importedCampaigns.preparedCampaign(campaignId) ?: catalog.find(id) ?: throw CampaignNotFound(id)
        val info = CampaignInfo(campaign.name, campaign.description)
        return databases.withCampaign(id) { connection -> block(wiringOf(connection, id).portingContext(info)) }
    }

    override fun <T> detached(block: (PortingContext) -> T): T =
        block(
            CampaignPortingContext(
                null,
                detachedContributors(detachedTypes),
                detachedTypes.all.map { it.packaging },
                PackageImagesOver(null, null, CampaignImageFiles(dataDir)),
                NoTransactions,
                { _, _, _ -> error("a detached context has no campaign") },
                { error("a detached context has no campaign") },
            ),
        )

    override fun <T> inCampaign(
        campaignId: CampaignId,
        block: (CampaignServices) -> T,
    ): T {
        catalog.find(campaignId) ?: throw CampaignNotFound(campaignId)
        return databases.withCampaign(campaignId) { connection -> block(wiringOf(connection, campaignId)) }
    }

    /** The connection whose relation index was already checked (NFR-002); compared by identity. */
    private var checkedFor: CampaignConnection? = null

    /**
     * The services over [connection]. The first time a connection is used, whatever path opened or migrated its
     * database, the data decides: an empty relation index of a campaign that has relations is built from them (a
     * migration only creates it empty), and the `relations` field of spec 009 leaves the entity documents (FR-011).
     * The connection is remembered only after that succeeded, so an interrupted or failed rebuild runs again on the
     * next use (NFR-002).
     */
    private fun wiringOf(
        connection: CampaignConnection,
        campaignId: CampaignId,
    ): CampaignWiring =
        wire(connection, campaignId).also {
            if (checkedFor !== connection) {
                it.relationIndexing.buildIfMissing()
                checkedFor = connection
            }
        }

    private fun wire(
        connection: CampaignConnection,
        campaignId: CampaignId,
    ) = CampaignWiring(connection, clock, CampaignImageFiles(databases.folderOf(campaignId)), entityTypes)

    /**
     * Like [inCampaign], but the whole [block] is one transaction: it all commits, or none of it. Used to load a
     * large campaign at once (the search performance test, NFR-004).
     */
    internal fun <T> inCampaignTransaction(
        campaignId: CampaignId,
        block: (CampaignServices) -> T,
    ): T {
        catalog.find(campaignId) ?: throw CampaignNotFound(campaignId)
        return databases.withCampaign(campaignId) { connection ->
            // The relation index check commits before the outer transaction: a rollback of [block] must not undo a
            // rebuild that `checkedFor` already remembers (review F7).
            val wiring = wiringOf(connection, campaignId)
            SqliteTransactionRunner(connection.database).inTransaction { block(wiring) }
        }
    }

    /** The entity type registry of the campaign (ADR-0009, spec 015), bound to the open database. */
    internal fun <T> withEntityTypes(
        campaignId: CampaignId,
        block: (EntityTypeRegistry) -> T,
    ): T = databases.withCampaign(campaignId) { connection -> block(wiringOf(connection, campaignId).entityTypes) }

    override fun close() {
        databases.close()
        indexDriver.close()
    }
}

private fun RelationSearchText.toDocument() =
    RelationDocument(key, source.id, target.id, sourceReading, targetReading, sourceName, targetName)

/** Keeps the relation index current (spec 010 FR-012): `links` builds the documents, `search` stores them. */
private class RelationIndexing(
    private val index: IndexRelations,
    private val documents: RelationSearchDocuments,
    private val transactions: TransactionRunner,
    private val dropOldField: () -> Unit,
) {
    /** Replaces the documents between [a] and [b] with the current ones. */
    fun between(
        a: EntityRef,
        b: EntityRef,
    ) = index.between(a.id, b.id, documents.between(a, b).map { it.toDocument() })

    /** Replaces every document of [entityId]: a rename, a new disambiguator or a move changes their text. */
    fun involving(entityId: Uuid) = index.involving(entityId, documents.involving(entityId).map { it.toDocument() })

    /**
     * When the index is empty but the campaign has relations, builds every document and removes the old `relations`
     * field of the entities, all in one transaction (NFR-002, FR-011). An index with documents costs one query.
     */
    fun rebuildAll() = transactions.inTransaction { index.rebuild(documents.all().map { it.toDocument() }) }

    fun buildIfMissing() =
        transactions.inTransaction {
            if (index.isEmpty()) {
                val all = documents.all()
                if (all.isNotEmpty()) {
                    index.rebuild(all.map { it.toDocument() })
                    dropOldField()
                }
            }
        }
}

/**
 * Rebuilds the search document of an entity from its definition and replaces it in the index. Called inside the
 * write transaction, after the write, so the document reflects the new state (FR-026).
 */
private class SearchReindexer(
    private val types: EntityTypeRegistry,
    private val index: (SearchDocument) -> Unit,
) {
    fun reindex(ref: EntityRef) {
        types[ref.type].describer.searchDocument(ref.id)?.let(index)
    }
}

private fun EntityTypeRegistry.summary(ref: EntityRef): EntitySummary? = this[ref.type].describer.summary(ref.id)

private fun EntityTypeRegistry.summaries(refs: Collection<EntityRef>): Map<EntityRef, EntitySummary> =
    refs.mapNotNull(::summary).associateBy { it.ref }

/**
 * The services of one campaign over its open database. The wiring is circular (renaming a location reindexes its
 * NPCs, whose documents read the location tree through `links`), so the entity types read the rest through
 * [context], lazily, and nothing is called before everything is built.
 */
@Suppress("TooManyFunctions")
private class CampaignWiring(
    private val connection: CampaignConnection,
    private val clock: Clock,
    private val imageFiles: ImageFiles,
    wirings: List<EntityTypeWiring<*>>,
) : CampaignServices {
    private val plainText = MarkdownPlainText()
    private val searchRules = TraitSearchRules { entityTypes[it].searchTraits }
    private val searchStore = SqliteSearchIndexStore(connection.database, connection.driver, searchRules)
    private val index = IndexDocument(searchStore, plainText)
    private val removeDocument = RemoveDocument(searchStore)
    private val freeRelationRepository = SqliteFreeRelationRepository(connection.database)
    private val transactions = SqliteTransactionRunner(connection.database)
    private val imageRepository = SqliteImageRepository(connection.database)
    private val imageExists = ImageExists(imageRepository)
    private val linkRepository = SqliteLinkRepository(connection.database)
    private val knowledgeRepository = SqliteKnowledgeRepository(connection.database)

    // The portraits and the role suggestions join the NPCs and the PCs (spec 015 FR-004, exempt).
    private val npcRepository = SqliteNpcRepository(connection.database)
    private val pcRepository = SqlitePcRepository(connection.database)
    private val portraitUses = PortraitUsesOverRepositories(npcRepository, pcRepository)

    private val context: CampaignContext =
        object : CampaignContext {
            override val connection = this@CampaignWiring.connection
            override val transactions: TransactionRunner = this@CampaignWiring.transactions
            override val clock = this@CampaignWiring.clock
            override val plainText = this@CampaignWiring.plainText
            override val blocks = BlockSearchText(knowledgeRepository, plainText)
            override val sourceKnowledge = SourceKnowledge { knowledge }
            override val links: LinkUseCases get() = this@CampaignWiring.links
            override val knowledge: KnowledgeUseCases get() = this@CampaignWiring.knowledge

            override fun index(document: SearchDocument) = this@CampaignWiring.index(document)

            override fun removeDocument(ref: EntityRef) = this@CampaignWiring.removeDocument(ref)

            override fun reindex(ref: EntityRef) = reindexer.reindex(ref)

            override fun reindexRelations(entityId: Uuid) = relationIndexing.involving(entityId)

            override fun syncMentions(
                source: EntityRef,
                field: MentionField,
                markdown: String?,
            ): String? = this@CampaignWiring.syncMentions(source, field, markdown)

            override fun renamed(ref: EntityRef) {
                mentionsRenamed(ref)
                relationIndexing.involving(ref.id)
            }

            override fun linkImpact(ref: EntityRef): LinkImpact = linkCounts(ref)

            override fun removeLinks(ref: EntityRef) = removeEntityLinks(ref)

            override fun imageExists(imageId: Uuid): Boolean = this@CampaignWiring.imageExists(imageId)

            override fun campaignRoles(): List<String> = npcRepository.allRoles() + pcRepository.allRoles()
        }
    private val wiredTypes = WiredEntityTypes(wirings, context)
    val entityTypes: EntityTypeRegistry = wiredTypes.registry

    private val directory = EntityDirectory { ref -> entityTypes.summary(ref) }
    private val reindexer = SearchReindexer(entityTypes) { index(it) }
    private val tree = LocationHierarchy { locations }
    private val reindexCharacter = FrequentsChanged { character -> reindexer.reindex(character) }
    private val reindexMember = MembershipChanged { member -> reindexer.reindex(member) }
    private val organizationDetails = organizationDetails(connection)

    private val syncMentions = SyncMentions(linkRepository, directory, transactions, clock)
    private val ownedTexts =
        OwnedTexts(entityTypes, knowledgeRepository) { id, markdown -> knowledge.rewriteBlockText(id, markdown) }
    private val mentionsRenamed = MentionsRenamed(linkRepository, directory, ownedTexts, transactions)
    private val removeEntityLinks =
        RemoveEntityLinks(
            linkRepository,
            ownedTexts,
            transactions,
            reindexCharacter,
            reindexMember,
            RelationsRemoved { indexRelations.remove(it) },
        )
    private val linkCounts = LinkCounts(linkRepository, directory)

    // The relation index (spec 010 FR-012): its documents are rebuilt from the current state inside the write.
    private val relationStore = SqliteRelationIndexStore(connection.database, connection.driver)
    private val indexRelations = IndexRelations(relationStore)

    // One transaction for the whole batch: a read outside one costs about 0.3 ms each, inside about 0.02 ms
    // (measured with 1,000 relations), which keeps the list under the NFR-003 limit.
    private val relationSummaries =
        EntitySummaries { refs -> transactions.inTransaction { entityTypes.summaries(refs) } }
    private val relationDocuments =
        RelationSearchDocuments(freeRelationRepository, linkRepository, tree, relationSummaries)
    val relationIndexing =
        RelationIndexing(indexRelations, relationDocuments, transactions) { searchStore.removeField("relations") }
    private val relationsChanged = RelationsChanged { a, b -> relationIndexing.between(a, b) }

    override val search =
        SearchEntities(searchStore, searchRules, ResultSummaries { entityTypes.summaries(it) }, relationStore)
    override val filterValues = FilterValues { entityTypes[it].classification }
    override val classifiedIds = ClassifiedIds { entityTypes[it].classification }
    override val listFilters =
        ListFilters(
            locations = listFilterOf(LocationWiring),
            organizations = listFilterOf(OrganizationWiring),
            concepts = listFilterOf(WorldConceptWiring),
            items = listFilterOf(ItemWiring),
            npcs = listFilterOf(NpcWiring),
            playerCharacters = listFilterOf(PcWiring),
        )
    override val locations: LocationUseCases = wiredTypes.useCasesOf(LocationWiring)
    override val npcs: NpcUseCases = wiredTypes.useCasesOf(NpcWiring)
    override val playerCharacters: PcUseCases = wiredTypes.useCasesOf(PcWiring)
    override val organizations: OrganizationUseCases = wiredTypes.useCasesOf(OrganizationWiring)
    override val concepts: WorldConceptUseCases = wiredTypes.useCasesOf(WorldConceptWiring)
    override val items: ItemUseCases = wiredTypes.useCasesOf(ItemWiring)
    override val information: InformationUseCases = wiredTypes.useCasesOf(InformationWiring)
    override val characterClasses: CharacterClassUseCases = wiredTypes.useCasesOf(CharacterClassWiring)
    override val links: LinkUseCases = linkUseCases()
    override val knowledge: KnowledgeUseCases =
        knowledgeUseCases(
            knowledgeRepository,
            entityTypes,
            PcKnowledgeSources { pcId -> links.knowledgeSourcesOf(pcId).toPcSources() },
            SourceReindex { reindexer.reindex(it) },
            { source, field, text -> syncMentions(source, field, text) },
            transactions,
            clock,
        )
    override val freeRelations: FreeRelationUseCases =
        run {
            val summaries = relationSummaries
            FreeRelationUseCases(
                create =
                    CreateFreeRelation(
                        freeRelationRepository,
                        directory,
                        transactions,
                        clock,
                        relationsChanged,
                    ),
                update =
                    UpdateFreeRelation(
                        freeRelationRepository,
                        summaries,
                        transactions,
                        clock,
                        relationsChanged,
                    ),
                get = GetFreeRelation(freeRelationRepository, summaries),
                delete = DeleteFreeRelation(freeRelationRepository, transactions, relationsChanged),
                list = ListFreeRelations(freeRelationRepository, directory, summaries),
                labelSuggestions = LabelSuggestions(freeRelationRepository),
                categorySuggestions = CategorySuggestions(freeRelationRepository),
                count = CountFreeRelations(freeRelationRepository),
                rows = ListRelationRows(freeRelationRepository, linkRepository, tree, directory, summaries),
                relationsByKey = RelationsByKey(freeRelationRepository, linkRepository, tree, summaries),
            )
        }
    override val images: ImageUseCases =
        ImageUseCases(
            upload = UploadImage(imageRepository, imageFiles, transactions, clock),
            list = ListImages(imageRepository, portraitUses),
            content = ImageContent(imageRepository, imageFiles),
            rename = RenameImage(imageRepository, transactions),
            delete = DeleteImage(imageRepository, imageFiles, portraitUses, transactions),
            exists = imageExists,
        )
    override val mentionedIn = MentionedIn(linkRepository, directory)
    override val findEntity = FindEntity(directory)

    /** What the export and the import of this campaign need (spec 013 plan 2.7). */
    fun portingContext(campaign: CampaignInfo): PortingContext =
        CampaignPortingContext(
            campaign,
            entityTypes.all.map { it.describer.porting } +
                listOf(
                    LinksPorting(linkRepository, freeRelationRepository),
                    KnowledgePorting(
                        knowledgeRepository,
                        entityTypes.knowledgeDirectory(),
                        entityTypes.knowledgeRoles(),
                    ),
                ),
            entityTypes.all.map { it.packaging },
            PackageImagesOver(
                ExportedImages(imageRepository, imageFiles),
                ImportImage(imageRepository, imageFiles, transactions),
                imageFiles,
            ),
            transactions,
            MentionLinks { ref, field, markdown -> syncMentions(ref, field, markdown) },
            CampaignIndex { rebuildDerived() },
        )

    /** Reindexes every entity and rebuilds the relation index, in one transaction (spec 013 plan 2.7). */
    private fun rebuildDerived() {
        val refs = EntityType.entries.flatMap { entityTypes[it].census.refs() }
        transactions.inTransaction {
            refs.forEach { reindexer.reindex(it) }
            relationIndexing.rebuildAll()
        }
    }

    /** The list filter of the type [wiring] wires: the ids that have any of the chosen types or roles. */
    private fun listFilterOf(wiring: EntityTypeWiring<*>) = ListFilter { classifiedIds(wiring.type, it).orEmpty() }

    // One argument per use case of the bundle: the list grows with every kind of link.
    @Suppress("LongMethod")
    private fun linkUseCases() =
        LinkUseCases(
            addFrequents =
                AddFrequents(
                    linkRepository,
                    directory,
                    transactions,
                    clock,
                    reindexCharacter,
                    relationsChanged,
                ),
            removeFrequents = RemoveFrequents(linkRepository, transactions, reindexCharacter, relationsChanged),
            frequentedLocations = FrequentedLocations(linkRepository, directory, tree),
            npcsOfLocation = NpcsOfLocation(linkRepository, directory, tree),
            setAttitude = SetAttitude(linkRepository, directory, transactions, clock, relationsChanged),
            removeAttitude = RemoveAttitude(linkRepository, transactions, relationsChanged),
            attitudesOfNpc = AttitudesOfNpc(linkRepository, directory),
            attitudesTowardsPc = AttitudesTowardsPc(linkRepository, directory),
            addMember = AddMember(linkRepository, directory, transactions, clock, reindexMember, relationsChanged),
            removeMember = RemoveMember(linkRepository, transactions, reindexMember, relationsChanged),
            membersOfOrganization = MembersOfOrganization(linkRepository, directory),
            organizationsOfNpc = OrganizationsOfNpc(linkRepository, directory),
            organizationsOfPc = OrganizationsOfPc(linkRepository, directory, organizationDetails),
            memberOrganizations = MemberOrganizations(linkRepository, directory),
            addOperatesIn = AddOperatesIn(linkRepository, directory, transactions, clock, relationsChanged),
            removeOperatesIn = RemoveOperatesIn(linkRepository, transactions, relationsChanged),
            locationsOfOrganization = LocationsOfOrganization(linkRepository, directory, tree),
            organizationsOfLocation = OrganizationsOfLocation(linkRepository, directory, tree),
            highlightRelation = HighlightRelation(linkRepository, directory, transactions, clock),
            unhighlightRelation = UnhighlightRelation(linkRepository, directory, transactions),
            addAbout = AddAbout(linkRepository, directory, transactions, clock),
            removeAbout = RemoveAbout(linkRepository, transactions),
            aboutTargets = AboutTargets(linkRepository, directory),
            aboutSources = AboutSources(linkRepository),
            addPcFrequents =
                AddPcFrequents(
                    linkRepository,
                    directory,
                    transactions,
                    clock,
                    reindexCharacter,
                    relationsChanged,
                ),
            removePcFrequents = RemovePcFrequents(linkRepository, transactions, reindexCharacter, relationsChanged),
            pcFrequents = PcFrequents(linkRepository, directory, tree),
            pcsOfLocation = PcsOfLocation(linkRepository, directory, tree),
            pcsAtLocation = PcsAtLocation(linkRepository, directory, tree),
            setClass = SetClass(linkRepository, directory, transactions, clock, relationsChanged),
            unsetClass = UnsetClass(linkRepository, transactions, relationsChanged),
            classesOf = ClassesOf(linkRepository, directory),
            classHolders = ClassHolders(linkRepository, directory),
            classNamesOfCharacters = ClassNamesOfCharacters(linkRepository, directory),
            knowledgeSourcesOf = KnowledgeSourcesOf(linkRepository),
            addSpecialization = AddSpecialization(linkRepository, directory, transactions, clock, relationsChanged),
            removeSpecialization = RemoveSpecialization(linkRepository, transactions, relationsChanged),
            classLineage = ClassLineage(linkRepository, directory),
            setHolding = SetHolding(linkRepository, directory, transactions, clock, relationsChanged),
            removeHolding = RemoveHolding(linkRepository, transactions, relationsChanged),
            holdersOfItem = HoldersOfItem(linkRepository, directory),
            inventoryOfNpc = InventoryOfNpc(linkRepository, directory),
            inventoryOfPc = InventoryOfPc(linkRepository, directory),
            setLocatedIn = SetLocatedIn(linkRepository, directory, transactions, clock, relationsChanged),
            removeLocatedIn = RemoveLocatedIn(linkRepository, transactions, relationsChanged),
            locationsOfItem = LocationsOfItem(linkRepository, directory, tree),
            itemsOfLocation = ItemsOfLocation(linkRepository, directory, tree),
        )
}

/**
 * The long texts of the entities as `links` sees them (plan 007 section 2.3), through the definition of each type:
 * writes go to the `RewriteText` use cases, which keep `updatedAt` and reindex. The common knowledge blocks belong to
 * `knowledge`, whatever the type of their source.
 */
private class OwnedTexts(
    private val types: EntityTypeRegistry,
    private val blocks: BlockStore,
    private val rewriteBlock: (Uuid, String) -> Unit,
) : MentionedTexts {
    override fun read(
        source: EntityRef,
        field: MentionField,
    ): String? =
        if (field == MentionField.COMMON_KNOWLEDGE) {
            blocks.findBlock(source.id)?.text
        } else {
            types[source.type].texts.read(source.id, field)
        }

    override fun write(
        source: EntityRef,
        field: MentionField,
        markdown: String,
    ) {
        if (field == MentionField.COMMON_KNOWLEDGE) {
            rewriteBlock(source.id, markdown)
        } else {
            types[source.type].texts.rewrite(source.id, field, markdown)
        }
    }
}
