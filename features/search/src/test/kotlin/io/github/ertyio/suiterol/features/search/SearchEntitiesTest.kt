// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.IndexDocument
import io.github.ertyio.suiterol.features.search.application.IndexHit
import io.github.ertyio.suiterol.features.search.application.MAX_RESULTS
import io.github.ertyio.suiterol.features.search.application.SearchEntities
import io.github.ertyio.suiterol.features.search.application.SearchIndexStore
import io.github.ertyio.suiterol.features.search.application.TermAlternative
import io.github.ertyio.suiterol.features.search.domain.FragmentPart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

/** [SearchEntities] seen as it was before relations: the entity results only. */
internal class EntitiesOnly(
    private val search: SearchEntities,
) {
    @Suppress("LongParameterList")
    operator fun invoke(
        query: String,
        types: Set<EntityType> = emptySet(),
        limit: Int = MAX_RESULTS,
        namesOnly: Boolean = false,
        exclude: Uuid? = null,
        only: Set<Uuid>? = null,
    ): List<EntityResult> =
        search(query, types, limit, namesOnly, exclude, only = only).filterIsInstance<EntityResult>()
}

/** A store over a list of documents: a word matches by prefix or exactly, per field, ignoring case. */
internal class FakeStore : SearchIndexStore {
    val documents = mutableMapOf<EntityRef, List<SearchField>>()
    val findCalls = mutableListOf<List<List<TermAlternative>>>()

    override fun replace(document: SearchDocument) {
        documents[document.ref] = document.fields
    }

    override fun remove(ref: EntityRef) {
        documents.remove(ref)
    }

    override fun removeField(field: String) {
        documents.replaceAll { _, fields -> fields.filter { it.key != field } }
    }

    @Suppress("CyclomaticComplexMethod")
    override fun find(
        words: List<List<TermAlternative>>,
        nameFields: Set<String>,
        limit: Int,
        types: Set<EntityType>,
        aliasFields: Set<String>,
        only: Set<Uuid>?,
    ): List<IndexHit> {
        findCalls += words
        val hits =
            documents.mapNotNull { (ref, fields) ->
                if (types.isNotEmpty() && ref.type !in types) return@mapNotNull null
                if (only != null && ref.id !in only) return@mapNotNull null

                fun rowFor(alternatives: List<TermAlternative>) =
                    fields.filter { field ->
                        val tokens = field.text.lowercase().split(" ")
                        alternatives.any { a -> tokens.any { matches(a, it) } }
                    }
                val perWord = words.map { rowFor(it) }
                if (perWord.any { it.isEmpty() }) return@mapNotNull null
                val allInName = perWord.all { rows -> rows.any { it.key in nameFields } }
                val aliasRow =
                    perWord
                        .first()
                        .filter { it.key in aliasFields }
                        .firstOrNull { row -> perWord.all { rows -> row in rows } }
                val row =
                    if (allInName) {
                        perWord[0].first { it.key in nameFields }
                    } else if (aliasRow != null) {
                        aliasRow
                    } else {
                        perWord.flatten().let { rows ->
                            rows.firstOrNull { it.key !in nameFields && it.key != "emphasis" && it.key !in aliasFields }
                                ?: rows.first { it.key !in nameFields }
                        }
                    }
                val strong = perWord.flatten().any { it.key in nameFields || it.key == "emphasis" }
                val name = fields.firstOrNull { it.key == "name" }?.text.orEmpty()
                val disambiguator = fields.firstOrNull { it.key == "disambiguator" }?.text
                IndexHit(
                    ref,
                    name,
                    disambiguator,
                    row.key,
                    listOf(FragmentPart(row.text, true)),
                    strong,
                    weak = ref.type == EntityType.INFORMATION && !strong,
                )
            }
        return hits
            .sortedWith(
                compareBy(
                    { it.ref.type == EntityType.INFORMATION && !it.strong },
                    { it.field !in nameFields && it.field !in aliasFields },
                ),
            ).take(limit)
    }

