// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.search

import io.github.ertyio.suiterol.adapters.persistencesqlite.CampaignDatabases
import io.github.ertyio.suiterol.adapters.persistencesqlite.SqliteCampaignStorage
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.application.SearchIndexStore
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** [SearchEntities] seen as it was before relations: the entity results only. */
private class EntitiesOnly(
    private val search: SearchEntities,
) {
    operator fun invoke(query: String): List<EntityResult> = search(query).filterIsInstance<EntityResult>()
}

class SqliteSearchIndexStoreTest {
    private val databases = CampaignDatabases(Files.createTempDirectory("suite-search-test"))
    private val campaign = CampaignId.generate().also { SqliteCampaignStorage(databases).create(it) }

    @AfterTest
    fun closeAll() = databases.close()

    private fun <T> withStore(block: (SearchIndexStore) -> T): T =
        databases.withCampaign(campaign) { block(SqliteSearchIndexStore(it.database, it.driver, testSearchRules)) }

    private fun index(
        store: SearchIndexStore,
        type: EntityType,
        vararg fields: Pair<String, String>,
    ): EntityRef {
        val ref = EntityRef(type, Uuid.random())
        IndexDocument(store)(SearchDocument(ref, fields.map { SearchField(it.first, it.second, false) }))
        return ref
    }

    private fun prefix(vararg words: String) = words.map { listOf(TermAlternative(it, prefix = true)) }

    @Test
    fun `matches ignoring case and accents`() =
        withStore { store ->
            index(store, EntityType.LOCATION, "name" to "Bahía del Faro")
            index(store, EntityType.NPC, "name" to "Bahia Gris")
            for (text in listOf("bahia", "BAHÍA", "Bah")) {
                val names = store.find(prefix(text.lowercase()), setOf("name"), 50).map { it.name }
                assertEquals(setOf("Bahía del Faro", "Bahia Gris"), names.toSet(), text)
            }
        }

    @Test
    fun `every word must match some field of the entity`() =
        withStore { store ->
            index(store, EntityType.NPC, "name" to "Elira Vance")
            index(store, EntityType.NPC, "name" to "Elira Gris")
            assertEquals(listOf("Elira Vance"), store.find(prefix("elira", "van"), setOf("name"), 50).map { it.name })
        }

    @Test
    fun `words match in different fields and name and disambiguator count as the name group`() =
        withStore { store ->
            val nameGroup = setOf("name", "disambiguator")
            index(store, EntityType.NPC, "name" to "Elira")
            val withDisambiguator = index(store, EntityType.NPC, "name" to "Elira", "disambiguator" to "del puerto")
            val inText = index(store, EntityType.NPC, "name" to "Marea", "description" to "elira llega al puerto")
            val hits = store.find(prefix("elira", "puerto"), nameGroup, 50)
            assertEquals(listOf(withDisambiguator, inText), hits.map { it.ref })
            assertEquals("del puerto", hits[0].disambiguator)
            assertEquals("description", hits[1].field)
            index(store, EntityType.NPC, "name" to "Capitana Ines", "description" to "Navega con la marea alta")
            val ines = store.find(prefix("ines", "marea"), nameGroup, 50).single()
            assertEquals("description", ines.field)
            assertEquals(FragmentPart("marea", true), ines.parts.single { it.highlighted })
        }

    @Test
    fun `search ignores stop words unless the query has only stop words`() =
        withStore { store ->
            index(store, EntityType.LOCATION, "name" to "Bahía del Faro")
            index(store, EntityType.LOCATION, "name" to "El Lago Negro")
            val search = EntitiesOnly(SearchEntities(store, testSearchRules))
            assertEquals(listOf("Bahía del Faro"), search("el faro de la bahía").map { it.name })
            assertEquals(listOf("El Lago Negro"), search("el").map { it.name })
        }

    @Test
    fun `the name group comes first and the field is reported with highlighted parts`() =
        withStore { store ->
            index(store, EntityType.NPC, "name" to "Capitana Ines", "description" to "Navega con la marea alta")
            index(store, EntityType.LOCATION, "name" to "Marea Baja")
            val hits = store.find(prefix("marea"), setOf("name", "disambiguator"), 50)
            assertEquals(listOf("Marea Baja", "Capitana Ines"), hits.map { it.name })
            assertEquals("name", hits[0].field)
            assertEquals("description", hits[1].field)
            val expected = listOf(FragmentPart("Navega con la ", false), FragmentPart("marea", true))
            assertEquals(expected + FragmentPart(" alta", false), hits[1].parts)
        }

