// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.search

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.adapters.persistencesqlite.longs
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.search.application.RelationIndexStore
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import io.github.ertyio.suiterol.features.search.domain.RelationDocument
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class SqliteRelationIndexStoreTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-relation-index-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withStore(block: (RelationIndexStore, () -> List<Long>) -> T): T =
        databases.withCampaign(campaign) {
            block(SqliteRelationIndexStore(it.database, it.driver)) {
                it.driver.longs("SELECT count(*) FROM relation_document") +
                    it.driver.longs("SELECT count(*) FROM relation_search")
            }
        }

    private val elira = Uuid.generateV7()
    private val varo = Uuid.generateV7()
    private val gremio = Uuid.generateV7()
    private val kael = Uuid.generateV7()

    @Suppress("LongParameterList")
    private fun doc(
        key: String,
        source: Uuid,
        target: Uuid,
        reading: String,
        inverse: String?,
        sourceName: String,
        targetName: String,
    ) = RelationDocument(key, source, target, reading, inverse, sourceName, targetName)

    private val brothers = doc("free-1", varo, elira, "hermano de", "hermana de", "Varo", "Elira")
    private val member = doc("link-1", elira, gremio, "miembro de", "tiene como miembro", "Elira", "Gremio")

    private fun words(vararg texts: String) = texts.map { listOf(TermAlternative(it, prefix = true)) }

    @Test
    fun `tells whether the index holds any document`() =
        withStore { store, _ ->
            assertEquals(true, store.isEmpty())
            store.replaceAll(listOf(brothers))
            assertEquals(false, store.isEmpty())
            store.removeInvolving(elira)
            assertEquals(true, store.isEmpty())
        }

    @Test
    fun `finds a relation by a reading and the name of an end, and by the other reading`() =
        withStore { store, _ ->
            store.replaceAll(listOf(brothers, member))
            assertEquals(listOf("free-1"), store.find(words("hermano", "elira"), 50).map { it.key })
            assertEquals(listOf("free-1"), store.find(words("hermano"), 50).map { it.key })
            assertEquals(listOf("link-1"), store.find(words("miembro", "gremio"), 50).map { it.key })
            assertEquals(listOf("link-1"), store.find(words("tiene", "como", "miembro"), 50).map { it.key })
        }

    @Test
    fun `a name alone finds no relation and every word must match some text`() =
        withStore { store, _ ->
            store.replaceAll(listOf(brothers, member))
            assertEquals(emptyList(), store.find(words("elira"), 50))
            assertEquals(emptyList(), store.find(words("elira", "gremio"), 50))
            assertEquals(emptyList(), store.find(words("hermano", "gremio"), 50))
            assertEquals(emptyList(), store.find(words("hermano", "zzz"), 50))
        }

    @Test
    fun `words match by prefix, ignoring case and accents`() =
        withStore { store, _ ->
            store.replaceAll(listOf(doc("t", elira, kael, "actitud hacia", "actitud de", "Élira", "Kael")))
            assertEquals(listOf("t"), store.find(words("act", "eli"), 50).map { it.key })
            assertEquals(listOf("t"), store.find(words("actitud", "elira"), 50).map { it.key })
            assertEquals(emptyList(), store.find(words("titud"), 50))
            assertEquals(
                emptyList(),
                store.find(listOf(listOf(TermAlternative("actit", prefix = false))), 50),
            )
        }

    @Test
    fun `fromTarget is true when the words match only the reading from the target, with that reading highlighted`() =
        withStore { store, _ ->
            store.replaceAll(listOf(brothers))
            val bySource = store.find(words("hermano", "elira"), 50).single()
            assertEquals(false, bySource.fromTarget)
            assertEquals(listOf(FragmentPart("hermano", true), FragmentPart(" de", false)), bySource.parts)
            val byTarget = store.find(words("hermana", "varo"), 50).single()
            assertEquals(true, byTarget.fromTarget)
            assertEquals(listOf(FragmentPart("hermana", true), FragmentPart(" de", false)), byTarget.parts)
            assertEquals(false, store.find(words("hermano", "hermana"), 50).single().fromTarget)
        }

    @Test
    fun `a free relation without an inverse reading is found by its label only`() =
        withStore { store, _ ->
            store.replaceAll(listOf(doc("f", elira, varo, "debe dinero a", null, "Elira", "Varo")))
            assertEquals(listOf("f"), store.find(words("debe", "varo"), 50).map { it.key })
            assertEquals(emptyList(), store.find(words("elira", "varo"), 50))
        }

    @Test
    fun `hits are ranked by relevance then by key and limited`() =
        withStore { store, _ ->
            store.replaceAll((1..5).map { doc("k$it", elira, varo, "amigo de", null, "Elira", "Varo") })
            assertEquals(listOf("k1", "k2", "k3"), store.find(words("amigo"), 3).map { it.key })
            assertEquals(emptyList(), store.find(words("amigo"), 0))
        }

    @Test
    fun `replaceBetween replaces the documents of the pair in either direction and no others`() =
        withStore { store, counts ->
            store.replaceAll(listOf(brothers, member, doc("free-2", elira, varo, "ama a", null, "Elira", "Varo")))
            store.replaceBetween(elira, varo, listOf(doc("free-3", elira, varo, "teme a", null, "Elira", "Varo")))
            assertEquals(listOf(2L, 2L), counts())
            assertEquals(listOf("free-3"), store.find(words("teme"), 50).map { it.key })
            assertEquals(emptyList(), store.find(words("hermano"), 50))
            assertEquals(listOf("link-1"), store.find(words("miembro"), 50).map { it.key })
            store.replaceBetween(varo, elira, emptyList())
            assertEquals(listOf(1L, 1L), counts())
        }

    @Test
    fun `replaceInvolving and removeInvolving reach every relation of the entity`() =
        withStore { store, counts ->
            store.replaceAll(
                listOf(brothers, member, doc("link-2", kael, gremio, "miembro de", null, "Kael", "Gremio")),
            )
            store.replaceInvolving(
                elira,
                listOf(doc("link-1", elira, gremio, "miembro de", null, "Elira Vance", "Gremio")),
            )
            assertEquals(listOf(2L, 2L), counts())
            assertEquals(listOf("link-1"), store.find(words("miembro", "vance"), 50).map { it.key })
            assertEquals(emptyList(), store.find(words("hermano"), 50))
            store.removeInvolving(gremio)
            assertEquals(listOf(0L, 0L), counts())
            assertEquals(emptyList(), store.find(words("miembro"), 50))
        }

    @Test
    fun `replaceAll drops everything and a document with a known key replaces the old one`() =
        withStore { store, counts ->
            store.replaceAll(listOf(brothers, member))
            store.replaceAll(listOf(member))
            assertEquals(listOf(1L, 1L), counts())
            store.replaceBetween(kael, varo, listOf(member.copy(sourceReading = "ex miembro de")))
            assertEquals(listOf(1L, 1L), counts())
            assertEquals(listOf("link-1"), store.find(words("ex"), 50).map { it.key })
            assertEquals(emptyList(), store.find(words("miembro", "elira"), 50).filter { it.key != "link-1" })
        }

    @Test
    fun `the relation index does not touch the entity index`() =
        withStore { store, _ ->
            store.replaceAll(listOf(brothers))
            val entities =
                databases.withCampaign(
                    campaign,
                ) { SqliteSearchIndexStore(it.database, it.driver, testSearchRules) }
            assertEquals(emptyList(), SearchEntities(entities, testSearchRules)("hermano"))
        }
}