    private fun matches(
        alternative: TermAlternative,
        token: String,
    ) = if (alternative.prefix) token.startsWith(alternative.term) else token == alternative.term

    override fun vocabulary(minLength: Int): List<String> =
        documents.values
            .flatten()
            .flatMap { it.text.lowercase().split(" ") }
            .filter { it.length >= minLength }
            .distinct()
}

class SearchEntitiesTest {
    private val store = FakeStore()
    private val index = IndexDocument(store)
    private val search = EntitiesOnly(SearchEntities(store, testRules))

    private fun add(
        name: String,
        description: String? = null,
        disambiguator: String? = null,
        secret: String? = null,
    ): EntityRef {
        val ref = EntityRef(EntityType.NPC, Uuid.random())
        val fields =
            listOfNotNull(
                SearchField("name", name, false),
                disambiguator?.let { SearchField("disambiguator", it, false) },
                description?.let { SearchField("description", it, false) },
                secret?.let { SearchField("secret", it, true) },
            )
        index(SearchDocument(ref, fields))
        return ref
    }

    @Test
    fun `an empty or symbol-only query returns nothing and does not touch the store`() {
        add("Elira")
        assertEquals(emptyList(), search("  "))
        assertEquals(emptyList(), search("?!"))
        assertEquals(0, store.findCalls.size)
    }

    @Test
    fun `a name match has no field and no fragment, a text match has both`() {
        add("Elira", description = "mercader")
        val byName = search("eli").single()
        assertNull(byName.matchedField)
        assertNull(byName.fragment)
        assertEquals(false, byName.approximate)
        val byText = search("merca").single()
        assertEquals("description", byText.matchedField)
        assertEquals(listOf(FragmentPart("mercader", true)), byText.fragment)
    }

    @Test
    fun `secret fields are indexed and blank fields are not`() {
        val ref = add("Elira", description = " ", secret = "traidora")
        assertEquals(listOf("name", "secret"), store.documents.getValue(ref).map { it.key })
    }

    @Test
    fun `a secret match is never a name match and comes after name matches`() {
        add("Elira", secret = "conoce a bran")
        add("Bran")
        val results = search("bran")
        assertEquals(listOf("Bran", "Elira"), results.map { it.name })
        assertNull(results[0].matchedField)
        assertEquals("secret", results[1].matchedField)
    }

    @Test
    fun `the type filter keeps only the chosen types, also for approximate matches`() {
        add("Elira")
        val location = EntityRef(EntityType.LOCATION, Uuid.random())
        index(SearchDocument(location, listOf(SearchField("name", "Elira", false))))
        val other = EntityRef(EntityType.LOCATION, Uuid.random())
        index(SearchDocument(other, listOf(SearchField("name", "Elora", false))))
        assertEquals(listOf(location), search("elira", setOf(EntityType.LOCATION)).take(1).map { it.ref })
        assertEquals(listOf(location, other), search("elira", setOf(EntityType.LOCATION)).map { it.ref })
        assertEquals(3, search("elira", setOf(EntityType.NPC, EntityType.LOCATION)).size)
    }

    @Test
    fun `only keeps the entities with those ids before the limit, approximate matches included`() {
        val kept = add("Elira")
        val near = add("Elora")
        repeat(3) { add("Elira $it") }
        assertEquals(listOf(kept), search("elira", only = setOf(kept.id)).map { it.ref })
        assertEquals(listOf(kept, near), search("elira", limit = 2, only = setOf(kept.id, near.id)).map { it.ref })
        assertEquals(emptyList(), search("elira", only = emptySet()))
    }

    @Test
    fun `the type filter applies before the limit`() {
        repeat(3) { add("Marinero $it") }
        val location = EntityRef(EntityType.LOCATION, Uuid.random())
        index(SearchDocument(location, listOf(SearchField("name", "Muelle marinero", false))))
        assertEquals(listOf(location), search("marinero", setOf(EntityType.LOCATION), limit = 1).map { it.ref })
    }

