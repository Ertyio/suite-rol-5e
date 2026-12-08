// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteTransactionRunner
import io.github.ertyio.suiterol.adapters.persistencesqlite.organizations.SqliteOrganizationRepository
import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.AddMember
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.MembershipChanged
import io.github.ertyio.suiterol.features.links.application.RelationsChanged
import io.github.ertyio.suiterol.features.links.application.RemoveMember
import io.github.ertyio.suiterol.features.organizations.application.CreateOrganization
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.organizations.application.OrganizationChanges
import io.github.ertyio.suiterol.features.organizations.application.OrganizationCommonKnowledge
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRenamed
import io.github.ertyio.suiterol.features.organizations.application.OrganizationSearchIndexer
import io.github.ertyio.suiterol.features.organizations.application.UpdateOrganization
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.organizations.application.EntityRenamed as OrganizationEntityRenamed
import io.github.ertyio.suiterol.features.organizations.application.TextMentions as OrganizationTextMentions

/** FR-023, ADR-0010: when reindexing fails, the membership or the rename that caused it is undone (real SQLite). */
class ReindexRollbackTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-reindex-rollback-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }
    private val failing = MembershipChanged { error("reindex failed") }

    @AfterTest
    fun closeAll() = databases.close()

    /** Knows every id as an NPC or an organization. */
    private object KnownEntities : EntityDirectory {
        private val known = setOf(EntityType.NPC, EntityType.ORGANIZATION)

        override fun summary(ref: EntityRef): EntitySummary? {
            if (ref.type !in known) return null
            return EntitySummary(ref, "Entity", null)
        }
    }

    @Test
    fun `a failing reindex leaves no membership`() =
        databases.withCampaign(campaign) { connection ->
            val links = SqliteLinkRepository(connection.database)
            val transactions = SqliteTransactionRunner(connection.database)
            val organization = Uuid.generateV7()
            val npc = Uuid.generateV7()

            assertFailsWith<IllegalStateException> {
                AddMember(
                    links,
                    KnownEntities,
                    transactions,
                    Clock.System,
                    failing,
                    RelationsChanged {
                        _,
                        _,
                        ->
                    },
                )(organization, npc)
            }

            assertEquals(null, links.find(LinkKind.MEMBER_OF, npc, organization))
        }

    @Test
    fun `a failing reindex keeps the membership being removed`() =
        databases.withCampaign(campaign) { connection ->
            val links = SqliteLinkRepository(connection.database)
            val transactions = SqliteTransactionRunner(connection.database)
            val organization = Uuid.generateV7()
            val npc = Uuid.generateV7()
            AddMember(
                links,
                KnownEntities,
                transactions,
                Clock.System,
                MembershipChanged {},
                RelationsChanged {
                    _,
                    _,
                    ->
                },
            )(
                organization,
                npc,
            )

            assertFailsWith<IllegalStateException> {
                RemoveMember(links, transactions, failing, RelationsChanged { _, _ -> })(organization, npc)
            }

            assertEquals(npc, links.find(LinkKind.MEMBER_OF, npc, organization)?.source?.id)
        }

    @Test
    fun `a failing reindex of the members keeps the old organization name`() =
        databases.withCampaign(campaign) { connection ->
            val organizations = SqliteOrganizationRepository(connection.database)
            val transactions = SqliteTransactionRunner(connection.database)
            val indexer = OrganizationSearchIndexer {}
            val create =
                CreateOrganization(
                    organizations,
                    indexer,
                    NoBlock,
                    OrganizationTextMentions {
                        _,
                        _,
                        text,
                        ->
                        text
                    },
                    transactions,
                    Clock.System,
                )
            val created = create(NewOrganization("Gremio"))
            val update =
                UpdateOrganization(
                    organizations,
                    indexer,
                    NoBlock,
                    OrganizationRenamed { error("reindex failed") },
                    OrganizationTextMentions { _, _, text -> text },
                    OrganizationEntityRenamed {},
                    transactions,
                    Clock.System,
                )

            assertFailsWith<IllegalStateException> {
                update(created.id, OrganizationChanges(name = Change.Set("Hermandad del Faro")))
            }

            assertEquals("Gremio", organizations.find(created.id)?.name)
        }

    private object NoBlock : OrganizationCommonKnowledge {
        override fun text(id: Uuid): String? = null

        override fun emphasis(id: Uuid): String? = null
    }
}
