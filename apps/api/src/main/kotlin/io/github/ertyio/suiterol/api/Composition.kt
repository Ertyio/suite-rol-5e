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
import io.github.ertyio.suiterol.adapters.persistencesqlite.characterclasses.SqliteCharacterClassRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.concepts.SqliteWorldConceptRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.images.SqliteImageRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.information.SqliteInfoItemRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.knowledge.SqliteKnowledgeRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteFreeRelationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteLinkRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.locations.SqliteLocationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.organizations.SqliteOrganizationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters.SqlitePcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.SqliteRelationIndexStore
import io.github.ertyio.suiterol.adapters.persistencesqlite.search.SqliteSearchIndexStore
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
import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDescriber
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDocumentRemover
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassSearchIndexer
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassUseCases
import io.github.ertyio.suiterol.features.concepts.application.CreateWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.DeleteWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.GetWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.ListWorldConcepts
import io.github.ertyio.suiterol.features.concepts.application.RewriteWorldConceptText
import io.github.ertyio.suiterol.features.concepts.application.SuggestWorldConceptTypes
import io.github.ertyio.suiterol.features.concepts.application.UpdateWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDeletionImpact
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDeletionLinks
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDescriber
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDocumentRemover
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptLinkTies
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptSearchIndexer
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
import io.github.ertyio.suiterol.features.information.application.AboutLinks
import io.github.ertyio.suiterol.features.information.application.CreateInfoItem
import io.github.ertyio.suiterol.features.information.application.DeleteInfoItem
import io.github.ertyio.suiterol.features.information.application.GetInfoItem
import io.github.ertyio.suiterol.features.information.application.InfoDeletionImpact
import io.github.ertyio.suiterol.features.information.application.InfoDeletionLinks
import io.github.ertyio.suiterol.features.information.application.InfoItemDescriber
import io.github.ertyio.suiterol.features.information.application.InfoLinkTies
import io.github.ertyio.suiterol.features.information.application.InfoSearchIndexer
import io.github.ertyio.suiterol.features.information.application.InformationUseCases
import io.github.ertyio.suiterol.features.information.application.LinkAbout
import io.github.ertyio.suiterol.features.information.application.ListInfoItems
import io.github.ertyio.suiterol.features.information.application.RewriteInfoText
import io.github.ertyio.suiterol.features.information.application.UnlinkAbout
import io.github.ertyio.suiterol.features.information.application.UpdateInfoItem
import io.github.ertyio.suiterol.features.knowledge.application.BlockStore
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeDirectory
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
import io.github.ertyio.suiterol.features.links.application.ClassesOf
import io.github.ertyio.suiterol.features.links.application.CountFreeRelations
import io.github.ertyio.suiterol.features.links.application.CreateFreeRelation
import io.github.ertyio.suiterol.features.links.application.DeleteFreeRelation
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.EntitySummaries
import io.github.ertyio.suiterol.features.links.application.FindEntity
import io.github.ertyio.suiterol.features.links.application.FreeRelationUseCases
import io.github.ertyio.suiterol.features.links.application.FrequentedLocations
import io.github.ertyio.suiterol.features.links.application.FrequentsChanged
import io.github.ertyio.suiterol.features.links.application.GetFreeRelation
import io.github.ertyio.suiterol.features.links.application.HighlightRelation
import io.github.ertyio.suiterol.features.links.application.KnowledgeSourcesOf
import io.github.ertyio.suiterol.features.links.application.LabelSuggestions
import io.github.ertyio.suiterol.features.links.application.LinkCounts
import io.github.ertyio.suiterol.features.links.application.LinkImpact
import io.github.ertyio.suiterol.features.links.application.LinkUseCases
import io.github.ertyio.suiterol.features.links.application.LinksPorting
import io.github.ertyio.suiterol.features.links.application.ListFreeRelations
import io.github.ertyio.suiterol.features.links.application.ListRelationRows
import io.github.ertyio.suiterol.features.links.application.LocationTree
import io.github.ertyio.suiterol.features.links.application.LocationsOfOrganization
import io.github.ertyio.suiterol.features.links.application.MemberOrganizations
import io.github.ertyio.suiterol.features.links.application.MembersOfOrganization
import io.github.ertyio.suiterol.features.links.application.MembershipChanged
import io.github.ertyio.suiterol.features.links.application.MentionedIn
import io.github.ertyio.suiterol.features.links.application.MentionedTexts
import io.github.ertyio.suiterol.features.links.application.MentionsRenamed
import io.github.ertyio.suiterol.features.links.application.NpcsOfLocation
import io.github.ertyio.suiterol.features.links.application.OrganizationDetails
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
import io.github.ertyio.suiterol.features.links.application.RemoveMember
import io.github.ertyio.suiterol.features.links.application.RemoveOperatesIn
import io.github.ertyio.suiterol.features.links.application.RemovePcFrequents
import io.github.ertyio.suiterol.features.links.application.RemoveSpecialization
import io.github.ertyio.suiterol.features.links.application.SetAttitude
import io.github.ertyio.suiterol.features.links.application.SetClass
import io.github.ertyio.suiterol.features.links.application.SyncMentions
import io.github.ertyio.suiterol.features.links.application.UnhighlightRelation
import io.github.ertyio.suiterol.features.links.application.UnsetClass
import io.github.ertyio.suiterol.features.links.application.UpdateFreeRelation
import io.github.ertyio.suiterol.features.links.domain.OrganizationInfo
import io.github.ertyio.suiterol.features.links.domain.ParentLink
import io.github.ertyio.suiterol.features.links.domain.RelationSearchText
import io.github.ertyio.suiterol.features.locations.application.AllLocations
import io.github.ertyio.suiterol.features.locations.application.CreateLocation
import io.github.ertyio.suiterol.features.locations.application.DeleteLocation
import io.github.ertyio.suiterol.features.locations.application.DescendantsOf
import io.github.ertyio.suiterol.features.locations.application.GetLocation
import io.github.ertyio.suiterol.features.locations.application.LocationDeletionImpact
import io.github.ertyio.suiterol.features.locations.application.LocationDeletionLinks
import io.github.ertyio.suiterol.features.locations.application.LocationDescriber
import io.github.ertyio.suiterol.features.locations.application.LocationDocumentRemover
import io.github.ertyio.suiterol.features.locations.application.LocationLinkTies
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import io.github.ertyio.suiterol.features.locations.application.LocationRenamedOrMoved
import io.github.ertyio.suiterol.features.locations.application.LocationSearchIndexer
import io.github.ertyio.suiterol.features.locations.application.LocationUseCases
import io.github.ertyio.suiterol.features.locations.application.RewriteLocationText
import io.github.ertyio.suiterol.features.locations.application.SuggestLocationTypes
import io.github.ertyio.suiterol.features.locations.application.UpdateLocation
import io.github.ertyio.suiterol.features.locations.domain.Location
import io.github.ertyio.suiterol.features.locations.domain.LocationRef
import io.github.ertyio.suiterol.features.npcs.application.CreateNpc
import io.github.ertyio.suiterol.features.npcs.application.CreateNpcAtLocation
import io.github.ertyio.suiterol.features.npcs.application.DeleteNpc
import io.github.ertyio.suiterol.features.npcs.application.FrequentedLocationNames
import io.github.ertyio.suiterol.features.npcs.application.GetNpc
import io.github.ertyio.suiterol.features.npcs.application.ListNpcs
import io.github.ertyio.suiterol.features.npcs.application.MemberOrganizationNames
import io.github.ertyio.suiterol.features.npcs.application.NpcDeletionImpact
import io.github.ertyio.suiterol.features.npcs.application.NpcDeletionLinks
import io.github.ertyio.suiterol.features.npcs.application.NpcDescriber
import io.github.ertyio.suiterol.features.npcs.application.NpcDocumentRemover
import io.github.ertyio.suiterol.features.npcs.application.NpcLinkTies
import io.github.ertyio.suiterol.features.npcs.application.NpcLocationLinker
import io.github.ertyio.suiterol.features.npcs.application.NpcSearchIndexer
import io.github.ertyio.suiterol.features.npcs.application.NpcUseCases
import io.github.ertyio.suiterol.features.npcs.application.RemoveNpcPortrait
import io.github.ertyio.suiterol.features.npcs.application.RewriteNpcText
import io.github.ertyio.suiterol.features.npcs.application.SetNpcPortrait
import io.github.ertyio.suiterol.features.npcs.application.SuggestNpcRoles
import io.github.ertyio.suiterol.features.npcs.application.UpdateNpc
import io.github.ertyio.suiterol.features.organizations.application.CreateOrganization
import io.github.ertyio.suiterol.features.organizations.application.DeleteOrganization
import io.github.ertyio.suiterol.features.organizations.application.GetOrganization
import io.github.ertyio.suiterol.features.organizations.application.ListOrganizations
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDeletionImpact
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDeletionLinks
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDescriber
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDocumentRemover
import io.github.ertyio.suiterol.features.organizations.application.OrganizationLinkTies
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRenamed
import io.github.ertyio.suiterol.features.organizations.application.OrganizationSearchIndexer
import io.github.ertyio.suiterol.features.organizations.application.OrganizationUseCases
import io.github.ertyio.suiterol.features.organizations.application.RewriteOrganizationText
import io.github.ertyio.suiterol.features.organizations.application.SuggestOrganizationTypes
import io.github.ertyio.suiterol.features.organizations.application.UpdateOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.CreatePc
import io.github.ertyio.suiterol.features.playercharacters.application.DeletePc
import io.github.ertyio.suiterol.features.playercharacters.application.GetPc
import io.github.ertyio.suiterol.features.playercharacters.application.ListPcs
import io.github.ertyio.suiterol.features.playercharacters.application.PcDeletionImpact
import io.github.ertyio.suiterol.features.playercharacters.application.PcDeletionLinks
import io.github.ertyio.suiterol.features.playercharacters.application.PcDescriber
import io.github.ertyio.suiterol.features.playercharacters.application.PcDocumentRemover
import io.github.ertyio.suiterol.features.playercharacters.application.PcLinkTies
import io.github.ertyio.suiterol.features.playercharacters.application.PcLocationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcOrganizationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcSearchIndexer
import io.github.ertyio.suiterol.features.playercharacters.application.PcUseCases
import io.github.ertyio.suiterol.features.playercharacters.application.RemovePcPortrait
import io.github.ertyio.suiterol.features.playercharacters.application.RewritePcText
import io.github.ertyio.suiterol.features.playercharacters.application.SetPcPortrait
import io.github.ertyio.suiterol.features.playercharacters.application.SuggestPcRoles
import io.github.ertyio.suiterol.features.playercharacters.application.UpdatePc
import io.github.ertyio.suiterol.features.portability.application.CampaignIndex
import io.github.ertyio.suiterol.features.portability.application.CampaignInfo
import io.github.ertyio.suiterol.features.portability.application.CampaignPorting
import io.github.ertyio.suiterol.features.portability.application.CheckCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ExportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ImportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.MentionLinks
import io.github.ertyio.suiterol.features.portability.application.PortingContext
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.IndexRelations
import io.github.ertyio.suiterol.features.search.application.RemoveDocument
import io.github.ertyio.suiterol.features.search.application.ResultSummaries
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.domain.RelationDocument
import io.github.ertyio.suiterol.rest.CampaignGateway
import io.github.ertyio.suiterol.rest.CampaignServices
import io.github.ertyio.suiterol.rest.CampaignUseCases
import io.github.ertyio.suiterol.rest.PortabilityUseCases
import java.nio.file.Path
import kotlin.time.Clock
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.characterclasses.application.EntityRenamed as ClassEntityRenamed
import io.github.ertyio.suiterol.features.characterclasses.application.TextMentions as ClassTextMentions
import io.github.ertyio.suiterol.features.concepts.application.EntityRenamed as ConceptEntityRenamed
import io.github.ertyio.suiterol.features.concepts.application.TextMentions as ConceptTextMentions
import io.github.ertyio.suiterol.features.information.application.EntityRenamed as InfoEntityRenamed
import io.github.ertyio.suiterol.features.information.application.TextMentions as InfoTextMentions
import io.github.ertyio.suiterol.features.locations.application.EntityRenamed as LocationEntityRenamed
import io.github.ertyio.suiterol.features.locations.application.LocationTree as LocationTreeUseCase
import io.github.ertyio.suiterol.features.locations.application.TextMentions as LocationTextMentions
import io.github.ertyio.suiterol.features.npcs.application.CampaignRoles as NpcCampaignRoles
import io.github.ertyio.suiterol.features.npcs.application.EntityRenamed as NpcEntityRenamed
import io.github.ertyio.suiterol.features.npcs.application.PortraitImages as NpcPortraitImages
import io.github.ertyio.suiterol.features.npcs.application.TextMentions as NpcTextMentions
import io.github.ertyio.suiterol.features.organizations.application.EntityRenamed as OrganizationEntityRenamed
import io.github.ertyio.suiterol.features.organizations.application.TextMentions as OrganizationTextMentions
import io.github.ertyio.suiterol.features.playercharacters.application.CampaignRoles as PcCampaignRoles
import io.github.ertyio.suiterol.features.playercharacters.application.EntityRenamed as PcEntityRenamed
import io.github.ertyio.suiterol.features.playercharacters.application.PortraitImages as PcPortraitImages
import io.github.ertyio.suiterol.features.playercharacters.application.TextMentions as PcTextMentions