    @Test
    fun `the disambiguator belongs to the name group and is returned with the name`() =
        withStore { store ->
            index(store, EntityType.NPC, "name" to "Elira")
            index(store, EntityType.NPC, "name" to "Elira", "disambiguator" to "del puerto")
            val hits = store.find(prefix("puerto"), setOf("name", "disambiguator"), 50)
            assertEquals(1, hits.size)
            assertEquals("disambiguator", hits[0].field)
            assertEquals("del puerto", hits[0].disambiguator)
            assertEquals("Elira", hits[0].name)
        }

    @Test
    fun `replacing a document drops the old values and remove deletes it`() =
        withStore { store ->
            val ref = index(store, EntityType.NPC, "name" to "Elira")
            IndexDocument(store)(SearchDocument(ref, listOf(SearchField("name", "Marla", false))))
            assertEquals(emptyList(), store.find(prefix("elira"), setOf("name"), 50))
            assertEquals(listOf(ref), store.find(prefix("marla"), setOf("name"), 50).map { it.ref })
            store.remove(ref)
            assertEquals(emptyList(), store.find(prefix("marla"), setOf("name"), 50))
        }

    @Test
    fun `exact alternatives do not match longer words and the limit is respected`() =
        withStore { store ->
            repeat(5) { index(store, EntityType.NPC, "name" to "Marinero $it") }
            index(store, EntityType.NPC, "name" to "Marta")
            val exactOnly = listOf(listOf(TermAlternative("mart", prefix = false)))
            assertEquals(emptyList(), store.find(exactOnly, setOf("name"), 50))
            assertEquals(3, store.find(prefix("marinero"), setOf("name"), 3).size)
        }

    @Test
    fun `vocabulary lists folded terms of at least the length`() =
        withStore { store ->
            index(store, EntityType.NPC, "name" to "Élira Ana")
            assertEquals(listOf("elira"), store.vocabulary(4))
            assertEquals(listOf("ana", "elira"), store.vocabulary(1))
        }

    @Test
    fun `search finds misspelled names after the exact ones and marks them`() =
        withStore { store ->
            index(store, EntityType.NPC, "name" to "Mara")
            index(store, EntityType.NPC, "name" to "Marta")
            index(store, EntityType.LOCATION, "name" to "Puerto Gris", "description" to "Puerto de pescadores")
            val search = EntitiesOnly(SearchEntities(store, testSearchRules))
            assertEquals(listOf("Marta" to false, "Mara" to true), search("Marta").map { it.name to it.approximate })
            val byText = search("pescaderes").single()
            assertEquals("description", byText.matchedField)
            assertEquals(true, byText.approximate)
            assertEquals(FragmentPart("pescadores", true), byText.fragment!!.single { it.highlighted })
            assertNull(search("Alria").firstOrNull())
        }

    @Test
    fun `indexes secret fields outside the name group and filters by type before the limit`() =
        withStore { store ->
            repeat(3) { index(store, EntityType.NPC, "name" to "Marinero $it") }
            val place = index(store, EntityType.LOCATION, "name" to "Muelle marinero")
            val spy = EntityRef(EntityType.NPC, Uuid.random())
            IndexDocument(store)(
                SearchDocument(
                    spy,
                    listOf(SearchField("name", "Elira", false), SearchField("secret", "Conoce a Bran", true)),
                ),
            )
            index(store, EntityType.NPC, "name" to "Bran")
            val hits = store.find(prefix("bran"), setOf("name", "disambiguator"), 50)
            assertEquals(listOf("Bran", "Elira"), hits.map { it.name })
            assertEquals("secret", hits[1].field)
            val places = setOf(EntityType.LOCATION)
            assertEquals(listOf(place), store.find(prefix("marinero"), setOf("name"), 1, places).map { it.ref })
            assertEquals(
                emptyList(),
                store.find(prefix("bran"), setOf("name"), 50, setOf(EntityType.LOCATION)),
            )
            val both = setOf(EntityType.NPC, EntityType.LOCATION)
            assertEquals(3, store.find(prefix("marinero"), setOf("name"), 3, both).size)
        }