    @Test
    fun `approximate results come after exact ones and are marked`() {
        add("Mara")
        add("Marta")
        val results = search("marta")
        assertEquals(listOf("Marta", "Mara"), results.map { it.name })
        assertEquals(listOf(false, true), results.map { it.approximate })
    }

    @Test
    fun `short words are not searched approximately`() {
        add("Ana")
        assertEquals(emptyList(), search("ama"))
        assertEquals(1, store.findCalls.size)
    }

    @Test
    fun `with several words each must match, exactly or approximately`() {
        add("Elira Vance")
        add("Elira Gris")
        assertEquals(listOf("Elira Vance"), search("elira van").map { it.name })
        assertEquals(listOf("Elira Vance"), search("elria vence").map { it.name })
    }

    @Test
    fun `the second query is skipped when the exact ones fill the limit`() {
        add("Marta")
        add("Martin")
        assertEquals(1, search("mart", limit = 1).size)
        assertEquals(1, store.findCalls.size)
    }

    @Test
    fun `the limit applies to the whole result`() {
        add("Marta")
        add("Mara")
        assertEquals(listOf("Marta"), search("marta", limit = 1).map { it.name })
    }

    @Test
    fun `words may match in different fields of the same entity`() {
        add("Capitana Ines", description = "Navega con la marea alta")
        add("Ines Gris", description = "Pescadora")
        val result = search("ines marea").single()
        assertEquals("Capitana Ines", result.name)
        assertEquals("description", result.matchedField)
    }

    @Test
    fun `words across name and disambiguator are a name match and the plain name does not match`() {
        add("Elira")
        add("Elira", disambiguator = "puerto")
        add("Marea", description = "elira puerto")
        val results = search("elira puerto")
        assertEquals(2, results.size)
        assertEquals("puerto", results[0].disambiguator)
        assertNull(results[0].matchedField)
        assertEquals("Marea", results[1].name)
        assertEquals("description", results[1].matchedField)
    }

    @Test
    fun `stop words are dropped when other words exist`() {
        add("Bahia del Faro")
        assertEquals(listOf("Bahia del Faro"), search("el faro de la bahia").map { it.name })
        assertEquals(listOf("faro", "bahia"), store.findCalls.first().map { it.first().term })
    }

    @Test
    fun `stop words are compared folding case and accents`() {
        add("Faro")
        search("DEL Faro Él Sobre")
        assertEquals(listOf("faro"), store.findCalls.first().map { it.first().term })
    }

    @Test
    fun `a query of only stop words is searched as usual`() {
        add("El Lago Negro")
        assertEquals(listOf("El Lago Negro"), search("el").map { it.name })
        search("De LA")
        assertEquals(listOf("de", "la"), store.findCalls.last().map { it.first().term })
    }

    @Test
    fun `names only keeps the entities whose words all match the name group`() {
        val byName = add("Elira")
        val byDisambiguator = add("Corvus", disambiguator = "amigo de Elira")
        add("Valther", description = "Rival de Elira")
        assertEquals(listOf(byName, byDisambiguator), search("elira", namesOnly = true).map { it.ref })
        assertEquals(3, search("elira").size)
        assertEquals(emptyList(), search("rival", namesOnly = true))
    }

    @Test
    fun `names only does not fill the limit with text matches and applies the limit after dropping text hits`() {
        repeat(3) { add("Mara $it", description = "mara mara") }
        add("Valther", description = "mara")
        assertEquals(2, search("mara", limit = 2, namesOnly = true).size)
        assertEquals(3, search("mara", namesOnly = true).size)
    }