/**
 * The wiring of the application (plan 004 section 2.5): opens `index.db` and the campaign databases
 * under [dataDir], builds the use cases and implements [CampaignGateway]. No DI library.
 */
class Composition(
    private val dataDir: Path,
    private val clock: Clock = Clock.System,
) : CampaignGateway,
    CampaignPorting,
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
                        EntityType.PC to SqlitePcRepository(connection.database).count(),
                        EntityType.ORGANIZATION to SqliteOrganizationRepository(connection.database).count(),
                        EntityType.INFORMATION to SqliteInfoItemRepository(connection.database).count(),
                        EntityType.CHARACTER_CLASS to SqliteCharacterClassRepository(connection.database).count(),
                        EntityType.WORLD_CONCEPT to SqliteWorldConceptRepository(connection.database).count(),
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
                detachedContributors(MarkdownPlainText()),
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
        CampaignWiring(connection, clock, CampaignImageFiles(databases.folderOf(campaignId))).also {
            if (checkedFor !== connection) {
                it.relationIndexing.buildIfMissing()
                checkedFor = connection
            }
        }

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

    /**
     * The describer registry of the campaign (ADR-0009): one [EntityDescriber] per entity type, bound to the
     * open database; `links` reads it from T09.
     */
    internal fun <T> withDescribers(
        campaignId: CampaignId,
        block: (Map<EntityType, EntityDescriber>) -> T,
    ): T = databases.withCampaign(campaignId) { connection -> block(wiringOf(connection, campaignId).describers) }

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