    @Test
    fun `information items without a strong match come last, before the limit`() =
        withStore { store ->
            repeat(3) { index(store, EntityType.INFORMATION, "text" to "tesoro numero $it") }
            val bold = index(store, EntityType.INFORMATION, "text" to "un tesoro escondido", "emphasis" to "tesoro")
            val bran = index(store, EntityType.NPC, "name" to "Bran", "description" to "guarda el tesoro")
            val hits = store.find(prefix("tesoro"), setOf("name", "disambiguator"), 2)
            assertEquals(setOf(bold, bran), hits.map { it.ref }.toSet())
        }

    @Test
    fun `a result matching only in a block is weak and comes last, before the limit`() =
        withStore { store ->
            repeat(3) {
                index(
                    store,
                    EntityType.ORGANIZATION,
                    "name" to "Gremio $it",
                    "commonKnowledge" to "saben del faro",
                )
            }
            val bold =
                index(
                    store,
                    EntityType.LOCATION,
                    "name" to "Puerto",
                    "commonKnowledge" to "el faro viejo",
                    "commonKnowledgeEmphasis" to "faro",
                )
            val described = index(store, EntityType.LOCATION, "name" to "Cabo", "description" to "un faro lejano")
            val nameOnly = setOf("name", "disambiguator")
            val hits = store.find(prefix("faro"), nameOnly, 2)
            assertEquals(setOf(bold, described), hits.map { it.ref }.toSet())
            assertEquals(listOf(false, false), hits.map { it.weak })
            val all = store.find(prefix("faro"), nameOnly, 10)
            assertEquals(listOf(false, false, true, true, true), all.map { it.weak })
            assertEquals("commonKnowledge", all.last().field)
            val boldHit = all.single { it.ref == bold }
            assertEquals("commonKnowledge", boldHit.field)
        }

    @Test
    fun `an information text and a class block are both weak`() =
        withStore { store ->
            val note = index(store, EntityType.INFORMATION, "text" to "el faro")
            val trade = index(store, EntityType.CHARACTER_CLASS, "name" to "Farero", "commonKnowledge" to "el faro")
            val hits = store.find(prefix("faro"), setOf("name"), 10)
            assertEquals(setOf(note, trade), hits.map { it.ref }.toSet())
            assertEquals(listOf(true, true), hits.map { it.weak })
        }

    @Test
    fun `removing a field leaves no row of it and keeps the other fields`() =
        withStore { store ->
            val sister = index(store, EntityType.NPC, "name" to "Elira", "relations" to "hermana de")
            val other = index(store, EntityType.NPC, "name" to "Varo", "description" to "una hermana lejana")
            assertEquals(setOf(sister, other), store.find(prefix("hermana"), setOf("name"), 50).map { it.ref }.toSet())
            store.removeField("relations")
            assertEquals(listOf(other), store.find(prefix("hermana"), setOf("name"), 50).map { it.ref })
            assertEquals(listOf(sister), store.find(prefix("elira"), setOf("name"), 50).map { it.ref })
        }

    // Aliases (spec 017 FR-004, FR-005, FR-008)

    private val nameGroup = setOf("name", "disambiguator")
    private val aliasFields = setOf("alias", "secretAlias")

    /** An organization whose [aliases] are also inside the text they come from, as the indexer writes them. */
    private fun indexAliased(
        store: SearchIndexStore,
        name: String,
        description: String,
        vararg aliases: Pair<String, String>,
    ): EntityRef {
        val ref = EntityRef(EntityType.ORGANIZATION, Uuid.random())
        val publicAliases = aliases.filter { it.first == "alias" }.joinToString(" ") { it.second }
        val fields =
            listOf(SearchField("name", name, false), SearchField("description", "$description $publicAliases", false)) +
                aliases.map { SearchField(it.first, it.second, it.first == "secretAlias") } +
                aliases.filter { it.first == "secretAlias" }.map { SearchField("secret", it.second, true) }
        IndexDocument(store)(SearchDocument(ref, fields))
        return ref
    }

