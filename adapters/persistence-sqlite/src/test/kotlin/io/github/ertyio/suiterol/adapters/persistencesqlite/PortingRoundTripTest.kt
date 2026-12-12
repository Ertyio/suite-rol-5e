// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import io.github.ertyio.suiterol.adapters.persistencesqlite.characterclasses.SqliteCharacterClassRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.concepts.SqliteWorldConceptRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.information.SqliteInfoItemRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.items.SqliteItemRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.knowledge.SqliteKnowledgeRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteFreeRelationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.links.SqliteLinkRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.locations.SqliteLocationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.npcs.SqliteNpcRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.organizations.SqliteOrganizationRepository
import io.github.ertyio.suiterol.adapters.persistencesqlite.playercharacters.SqlitePcRepository
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassPorting
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptPorting
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import io.github.ertyio.suiterol.features.information.application.InfoItemPorting
import io.github.ertyio.suiterol.features.information.application.PlainText
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import io.github.ertyio.suiterol.features.items.application.ItemPorting
import io.github.ertyio.suiterol.features.items.domain.Item
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeDirectory
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgePorting
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeBlock
import io.github.ertyio.suiterol.features.knowledge.domain.CommonKnowledgeCopy
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeRoles
import io.github.ertyio.suiterol.features.links.application.LinksPorting
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.locations.application.LocationPorting
import io.github.ertyio.suiterol.features.locations.domain.Location
import io.github.ertyio.suiterol.features.npcs.application.NpcPorting
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import io.github.ertyio.suiterol.features.organizations.application.OrganizationPorting
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import io.github.ertyio.suiterol.features.playercharacters.application.PcPorting
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Spec 013 plan 2.2 over real SQLite databases: a campaign with every kind of data is exported by the contributors,
 * imported into a new campaign by the same contributors, and exported again; the parts must be the same (FR-022).
 */
private val knowledgeRoles =
    KnowledgeRoles(
        EntityType.entries.associateWith {
            when (it) {
                EntityType.ORGANIZATION, EntityType.LOCATION, EntityType.CHARACTER_CLASS, EntityType.WORLD_CONCEPT -> {
                    KnowledgeRole.SOURCE
                }

                EntityType.PC -> {
                    KnowledgeRole.HOLDER
                }

                EntityType.NPC, EntityType.INFORMATION, EntityType.ITEM -> {
                    KnowledgeRole.NONE
                }
            }
        },
    )

class PortingRoundTripTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-porting-test"))
    private val source = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val target = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }

    private val t = { n: Long -> Instant.fromEpochMilliseconds(1_700_000_000_000 + n * 1_000) }
    private val now = Instant.parse("2026-12-08T10:00:00Z")

    private val heria = CharacterClass(Uuid.generateV7(), "Herrera", t(1), t(2), "Trabajan el hierro")
    private val bardo = CharacterClass(Uuid.generateV7(), "Bardo", t(1), t(1))
    private val forjador = CharacterClass(Uuid.generateV7(), "Forjador de ecos", t(1), t(3), "Templan con canciones")
    private val costa =
        Location(
            Uuid.generateV7(),
            "Costa Rota",
            null,
            "La costa",
            listOf("región"),
            null,
            t(3),
            t(4),
            "Un faro oculto",
        )
    private val puerto =
        Location(Uuid.generateV7(), "Puerto", "viejo", "Un puerto", listOf("ciudad", "puerto"), costa.id, t(5), t(5))
    private val lengua =
        WorldConcept(Uuid.generateV7(), "Lengua de las Mareas", null, "Idioma", listOf("idioma"), "Clave", t(8), t(9))
    private val aguja =
        Item(
            Uuid.generateV7(),
            "Aguja del Alba",
            "de plata",
            "Una aguja",
            listOf("reliquia", "arma"),
            "Señala al faro",
            t(10),
            t(11),
        )
    private val gremio =
        Organization(Uuid.generateV7(), "Gremio", null, "Herreros", listOf("gremio"), "Contrabando", t(6), t(7))
    private val elira =
        Npc(
            id = Uuid.generateV7(),
            name = "Elira",
            disambiguator = "la herrera",
            description = "Forja espadas",
            motivations = "Quiere vengarse",
            roles = listOf("herrera", "espía"),
            createdAt = t(8),
            updatedAt = t(9),
            partyStance = PartyStance.FORMER_COMPANION,
            narrativeStatus = NarrativeStatus.WOUNDED,
            secret = "Es la hija del rey",
            portraitImageId = Uuid.generateV7(),
        )
    private val borin = Npc(Uuid.generateV7(), "Borin", null, null, null, emptyList(), t(10), t(10))
    private val lyra =
        PlayerCharacter(
            Uuid.generateV7(),
            "Lyra",
            null,
            "Marta",
            "Una exploradora",
            "Odia a @[Elira](entity:${elira.id})",
            active = false,
            createdAt = t(11),
            updatedAt = t(12),
            roles = listOf("mercenaria"),
            portraitImageId = Uuid.generateV7(),
        )
    private val tarn = PlayerCharacter(Uuid.generateV7(), "Tarn", null, null, null, null, true, t(13), t(13))
    private val rumor =
        InfoItem(Uuid.generateV7(), "Rumor del faro", "Dicen que el faro arde", true, true, t(14), t(15))
    private val untitled = InfoItem(Uuid.generateV7(), null, "Sin título pero con texto", false, false, t(16), t(16))
    private val gone = Uuid.generateV7()

    private val plain =
        object : PlainText {
            override fun convert(markdown: String): String = markdown

            override fun emphasis(markdown: String): String = ""
        }

    private fun directoryOf(vararg known: EntityRef) =
        KnowledgeDirectory { id -> known.firstOrNull { it.id == id }?.let { EntitySummary(it, "x") } }

    private fun contributors(
        connection: CampaignConnection,
        directory: KnowledgeDirectory,
    ): List<PortableContributor> =
        with(connection.database) {
            listOf(
                CharacterClassPorting(SqliteCharacterClassRepository(this)),
                LocationPorting(SqliteLocationRepository(this)),
                OrganizationPorting(SqliteOrganizationRepository(this)),
                NpcPorting(SqliteNpcRepository(this)),
                PcPorting(SqlitePcRepository(this)),
                InfoItemPorting(SqliteInfoItemRepository(this), plain),
                WorldConceptPorting(SqliteWorldConceptRepository(this)),
                ItemPorting(SqliteItemRepository(this)),
                LinksPorting(SqliteLinkRepository(this), SqliteFreeRelationRepository(this)),
                KnowledgePorting(SqliteKnowledgeRepository(this), directory, knowledgeRoles),
            )
        }

    private fun npc(npc: Npc) = EntityRef(EntityType.NPC, npc.id)

    private fun pc(pc: PlayerCharacter) = EntityRef(EntityType.PC, pc.id)

    private fun place(location: Location) = EntityRef(EntityType.LOCATION, location.id)

    private fun fill(connection: CampaignConnection) {
        fillEntities(connection.database)
        fillLinks(connection.database)
        fillKnowledge(connection.database)
    }

    private fun fillEntities(db: SuiteDatabase) {
        listOf(heria, bardo, forjador).forEach(SqliteCharacterClassRepository(db)::insert)
        SqliteLocationRepository(db).apply {
            insert(costa)
            insert(puerto)
        }
        SqliteOrganizationRepository(db).insert(gremio)
        SqliteWorldConceptRepository(db).insert(lengua)
        SqliteItemRepository(db).insert(aguja)
        SqliteNpcRepository(db).apply {
            insert(elira)
            setPortrait(elira.id, elira.portraitImageId)
            insert(borin)
        }
        SqlitePcRepository(db).apply {
            insert(lyra)
            setPortrait(lyra.id, lyra.portraitImageId)
            insert(tarn)
        }
        SqliteInfoItemRepository(db).apply {
            insert(rumor)
            insert(untitled)
        }
    }

    private fun fillLinks(db: SuiteDatabase) {
        val links = SqliteLinkRepository(db)
        var n = 20L

        fun link(
            kind: LinkKind,
            from: EntityRef,
            to: EntityRef,
            attitude: String? = null,
            note: String? = null,
        ) = Link(Uuid.generateV7(), kind, from, to, t(n++), attitude, note).also(links::insertIfAbsent)

        val org = EntityRef(EntityType.ORGANIZATION, gremio.id)
        link(LinkKind.FREQUENTS, npc(elira), place(puerto))
        link(LinkKind.FREQUENTS, npc(elira), place(costa))
        link(LinkKind.MEMBER_OF, npc(elira), org)
        link(LinkKind.HAS_CLASS, npc(elira), EntityRef(EntityType.CHARACTER_CLASS, heria.id))
        val attitude = link(LinkKind.ATTITUDE_TOWARDS, npc(elira), pc(lyra), "DISTRUSTS", "No se fía")
        link(LinkKind.ATTITUDE_TOWARDS, npc(borin), pc(lyra), "TRUSTS")
        val knows = link(LinkKind.FREQUENTS, pc(lyra), place(costa))
        link(LinkKind.MEMBER_OF, pc(lyra), org)
        link(LinkKind.HAS_CLASS, pc(lyra), EntityRef(EntityType.CHARACTER_CLASS, bardo.id))
        link(LinkKind.OPERATES_IN, org, place(costa))
        val forjadorRef = EntityRef(EntityType.CHARACTER_CLASS, forjador.id)
        link(LinkKind.SPECIALIZES, forjadorRef, EntityRef(EntityType.CHARACTER_CLASS, heria.id))
        link(LinkKind.SPECIALIZES, forjadorRef, EntityRef(EntityType.CHARACTER_CLASS, bardo.id))
        link(LinkKind.ABOUT, EntityRef(EntityType.INFORMATION, rumor.id), forjadorRef)
        link(LinkKind.ABOUT, EntityRef(EntityType.INFORMATION, rumor.id), pc(lyra))
        link(LinkKind.ABOUT, EntityRef(EntityType.INFORMATION, rumor.id), place(puerto))
        link(
            LinkKind.ABOUT,
            EntityRef(EntityType.INFORMATION, rumor.id),
            EntityRef(EntityType.WORLD_CONCEPT, lengua.id),
        )
        links.addHighlight(attitude.id, lyra.id, t(60))
        links.addHighlight(knows.id, lyra.id, t(61))
        fillRelations(db, links)
    }

    private fun fillRelations(
        db: SuiteDatabase,
        links: SqliteLinkRepository,
    ) {
        val relations = SqliteFreeRelationRepository(db)
        val rival =
            FreeRelation(
                Uuid.generateV7(),
                pc(lyra),
                npc(elira),
                "rival de",
                "rival de",
                listOf("rivalidad", "Amistad"),
                RelationValidity.PAST,
                draft = true,
                description = "Se pelearon\nen la plaza",
                highlighted = true,
                createdAt = t(70),
                updatedAt = t(71),
            )
        relations.insert(rival)
        relations.insert(
            FreeRelation(
                Uuid.generateV7(),
                npc(elira),
                npc(borin),
                "hermana de",
                null,
                emptyList(),
                RelationValidity.UNSPECIFIED,
                draft = false,
                description = null,
                highlighted = false,
                createdAt = t(72),
                updatedAt = t(72),
            ),
        )
        links.addHighlight(rival.id, lyra.id, t(62))
    }

    private fun fillKnowledge(db: SuiteDatabase) {
        val knowledge = SqliteKnowledgeRepository(db)
        knowledge.saveBlock(CommonKnowledgeBlock(place(costa), "Se sabe de @[Elira](entity:${elira.id})", t(80)))
        knowledge.saveBlock(
            CommonKnowledgeBlock(EntityRef(EntityType.CHARACTER_CLASS, heria.id), "Forjan", t(81)),
        )
        knowledge.saveBlock(
            CommonKnowledgeBlock(EntityRef(EntityType.WORLD_CONCEPT, lengua.id), "Se habla en la costa", t(84)),
        )
        knowledge.saveCopy(CommonKnowledgeCopy(lyra.id, place(costa), "Costa Rota", "Se sabe poco", t(82)))
        val deleted = EntityRef(EntityType.ORGANIZATION, gone)
        knowledge.saveCopy(CommonKnowledgeCopy(lyra.id, deleted, "Orden antigua", "Ya no existe", t(83)))
    }

    private fun exportAll(contributors: List<PortableContributor>): List<List<PortablePart>> =
        contributors.map {
            it.export()
        }

    @AfterTest
    fun closeAll() = databases.close()

    @Test
    fun `export, import into a new campaign and export again gives the same parts`() {
        val directory =
            directoryOf(
                EntityRef(EntityType.LOCATION, costa.id),
                EntityRef(EntityType.CHARACTER_CLASS, heria.id),
            )
        val exported =
            databases.withCampaign(source) { connection ->
                fill(connection)
                exportAll(contributors(connection, directory))
            }
        assertTrue(exported.all { it.isNotEmpty() })
        val reExported =
            databases.withCampaign(target) { connection ->
                val contributors = contributors(connection, directory)
                connection.database.transaction {
                    contributors.forEachIndexed { index, contributor -> contributor.import(exported[index], now) }
                }
                exportAll(contributors)
            }
        assertEquals(exported, reExported)
    }

    @Test
    fun `the imported campaign holds the same entities with the same ids and times`() {
        val directory = directoryOf(EntityRef(EntityType.LOCATION, costa.id))
        val parts =
            databases.withCampaign(source) { connection ->
                fill(connection)
                contributors(connection, directory).map { it.export() }
            }
        databases.withCampaign(target) { connection ->
            val contributors = contributors(connection, directory)
            contributors.forEachIndexed { index, contributor -> contributor.import(parts[index], now) }
            val db = connection.database
            assertEquals(elira, SqliteNpcRepository(db).find(elira.id))
            assertEquals(borin, SqliteNpcRepository(db).find(borin.id))
            assertEquals(lyra, SqlitePcRepository(db).find(lyra.id))
            assertEquals(puerto, SqliteLocationRepository(db).find(puerto.id))
            assertEquals(gremio, SqliteOrganizationRepository(db).find(gremio.id))
            assertEquals(lengua, SqliteWorldConceptRepository(db).find(lengua.id))
            assertEquals(aguja, SqliteItemRepository(db).find(aguja.id))
            assertEquals(rumor, SqliteInfoItemRepository(db).find(rumor.id))
            assertEquals(listOf(bardo, heria, forjador).toSet(), SqliteCharacterClassRepository(db).all().toSet())
            val copies = SqliteKnowledgeRepository(db).copiesOfPc(lyra.id)
            assertEquals(2, copies.size)
            assertEquals(
                "Ya no existe",
                copies.first { it.source.id == gone }.text,
            )
        }
    }

    @Test
    fun `specializations keep their ids, order and direction through the round trip`() {
        val directory = directoryOf()
        val parts =
            databases.withCampaign(source) { connection ->
                fill(connection)
                contributors(connection, directory).map { it.export() }
            }
        val original =
            databases.withCampaign(source) {
                SqliteLinkRepository(it.database).fromSource(LinkKind.SPECIALIZES, forjador.id)
            }
        databases.withCampaign(target) { connection ->
            val contributors = contributors(connection, directory)
            contributors.forEachIndexed { index, contributor -> contributor.import(parts[index], now) }
            val links = SqliteLinkRepository(connection.database)
            val imported = links.fromSource(LinkKind.SPECIALIZES, forjador.id)
            assertEquals(original.map { it.id }, imported.map { it.id })
            assertEquals(listOf(heria.id, bardo.id), imported.map { it.target.id })
            assertEquals(listOf(forjador.id to heria.id, forjador.id to bardo.id), links.specializationEdges())
            assertEquals(emptyList(), links.fromSource(LinkKind.SPECIALIZES, heria.id))
            assertEquals(
                "Templan con canciones",
                SqliteCharacterClassRepository(connection.database).find(forjador.id)?.description,
            )
        }
    }

    @Test
    fun `fixed links keep their order and relations keep their dates`() {
        val directory = directoryOf()
        val parts =
            databases.withCampaign(source) { connection ->
                fill(connection)
                contributors(connection, directory).map { it.export() }
            }
        databases.withCampaign(target) { connection ->
            val contributors = contributors(connection, directory)
            contributors.forEachIndexed { index, contributor -> contributor.import(parts[index], now) }
            val frequents = SqliteLinkRepository(connection.database).fromSource(LinkKind.FREQUENTS, elira.id)
            assertEquals(listOf(puerto.id, costa.id), frequents.map { it.target.id })
            assertTrue(frequents.zipWithNext().all { (a, b) -> a.createdAt < b.createdAt })
            val relation =
                SqliteFreeRelationRepository(connection.database).involving(lyra.id).single()
            assertEquals(t(70), relation.createdAt)
            assertEquals(t(71), relation.updatedAt)
            assertEquals(RelationValidity.PAST, relation.validity)
            assertEquals(listOf("rivalidad", "Amistad"), relation.categories)
        }
    }
}