/** The `links` view of the location hierarchy, over the locations use cases (ADR-0002: no feature imports another). */
private class LocationHierarchy(
    private val locationsProvider: () -> LocationUseCases,
) : LocationTree {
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

/**
 * Rebuilds the search document of an entity from its describer and replaces it in the index. Called inside the
 * write transaction, after the write, so the document reflects the new state (FR-026).
 */
private class SearchReindexer(
    private val describers: Map<EntityType, EntityDescriber>,
    private val index: (SearchDocument) -> Unit,
) {
    fun reindex(ref: EntityRef) {
        describers[ref.type]?.searchDocument(ref.id)?.let(index)
    }
}

/** The frequented locations of an NPC and every location containing them, each once, as search text (FR-031). */
private fun frequentedLocationNames(
    links: LinkUseCases,
    npcId: Uuid,
): List<String> =
    try {
        links
            .frequentedLocations(npcId)
            .flatMap { it.path }
            .distinctBy { it.ref.id }
            .map { listOfNotNull(it.name, it.disambiguator).joinToString(" ") }
    } catch (_: EntityNotFound) {
        emptyList()
    }

/** The known locations of a PC and every location containing them, each once, as search text (spec 008 FR-007). */
private fun knownLocationNames(
    links: LinkUseCases,
    pcId: Uuid,
): List<String> =
    try {
        links
            .pcFrequents(pcId)
            .flatMap { it.path }
            .distinctBy { it.ref.id }
            .map { listOfNotNull(it.name, it.disambiguator).joinToString(" ") }
    } catch (_: EntityNotFound) {
        emptyList()
    }

/** One describer per entity type, each with the repository and ports it needs. */
@Suppress("LongParameterList")
private fun describersOf(
    npcRepository: SqliteNpcRepository,
    locationRepository: SqliteLocationRepository,
    pcRepository: SqlitePcRepository,
    organizationRepository: SqliteOrganizationRepository,
    infoItemRepository: SqliteInfoItemRepository,
    characterClassRepository: SqliteCharacterClassRepository,
    conceptRepository: SqliteWorldConceptRepository,
    plainText: MarkdownPlainText,
    blockText: BlockSearchText,
    frequentedNames: FrequentedLocationNames,
    npcOrganizationNames: MemberOrganizationNames,
    pcOrganizationNames: PcOrganizationNames,
    pcLocationNames: PcLocationNames,
): Map<EntityType, EntityDescriber> =
    listOf<EntityDescriber>(
        NpcDescriber(npcRepository, frequentedNames, npcOrganizationNames),
        LocationDescriber(locationRepository, blockText),
        PcDescriber(pcRepository, pcOrganizationNames, pcLocationNames),
        OrganizationDescriber(organizationRepository, blockText),
        InfoItemDescriber(infoItemRepository, plainText),
        CharacterClassDescriber(characterClassRepository, blockText),
        WorldConceptDescriber(conceptRepository, blockText),
    ).associateBy { it.type }

/** The organizations a member belongs to, as search text: "Name Disambiguator", each once (FR-022). */
private fun organizationNames(
    links: LinkUseCases,
    memberId: Uuid,
): List<String> =
    links
        .memberOrganizations(memberId)
        .map { listOfNotNull(it.name, it.disambiguator).joinToString(" ") }

/**
 * The services of one campaign over its open database. The wiring is circular (renaming a location reindexes its
 * NPCs, whose documents read the location tree through `links`), so [locations] and [links] are read lazily by
 * the ports and nothing is called before both are built.
 */
@Suppress("TooManyFunctions")
private class CampaignWiring(
    connection: CampaignConnection,
    clock: Clock,
    private val imageFiles: ImageFiles,
) : CampaignServices {
    private val plainText = MarkdownPlainText()
    private val searchStore = SqliteSearchIndexStore(connection.database, connection.driver)
    private val index = IndexDocument(searchStore, plainText)
    private val freeRelationRepository = SqliteFreeRelationRepository(connection.database)
    private val indexEntity: (SearchDocument) -> Unit = { index(it) }
    private val transactions = SqliteTransactionRunner(connection.database)
    private val locationRepository = SqliteLocationRepository(connection.database)
    private val npcRepository = SqliteNpcRepository(connection.database)
    private val pcRepository = SqlitePcRepository(connection.database)
    private val organizationRepository = SqliteOrganizationRepository(connection.database)
    private val infoItemRepository = SqliteInfoItemRepository(connection.database)
    private val characterClassRepository = SqliteCharacterClassRepository(connection.database)
    private val conceptRepository = SqliteWorldConceptRepository(connection.database)
    private val imageRepository = SqliteImageRepository(connection.database)
    private val portraitUses = PortraitUsesOverRepositories(npcRepository, pcRepository)
    private val imageExists = ImageExists(imageRepository)
    private val linkRepository = SqliteLinkRepository(connection.database)
    private val knowledgeRepository = SqliteKnowledgeRepository(connection.database)
    private val blockText = BlockSearchText(knowledgeRepository, plainText)
    private val sourceKnowledge = SourceKnowledge { knowledge }
    private val pcCopies = PcCopies { knowledge }
    private val frequentedNames = FrequentedLocationNames { npcId -> frequentedLocationNames(links, npcId) }
    private val npcOrganizationNames = MemberOrganizationNames { organizationNames(links, it) }
    private val pcOrganizationNames = PcOrganizationNames { organizationNames(links, it) }
    private val pcLocationNames = PcLocationNames { knownLocationNames(links, it) }
    private val allRoles = { npcRepository.allRoles() + pcRepository.allRoles() }
    private val npcRoles = NpcCampaignRoles { allRoles() }
    private val pcRoles = PcCampaignRoles { allRoles() }
    val describers =
        describersOf(
            npcRepository,
            locationRepository,
            pcRepository,
            organizationRepository,
            infoItemRepository,
            characterClassRepository,
            conceptRepository,
            plainText,
            blockText,
            frequentedNames,
            npcOrganizationNames,
            pcOrganizationNames,
            pcLocationNames,
        )

    private fun resultSummaries() =
        ResultSummaries { refs -> refs.mapNotNull { describers[it.type]?.summary(it.id) }.associateBy { it.ref } }

    private val directory = EntityDirectory { ref -> describers[ref.type]?.summary(ref.id) }
    private val reindexer = SearchReindexer(describers, indexEntity)
    private val tree = LocationHierarchy { locations }
    private val npcsOfLocation = NpcsOfLocation(linkRepository, directory, tree)
    private val reindexCharacter = FrequentsChanged { character -> reindexer.reindex(character) }
    private val reindexMember = MembershipChanged { member -> reindexer.reindex(member) }
    private val organizationDetails =
        OrganizationDetails { id ->
            organizationRepository.find(id)?.let { OrganizationInfo(it.types, it.description) }
        }

    private val syncMentions = SyncMentions(linkRepository, directory, transactions, clock)
    private val mentionsRenamed =
        MentionsRenamed(linkRepository, directory, OwnedTexts(this, repositories()), transactions)
    private val removeEntityLinks =
        RemoveEntityLinks(
            linkRepository,
            OwnedTexts(this, repositories()),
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
        EntitySummaries { refs ->
            transactions.inTransaction {
                refs.mapNotNull { describers[it.type]?.summary(it.id) }.associateBy { it.ref }
            }
        }
    private val relationDocuments =
        RelationSearchDocuments(freeRelationRepository, linkRepository, tree, relationSummaries)
    val relationIndexing =
        RelationIndexing(indexRelations, relationDocuments, transactions) { searchStore.removeField("relations") }
    private val relationsChanged = RelationsChanged { a, b -> relationIndexing.between(a, b) }

    private val deletion = { type: EntityType -> EntityDeletion(type, linkCounts, removeEntityLinks) }
    private val removeDocument = RemoveDocument(searchStore)
    private val remover = { type: EntityType -> { id: Uuid -> removeDocument(EntityRef(type, id)) } }

    private fun sync(
        type: EntityType,
        id: Uuid,
        field: MentionField,
        markdown: String?,
    ) = syncMentions(EntityRef(type, id), field, markdown)

    private fun renamed(
        type: EntityType,
        id: Uuid,
    ) {
        mentionsRenamed(EntityRef(type, id))
        relationIndexing.involving(id)
    }

    /** Rebuilds every relation document of [entityId]: a rename, a new disambiguator or a move changes their text. */

    private fun repositories() =
        TextRepositories(
            npcRepository,
            locationRepository,
            pcRepository,
            organizationRepository,
            infoItemRepository,
            conceptRepository,
            characterClassRepository,
            knowledgeRepository,
        )

    override val search = SearchEntities(searchStore, resultSummaries(), relationStore)
    override val locations: LocationUseCases = locationUseCases(clock)
    override val links: LinkUseCases = linkUseCases(clock)
    override val npcs: NpcUseCases = npcUseCases(clock)
    override val playerCharacters: PcUseCases = pcUseCases(clock)
    override val organizations: OrganizationUseCases = organizationUseCases(clock)
    override val concepts: WorldConceptUseCases = conceptUseCases(clock)
    override val information: InformationUseCases = informationUseCases(clock)
    override val characterClasses: CharacterClassUseCases =
        classUseCases(
            characterClassRepository,
            blockText,
            sourceKnowledge,
            CharacterClassSearchIndexer(indexEntity),
            ClassEntityRenamed { renamed(EntityType.CHARACTER_CLASS, it) },
            ClassTextMentions { id, field, text -> sync(EntityType.CHARACTER_CLASS, id, field, text) },
            deletion(EntityType.CHARACTER_CLASS),
            CharacterClassDocumentRemover(remover(EntityType.CHARACTER_CLASS)),
            transactions,
            clock,
        )
    override val knowledge: KnowledgeUseCases =
        knowledgeUseCases(
            knowledgeRepository,
            describers,
            PcKnowledgeSources { pcId -> links.knowledgeSourcesOf(pcId).toPcSources() },
            SourceReindex { reindexer.reindex(it) },
            { type, id, field, text -> sync(type, id, field, text) },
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
    fun portingContext(campaign: CampaignInfo): PortingContext {
        val owners =
            listOf(
                EntityType.CHARACTER_CLASS,
                EntityType.LOCATION,
                EntityType.ORGANIZATION,
                EntityType.NPC,
                EntityType.PC,
                EntityType.INFORMATION,
                EntityType.WORLD_CONCEPT,
            )
        val directory =
            KnowledgeDirectory { id ->
                EntityType.entries.firstNotNullOfOrNull { describers[it]?.summary(id) }
            }
        return CampaignPortingContext(
            campaign,
            owners.map { describers.getValue(it).porting } +
                listOf(
                    LinksPorting(linkRepository, freeRelationRepository),
                    KnowledgePorting(knowledgeRepository, directory),
                ),
            PackageImagesOver(
                ExportedImages(imageRepository, imageFiles),
                ImportImage(imageRepository, imageFiles, transactions),
                imageFiles,
            ),
            transactions,
            MentionLinks { ref, field, markdown -> syncMentions(ref, field, markdown) },
            CampaignIndex { rebuildDerived() },
        )
    }

    /** Reindexes every entity and rebuilds the relation index, in one transaction (spec 013 plan 2.7). */
    private fun rebuildDerived() {
        val refs =
            npcRepository.all().map { EntityRef(EntityType.NPC, it.id) } +
                locationRepository.all().map { EntityRef(EntityType.LOCATION, it.id) } +
                pcRepository.all().map { EntityRef(EntityType.PC, it.id) } +
                organizationRepository.all().map { EntityRef(EntityType.ORGANIZATION, it.id) } +
                infoItemRepository.all(null, null).map { EntityRef(EntityType.INFORMATION, it.id) } +
                characterClassRepository.all().map { EntityRef(EntityType.CHARACTER_CLASS, it.id) } +
                conceptRepository.all().map { EntityRef(EntityType.WORLD_CONCEPT, it.id) }
        transactions.inTransaction {
            refs.forEach { reindexer.reindex(it) }
            relationIndexing.rebuildAll()
        }
    }

    private fun locationUseCases(clock: Clock): LocationUseCases {
        val indexer = LocationSearchIndexer(indexEntity)
        val reindexNpcs =
            LocationRenamedOrMoved { locationId ->
                npcsOfLocation(locationId, includeContained = true)
                    .map { it.npc.ref }
                    .distinct()
                    .forEach(reindexer::reindex)
                links.pcsOfLocation(locationId).map { it.ref }.forEach(reindexer::reindex)
                relationIndexing.involving(locationId)
            }
        val locationLinks =
            object : LocationDeletionLinks {
                override fun ties(entityId: Uuid) =
                    deletion(EntityType.LOCATION).impact(entityId).run {
                        LocationLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn)
                    }

                override fun removeAll(entityId: Uuid) = deletion(EntityType.LOCATION).removeAll(entityId)
            }
        val mentions = LocationTextMentions { id, field, text -> sync(EntityType.LOCATION, id, field, text) }
        val entityRenamed = LocationEntityRenamed { renamed(EntityType.LOCATION, it) }
        return LocationUseCases(
            create =
                CreateLocation(
                    locationRepository,
                    indexer,
                    blockText,
                    mentions,
                    transactions,
                    clock,
                    LocationRenamedOrMoved { relationIndexing.involving(it) },
                ),
            get = GetLocation(locationRepository),
            tree = LocationTreeUseCase(locationRepository),
            update =
                UpdateLocation(
                    locationRepository,
                    indexer,
                    blockText,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                    reindexNpcs,
                ),
            typeSuggestions = SuggestLocationTypes(locationRepository),
            descendantsOf = DescendantsOf(locationRepository),
            rewriteText = RewriteLocationText(locationRepository, indexer, blockText, transactions),
            delete =
                DeleteLocation(
                    locationRepository,
                    locationLinks,
                    sourceKnowledge,
                    LocationDocumentRemover(remover(EntityType.LOCATION)),
                    reindexNpcs,
                    transactions,
                ),
            deletionImpact = LocationDeletionImpact(locationRepository, locationLinks, sourceKnowledge),
            all = AllLocations(locationRepository),
        )
    }

    private fun linkUseCases(clock: Clock) =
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
            npcsOfLocation = npcsOfLocation,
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
            knowledgeSourcesOf = KnowledgeSourcesOf(linkRepository),
            addSpecialization = AddSpecialization(linkRepository, directory, transactions, clock, relationsChanged),
            removeSpecialization = RemoveSpecialization(linkRepository, transactions, relationsChanged),
            classLineage = ClassLineage(linkRepository, directory),
        )

    private fun npcUseCases(clock: Clock): NpcUseCases {
        val indexer = NpcSearchIndexer(indexEntity)
        val mentions = NpcTextMentions { id, field, text -> sync(EntityType.NPC, id, field, text) }
        val entityRenamed = NpcEntityRenamed { renamed(EntityType.NPC, it) }
        val create = CreateNpc(npcRepository, indexer, mentions, transactions, clock)
        val deletionLinks =
            object : NpcDeletionLinks {
                override fun ties(entityId: Uuid) =
                    deletion(EntityType.NPC).impact(entityId).run {
                        NpcLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn)
                    }

                override fun removeAll(entityId: Uuid) = deletion(EntityType.NPC).removeAll(entityId)
            }
        return NpcUseCases(
            create = create,
            get = GetNpc(npcRepository),
            list = ListNpcs(npcRepository),
            update =
                UpdateNpc(
                    npcRepository,
                    indexer,
                    frequentedNames,
                    npcOrganizationNames,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                ),
            roleSuggestions = SuggestNpcRoles(npcRoles),
            createAtLocation =
                CreateNpcAtLocation(
                    create,
                    NpcLocationLinker { npcId, locationId -> links.addFrequents(npcId, locationId) },
                    transactions,
                ),
            rewriteText = RewriteNpcText(npcRepository, indexer, frequentedNames, npcOrganizationNames, transactions),
            delete = DeleteNpc(npcRepository, deletionLinks, NpcDocumentRemover(remover(EntityType.NPC)), transactions),
            deletionImpact = NpcDeletionImpact(npcRepository, deletionLinks),
            setPortrait = SetNpcPortrait(npcRepository, NpcPortraitImages { imageExists(it) }, transactions),
            removePortrait = RemoveNpcPortrait(npcRepository, transactions),
        )
    }

    private fun pcUseCases(clock: Clock): PcUseCases {
        val indexer = PcSearchIndexer(indexEntity)
        val mentions = PcTextMentions { id, field, text -> sync(EntityType.PC, id, field, text) }
        val entityRenamed = PcEntityRenamed { renamed(EntityType.PC, it) }
        val deletionLinks =
            object : PcDeletionLinks {
                override fun ties(entityId: Uuid) =
                    deletion(EntityType.PC).impact(entityId).run {
                        PcLinkTies(memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn)
                    }

                override fun removeAll(entityId: Uuid) = deletion(EntityType.PC).removeAll(entityId)
            }
        return PcUseCases(
            create = CreatePc(pcRepository, indexer, mentions, transactions, clock),
            get = GetPc(pcRepository),
            list = ListPcs(pcRepository),
            update =
                UpdatePc(
                    pcRepository,
                    indexer,
                    pcOrganizationNames,
                    pcLocationNames,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                ),
            rewriteText = RewritePcText(pcRepository, indexer, pcOrganizationNames, pcLocationNames, transactions),
            roleSuggestions = SuggestPcRoles(pcRoles),
            delete =
                DeletePc(
                    pcRepository,
                    deletionLinks,
                    pcCopies,
                    PcDocumentRemover(remover(EntityType.PC)),
                    transactions,
                ),
            deletionImpact = PcDeletionImpact(pcRepository, deletionLinks, pcCopies),
            setPortrait = SetPcPortrait(pcRepository, PcPortraitImages { imageExists(it) }, transactions),
            removePortrait = RemovePcPortrait(pcRepository, transactions),
        )
    }

    private fun organizationUseCases(clock: Clock): OrganizationUseCases {
        val indexer = OrganizationSearchIndexer(indexEntity)
        val reindexMembers =
            OrganizationRenamed { organizationId ->
                links.membersOfOrganization(organizationId).forEach { reindexer.reindex(it.member.ref) }
            }
        val mentions = OrganizationTextMentions { id, field, text -> sync(EntityType.ORGANIZATION, id, field, text) }
        val entityRenamed = OrganizationEntityRenamed { renamed(EntityType.ORGANIZATION, it) }
        val deletionLinks =
            object : OrganizationDeletionLinks {
                override fun ties(entityId: Uuid) =
                    deletion(EntityType.ORGANIZATION).impact(entityId).run {
                        OrganizationLinkTies(
                            memberships,
                            attitudes,
                            frequents,
                            operatesIn,
                            about,
                            highlights,
                            mentionedIn,
                        )
                    }

                override fun removeAll(entityId: Uuid) = deletion(EntityType.ORGANIZATION).removeAll(entityId)
            }
        return OrganizationUseCases(
            create = CreateOrganization(organizationRepository, indexer, blockText, mentions, transactions, clock),
            get = GetOrganization(organizationRepository),
            list = ListOrganizations(organizationRepository),
            update =
                UpdateOrganization(
                    organizationRepository,
                    indexer,
                    blockText,
                    reindexMembers,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                ),
            typeSuggestions = SuggestOrganizationTypes(organizationRepository),
            rewriteText = RewriteOrganizationText(organizationRepository, indexer, blockText, transactions),
            delete =
                DeleteOrganization(
                    organizationRepository,
                    deletionLinks,
                    sourceKnowledge,
                    OrganizationDocumentRemover(remover(EntityType.ORGANIZATION)),
                    transactions,
                ),
            deletionImpact = OrganizationDeletionImpact(organizationRepository, deletionLinks, sourceKnowledge),
        )
    }

    private fun conceptUseCases(clock: Clock): WorldConceptUseCases {
        val indexer = WorldConceptSearchIndexer(indexEntity)
        val mentions = ConceptTextMentions { id, field, text -> sync(EntityType.WORLD_CONCEPT, id, field, text) }
        val entityRenamed = ConceptEntityRenamed { renamed(EntityType.WORLD_CONCEPT, it) }
        val deletionLinks =
            object : WorldConceptDeletionLinks {
                override fun ties(entityId: Uuid) =
                    deletion(EntityType.WORLD_CONCEPT).impact(entityId).run {
                        WorldConceptLinkTies(mentionedIn = mentionedIn, informationItems = about)
                    }

                override fun removeAll(entityId: Uuid) = deletion(EntityType.WORLD_CONCEPT).removeAll(entityId)
            }
        return WorldConceptUseCases(
            create = CreateWorldConcept(conceptRepository, indexer, blockText, mentions, transactions, clock),
            get = GetWorldConcept(conceptRepository),
            list = ListWorldConcepts(conceptRepository),
            update =
                UpdateWorldConcept(
                    conceptRepository,
                    indexer,
                    blockText,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                ),
            typeSuggestions = SuggestWorldConceptTypes(conceptRepository),
            rewriteText = RewriteWorldConceptText(conceptRepository, indexer, blockText, transactions),
            delete =
                DeleteWorldConcept(
                    conceptRepository,
                    deletionLinks,
                    sourceKnowledge,
                    WorldConceptDocumentRemover(remover(EntityType.WORLD_CONCEPT)),
                    transactions,
                ),
            deletionImpact = WorldConceptDeletionImpact(conceptRepository, deletionLinks, sourceKnowledge),
        )
    }

    private fun informationUseCases(clock: Clock): InformationUseCases {
        val indexer = InfoItemIndexer(indexEntity, RemoveDocument(searchStore))
        val about = LinkedAbout { links }
        val mentions = InfoTextMentions { id, field, text -> sync(EntityType.INFORMATION, id, field, text) }
        val entityRenamed = InfoEntityRenamed { renamed(EntityType.INFORMATION, it) }
        val deletionLinks =
            object : InfoDeletionLinks {
                override fun ties(itemId: Uuid) =
                    deletion(EntityType.INFORMATION).impact(itemId).let {
                        InfoLinkTies(
                            it.memberships,
                            it.attitudes,
                            it.frequents,
                            it.operatesIn,
                            it.about,
                            it.highlights,
                            it.mentionedIn,
                        )
                    }

                override fun removeAll(itemId: Uuid) = deletion(EntityType.INFORMATION).removeAll(itemId)
            }
        return InformationUseCases(
            create = CreateInfoItem(infoItemRepository, indexer, about, plainText, mentions, transactions, clock),
            get = GetInfoItem(infoItemRepository, about, plainText),
            update =
                UpdateInfoItem(
                    infoItemRepository,
                    indexer,
                    about,
                    plainText,
                    mentions,
                    entityRenamed,
                    transactions,
                    clock,
                ),
            list = ListInfoItems(infoItemRepository, about, plainText),
            link = LinkAbout(infoItemRepository, about, transactions, clock),
            unlink = UnlinkAbout(infoItemRepository, about, transactions, clock),
            delete = DeleteInfoItem(infoItemRepository, indexer, deletionLinks, transactions),
            rewriteText = RewriteInfoText(infoItemRepository, indexer, plainText, entityRenamed, transactions),
            deletionImpact = InfoDeletionImpact(GetInfoItem(infoItemRepository, about, plainText), deletionLinks),
        )
    }
}