    @Test
    fun `an alias in which every word matches ranks with the names and is the hit`() =
        withStore { store ->
            val inText =
                index(
                    store,
                    EntityType.ORGANIZATION,
                    "name" to "Otra",
                    "description" to "la hermandad del faro",
                )
            val aliased = indexAliased(store, "Gremio", "Es la Hermandad", "alias" to "la Hermandad")
            val hits = store.find(prefix("hermandad"), nameGroup, 50, aliasFields = aliasFields)
            assertEquals(listOf(aliased, inText), hits.map { it.ref })
            assertEquals("alias", hits.first().field)
            assertEquals(listOf(FragmentPart("la ", false), FragmentPart("Hermandad", true)), hits.first().parts)
            assertEquals(false, hits.first().weak)
        }

    @Test
    fun `the words must match in one single alias row, not across two`() =
        withStore { store ->
            val split =
                indexAliased(
                    store,
                    "Gremio",
                    "la hermandad y el faro",
                    "alias" to "la Hermandad",
                    "alias" to "el Faro",
                )
            val hit = store.find(prefix("hermandad", "faro"), nameGroup, 50, aliasFields = aliasFields).single()
            assertEquals(split, hit.ref)
            assertEquals("description", hit.field)
            val single = indexAliased(store, "Otro", "la hermandad del faro", "alias" to "Hermandad del Faro")
            val hits = store.find(prefix("hermandad", "faro"), nameGroup, 50, aliasFields = aliasFields)
            assertEquals(listOf(single, split), hits.map { it.ref })
            assertEquals("alias", hits.first().field)
        }

    @Test
    fun `a match by name wins over the alias of the same entity`() =
        withStore { store ->
            indexAliased(store, "Hermandad", "Es la Hermandad", "alias" to "la Hermandad")
            val hit = store.find(prefix("hermandad"), nameGroup, 50, aliasFields = aliasFields).single()
            assertEquals("name", hit.field)
        }

    @Test
    fun `a secret alias is a hit with its own field and a text hit never reports an alias row`() =
        withStore { store ->
            val secret = indexAliased(store, "Gremio", "Nada", "secretAlias" to "los Cuervos")
            val mixed = indexAliased(store, "Mixto", "los pájaros", "alias" to "cuervos mansos")
            val hits = store.find(prefix("cuervos"), nameGroup, 50, aliasFields = aliasFields)
            assertEquals(setOf(secret, mixed), hits.map { it.ref }.toSet())
            assertEquals("secretAlias", hits.first { it.ref == secret }.field)
            val across = store.find(prefix("pajaros", "cuervos"), nameGroup, 50, aliasFields = aliasFields)
            assertEquals(listOf(mixed), across.map { it.ref })
            assertEquals("description", across.single().field)
        }

    @Test
    fun `entities without alias rows rank as before whatever aliasFields says`() =
        withStore { store ->
            index(store, EntityType.NPC, "name" to "Elira", "description" to "habla del puerto")
            index(store, EntityType.NPC, "name" to "Marea", "description" to "elira llega al puerto")
            val without = store.find(prefix("elira", "puerto"), nameGroup, 50)
            val with = store.find(prefix("elira", "puerto"), nameGroup, 50, aliasFields = aliasFields)
            assertEquals(
                without.map { Triple(it.ref, it.field, it.parts) },
                with.map { Triple(it.ref, it.field, it.parts) },
            )
        }

    @Test
    fun `two entities with the same alias are both found`() =
        withStore { store ->
            val a = indexAliased(store, "Gremio", "x", "alias" to "el Faro")
            val b = indexAliased(store, "Torre", "y", "alias" to "el Faro")
            val hits = store.find(prefix("faro"), nameGroup, 50, aliasFields = aliasFields)
            assertEquals(setOf(a, b), hits.map { it.ref }.toSet())
        }

    @Test
    fun `only keeps the entities with those ids before the limit`() =
        withStore { store ->
            val refs = List(4) { index(store, EntityType.NPC, "name" to "Herrero $it") }
            val wanted = refs.last()
            assertEquals(
                listOf(wanted),
                store.find(prefix("herrero"), setOf("name"), 1, only = setOf(wanted.id)).map { it.ref },
            )
            assertEquals(emptyList(), store.find(prefix("herrero"), setOf("name"), 50, only = emptySet()))
            assertEquals(4, store.find(prefix("herrero"), setOf("name"), 50, only = null).size)
        }
}
