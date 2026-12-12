// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.PlainText
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** Spec 017 FR-004-FR-008: aliases are indexed as rows and ranked with the names. */
class AliasSearchTest {
    private val store = FakeStore()
    private val stripBold = PlainText { it.replace("**", "") }
    private val index = IndexDocument(store, stripBold)
    private val search = EntitiesOnly(SearchEntities(store, testRules))

    private fun add(
        name: String,
        description: String? = null,
        secret: String? = null,
    ): EntityRef {
        val ref = EntityRef(EntityType.ORGANIZATION, Uuid.random())
        val fields =
            listOfNotNull(
                SearchField("name", name, false),
                description?.let { SearchField("description", it, false, markdown = true) },
                secret?.let { SearchField("secret", it, true, markdown = true) },
            )
        index(SearchDocument(ref, fields))
        return ref
    }

    @Test
    fun `indexing adds one alias row per mark, the secret ones as secret rows`() {
        val ref = add("Gremio", "Son [la **Hermandad**]{.alias} o [el Gremio Gris]{.alias}", "[los Cuervos]{.alias}")
        val fields = store.documents.getValue(ref)
        assertEquals(
            listOf("alias" to "la Hermandad", "alias" to "el Gremio Gris", "secretAlias" to "los Cuervos"),
            fields.filter { it.key.endsWith("lias", ignoreCase = true) }.map { it.key to it.text },
        )
        assertEquals(listOf(false, false, true), fields.filter { it.key.contains("lias") }.map { it.secret })
    }

    @Test
    fun `a text without alias marks and bold alone get no alias row`() {
        val ref = add("Gremio", "Hay **negrita** y [web](https://example.com)")
        assertEquals(listOf("name", "description"), store.documents.getValue(ref).map { it.key })
    }

    @Test
    fun `an alias match is a result with the alias, ranked with the names, once per entity`() {
        val text = add("Gremio de Puerto", "Es [la Hermandad]{.alias}")
        add("Otra", "habla de la hermandad del puerto")
        val results = search("hermandad")
        assertEquals(text, results.first().ref)
        assertEquals("la Hermandad", results.first().alias)
        assertNull(results.first().matchedField)
        assertNull(results.first().fragment)
        assertEquals(1, results.count { it.ref == text })
    }

    @Test
    fun `a secret alias is marked as secret`() {
        add("Gremio", secret = "[los Cuervos]{.alias}")
        val result = search("cuervos").single()
        assertEquals("los Cuervos", result.alias)
        assertEquals("secret", result.matchedField)
    }

    @Test
    fun `the match by name wins over the alias and carries no alias`() {
        add("Hermandad", "Es [la Hermandad]{.alias}")
        val result = search("hermandad").single()
        assertNull(result.alias)
        assertNull(result.matchedField)
    }

    @Test
    fun `at gives the entities whose alias starts with the typed text, once and by name when both match`() {
        val byAlias = add("Gremio", "Es [la Hermandad]{.alias}")
        val both = add("Hermandad del Faro", "Es [la Hermandad]{.alias}")
        val inside = add("Otro", "Es [la gran Hermandad]{.alias}")
        val results = search("la herm", namesOnly = true)
        assertEquals(setOf(byAlias, both), results.map { it.ref }.toSet())
        assertEquals(setOf(byAlias, both), search("herm", namesOnly = true).map { it.ref }.toSet())
        assertEquals(listOf(both), search("hermandad", namesOnly = true).map { it.ref }.filter { it == both })
        assertNull(search("hermandad", namesOnly = true).first { it.ref == both }.alias)
        assertEquals(setOf(inside), search("gran", namesOnly = true).map { it.ref }.toSet())
    }

    @Test
    fun `two entities with the same alias are both shown`() {
        val a = add("Gremio", "[el Faro]{.alias}")
        val b = add("Torre", "[el Faro]{.alias}")
        assertEquals(setOf(a, b), search("faro").map { it.ref }.toSet())
        assertEquals(listOf("el Faro", "el Faro"), search("faro").map { it.alias })
    }
}