/** The link counts and the link removal of `links` for one entity type; every owner adapts them to its own types. */
internal class EntityDeletion(
    private val type: EntityType,
    private val counts: LinkCounts,
    private val removal: RemoveEntityLinks,
) {
    fun impact(id: Uuid): LinkImpact = counts(EntityRef(type, id))

    fun removeAll(id: Uuid) = removal(EntityRef(type, id))
}

/** The search index as `information` sees it. */
private class InfoItemIndexer(
    private val index: (SearchDocument) -> Unit,
    private val remove: RemoveDocument,
) : InfoSearchIndexer {
    override fun index(document: SearchDocument) = index.invoke(document)

    override fun remove(ref: EntityRef) = remove.invoke(ref)
}

/** The `ABOUT` links as `information` sees them, over the `links` use cases (ADR-0002: no feature imports another). */
private class LinkedAbout(
    private val linksProvider: () -> LinkUseCases,
) : AboutLinks {
    private val links get() = linksProvider()

    override fun add(
        itemId: Uuid,
        entityId: Uuid,
    ) = links.addAbout(itemId, entityId)

    override fun remove(
        itemId: Uuid,
        entityId: Uuid,
    ) = links.removeAbout(itemId, entityId)

    override fun targetsOf(itemIds: Collection<Uuid>) = links.aboutTargets(itemIds)

    override fun itemsAbout(entityId: Uuid) = links.aboutSources(entityId)
}