    @Test
    fun `an excluded entity is left out before the limit is applied`() {
        val self = add("Elira Vance")
        val other = add("Elira Gris")
        assertEquals(listOf(other), search("eli", limit = 1, exclude = self.id).map { it.ref })
        assertEquals(listOf(other), search("eli", namesOnly = true, exclude = self.id).map { it.ref })
    }

    @Test
    fun `names only still finds a name with a typo, as an approximate match`() {
        val ref = add("Puerto Gris")
        val result = search("Pueto", namesOnly = true).single()
        assertEquals(ref, result.ref)
        assertEquals(true, result.approximate)
    }

    private fun addInformation(
        text: String,
        title: String? = null,
        emphasis: String? = null,
    ): EntityRef {
        val ref = EntityRef(EntityType.INFORMATION, Uuid.random())
        val fields =
            listOfNotNull(
                title?.let { SearchField("name", it, false) },
                SearchField("text", text, false),
                emphasis?.let { SearchField("emphasis", it, false) },
            )
        index(SearchDocument(ref, fields))
        return ref
    }

    @Test
    fun `an information item that matches only in its ordinary text goes after every other result`() {
        val weak = addInformation("hay un tesoro")
        val npc = add("Bran", description = "guarda el tesoro")
        val approximate = add("Tesoro Viejo")
        val strong = addInformation("nadie lo sabe", title = "El tesoro", emphasis = null)
        assertEquals(listOf(approximate, strong, npc, weak), search("tesoro").map { it.ref })
    }

    @Test
    fun `an information item that matches in bold keeps its place and is shown as a text match`() {
        val weak = addInformation("se habla de un tesoro")
        val bold = addInformation("hay un tesoro bajo el faro", emphasis = "tesoro")
        val npc = add("Bran", description = "guarda el tesoro")
        val results = search("tesoro")
        assertEquals(listOf(bold, npc, weak), results.map { it.ref })
        val shown = results.first { it.ref == bold }
        assertEquals("text", shown.matchedField)
        assertEquals(listOf(FragmentPart("hay un tesoro bajo el faro", true)), shown.fragment)
    }

    @Test
    fun `weak information items keep their relative order and the type filter alone puts strong ones first`() {
        val first = addInformation("un tesoro")
        val second = addInformation("otro tesoro")
        val bold = addInformation("el tesoro", emphasis = "tesoro")
        assertEquals(
            listOf(bold, first, second),
            search("tesoro", types = setOf(EntityType.INFORMATION)).map { it.ref },
        )
    }

    @Test
    fun `weak information items never take the place of a later result within the limit`() {
        val weak = (1..3).map { addInformation("tesoro numero $it") }
        val bran = add("Bran", description = "guarda el tesoro")
        val ines = add("Ines", description = "busca el tesoro")
        assertEquals(listOf(bran, ines, weak[0]), search("tesoro", limit = 3).map { it.ref })
    }

    @Test
    fun `names only does not reorder`() {
        val weak = addInformation("un tesoro", title = "Tesoro")
        val npc = add("Tesoro del gremio")
        assertEquals(setOf(weak, npc), search("tesoro", namesOnly = true).map { it.ref }.toSet())
    }

    @Test
    fun `removing the relations field of old documents stops its text from being found, others stay`() {
        val sister = EntityRef(EntityType.NPC, Uuid.random())
        val brother = EntityRef(EntityType.NPC, Uuid.random())
        index(
            SearchDocument(
                sister,
                listOf(SearchField("name", "Elira", false), SearchField("relations", "hermana de", false)),
            ),
        )
        index(
            SearchDocument(
                brother,
                listOf(SearchField("name", "Varo", false), SearchField("description", "hermana lejana", false)),
            ),
        )
        assertEquals(setOf(sister, brother), search("hermana").map { it.ref }.toSet())

        store.removeField("relations")

        assertEquals(listOf(brother), search("hermana").map { it.ref })
        assertEquals(listOf(sister), search("elira").map { it.ref })
    }
}