/** The repositories of the owners of long texts (the entities and the common knowledge blocks), for reading them. */
@Suppress("LongParameterList")
private class TextRepositories(
    val npcs: SqliteNpcRepository,
    val locations: SqliteLocationRepository,
    val pcs: SqlitePcRepository,
    val organizations: SqliteOrganizationRepository,
    val information: SqliteInfoItemRepository,
    val concepts: SqliteWorldConceptRepository,
    val classes: SqliteCharacterClassRepository,
    val blocks: BlockStore,
)

/**
 * The long texts of the five owners as `links` sees them (plan 007 section 2.3): reads go to the repositories and
 * writes to the `RewriteText` use cases, which keep `updatedAt` and reindex.
 */
private class OwnedTexts(
    private val services: CampaignServices,
    private val repositories: TextRepositories,
) : MentionedTexts {
    override fun read(
        source: EntityRef,
        field: MentionField,
    ): String? =
        if (field == MentionField.COMMON_KNOWLEDGE) {
            repositories.blocks.findBlock(source.id)?.text
        } else {
            readOwned(source, field)
        }

    private fun readOwned(
        source: EntityRef,
        field: MentionField,
    ): String? =
        when (source.type) {
            EntityType.NPC -> {
                repositories.npcs.find(source.id)?.let { textOf(field, it.description, MentionField.SECRET, it.secret) }
            }

            EntityType.LOCATION -> {
                repositories.locations.find(source.id)?.let {
                    textOf(field, it.description, MentionField.SECRET, it.secret)
                }
            }

            EntityType.ORGANIZATION -> {
                repositories.organizations.find(source.id)?.let {
                    textOf(field, it.description, MentionField.SECRET, it.secret)
                }
            }

            EntityType.WORLD_CONCEPT -> {
                repositories.concepts.find(source.id)?.let {
                    textOf(field, it.description, MentionField.SECRET, it.secret)
                }
            }

            EntityType.PC -> {
                repositories.pcs.find(source.id)?.let { textOf(field, it.description, MentionField.BONDS, it.bonds) }
            }

            EntityType.INFORMATION -> {
                repositories.information
                    .find(source.id)
                    ?.text
                    ?.takeIf { field == MentionField.TEXT }
            }

            EntityType.CHARACTER_CLASS -> {
                repositories.classes
                    .find(source.id)
                    ?.description
                    ?.takeIf { field == MentionField.DESCRIPTION }
            }
        }

    /** The description when [field] is that, [other] when it is [otherField], null for any other field. */
    private fun textOf(
        field: MentionField,
        description: String?,
        otherField: MentionField,
        other: String?,
    ): String? =
        when (field) {
            MentionField.DESCRIPTION -> description
            otherField -> other
            else -> null
        }

    override fun write(
        source: EntityRef,
        field: MentionField,
        markdown: String,
    ) {
        if (field == MentionField.COMMON_KNOWLEDGE) {
            services.knowledge.rewriteBlockText(source.id, markdown)
            return
        }
        when (source.type) {
            EntityType.NPC -> services.npcs.rewriteText(source.id, field, markdown)
            EntityType.LOCATION -> services.locations.rewriteText(source.id, field, markdown)
            EntityType.ORGANIZATION -> services.organizations.rewriteText(source.id, field, markdown)
            EntityType.WORLD_CONCEPT -> services.concepts.rewriteText(source.id, field, markdown)
            EntityType.PC -> services.playerCharacters.rewriteText(source.id, field, markdown)
            EntityType.INFORMATION -> services.information.rewriteText(source.id, field, markdown)
            EntityType.CHARACTER_CLASS -> services.characterClasses.rewriteText(source.id, field, markdown)
        }
    }
}
