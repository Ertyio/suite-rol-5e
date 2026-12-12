// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.items.application.CreateItem
import io.github.ertyio.suiterol.features.items.application.DeleteItem
import io.github.ertyio.suiterol.features.items.application.DuplicateItemName
import io.github.ertyio.suiterol.features.items.application.GetItem
import io.github.ertyio.suiterol.features.items.application.ItemChanges
import io.github.ertyio.suiterol.features.items.application.ItemDeletionImpact
import io.github.ertyio.suiterol.features.items.application.ItemDeletionLinks
import io.github.ertyio.suiterol.features.items.application.ItemDescriber
import io.github.ertyio.suiterol.features.items.application.ItemDocumentRemover
import io.github.ertyio.suiterol.features.items.application.ItemLinkTies
import io.github.ertyio.suiterol.features.items.application.ItemNotFound
import io.github.ertyio.suiterol.features.items.application.ItemRepository
import io.github.ertyio.suiterol.features.items.application.ItemSearchIndexer
import io.github.ertyio.suiterol.features.items.application.ListItems
import io.github.ertyio.suiterol.features.items.application.NewItem
import io.github.ertyio.suiterol.features.items.application.RewriteItemText
import io.github.ertyio.suiterol.features.items.application.SuggestItemTypes
import io.github.ertyio.suiterol.features.items.application.UpdateItem
import io.github.ertyio.suiterol.features.items.domain.Item
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : ItemRepository {
    val rows = linkedMapOf<Uuid, Item>()

    override fun insert(item: Item) {
        rows[item.id] = item
    }

    override fun update(item: Item) {
        rows[item.id] = item
    }

    override fun find(id: Uuid): Item? = rows[id]

    override fun findByNameKey(key: NameKey): List<Item> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<Item> = rows.values.toList()

    override fun allTypes(): List<String> = rows.values.flatMap { it.types }.distinct()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size
}

private class RecordingIndexer : ItemSearchIndexer {
    val documents = mutableListOf<SearchDocument>()

    override fun index(document: SearchDocument) {
        documents += document
    }
}

private object ImmediateTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-01-01T10:00:00Z")
}

class ItemUseCasesTest {
    private val repository = FakeRepository()
    private val indexer = RecordingIndexer()
    private val mentions = RecordingMentions()
    private val mentionRenames = RecordingRenamed()
    private val create = CreateItem(repository, indexer, mentions, ImmediateTransactions, FixedClock)
    private val update =
        UpdateItem(
            repository,
            indexer,
            mentions,
            mentionRenames,
            ImmediateTransactions,
            FixedClock,
        )
    private val rewrite = RewriteItemText(repository, indexer, ImmediateTransactions)

    private fun fieldErrors(block: () -> Unit): List<FieldError> = assertFailsWith<InvalidFields> { block() }.errors

    @Test
    fun `creates an object with only a name and indexes it`() {
        val item = create(NewItem(" Gremio de la Marea "))
        assertEquals("Gremio de la Marea", item.name)
        assertEquals(emptyList(), item.types)
        assertNull(item.secret)
        assertEquals(item, GetItem(repository)(item.id))
        assertEquals(
            EntityType.ITEM,
            indexer.documents
                .single()
                .ref.type,
        )
    }

    @Test
    fun `types are trimmed and repeated ones dropped`() {
        val types = listOf("gremio", " comercio ", "Gremio", "gremio ")
        val item = create(NewItem("Gremio", types = types))
        assertEquals(listOf("gremio", "comercio"), item.types)
    }

    @Test
    fun `a type typed like a starting type or a used one takes the existing spelling`() {
        create(NewItem("Común", types = listOf("Lengua Arcana")))
        val item = create(NewItem("Aguja", types = listOf("RELIQUIA", "lengua arcana", "DOCUMENTO")))
        assertEquals(listOf("reliquia", "Lengua Arcana", "documento"), item.types)
        val updated = update(item.id, ItemChanges(types = Change.Set(listOf("MAGICO", "nuevo "))))
        assertEquals(listOf("mágico", "nuevo"), updated.types)
    }

    @Test
    fun `suggestions give the seven starting types first, then the used ones`() {
        create(NewItem("A", types = listOf("zeta", "Alfa", "reliquia")))
        create(NewItem("B", types = listOf("alfa", "Beta")))
        val suggest = SuggestItemTypes(repository)
        assertEquals(
            listOf(
                "reliquia",
                "mágico",
                "mundano",
                "material",
                "arma",
                "documento",
                "tesoro",
            ),
            suggest("").take(7),
        )
        assertEquals(listOf("Alfa", "Beta", "zeta"), suggest("").drop(7))
        assertEquals(listOf("mágico", "mundano", "material"), suggest("M"))
        assertEquals(listOf("mágico"), suggest("magic"))
        assertEquals(listOf("Beta"), suggest("b"))
    }

    @Test
    fun `variants of one type keep the first spelling used, in suggestions and in new writes`() {
        create(NewItem("Ámbar negro", types = listOf("reliquia")))
        val later = create(NewItem("Árbol del alba"))
        // An imported package may bring another spelling of the same type.
        repository.rows[later.id] = later.copy(types = listOf("Reliquia"))
        assertEquals(listOf("reliquia"), SuggestItemTypes(repository)("rel"))
        assertEquals(listOf("reliquia"), create(NewItem("Cáliz", types = listOf("RELIQUIA"))).types)
    }

    @Test
    fun `at most twenty suggestions`() {
        create(NewItem("A", types = (1..30).map { "tipo%02d".format(it) }))
        assertEquals(20, SuggestItemTypes(repository)("").size)
    }

    @Test
    fun `the list carries the types of each item`() {
        create(NewItem("Aguja", types = listOf("reliquia")))
        assertEquals(listOf(listOf("reliquia")), ListItems(repository)().map { it.types })
    }

    @Test
    fun `an empty name and long fields are rejected`() {
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), fieldErrors { create(NewItem("")) })
        val long = "x".repeat(10_001)
        assertEquals(
            listOf(
                FieldError("name", FieldErrorCode.TOO_LONG),
                FieldError("disambiguator", FieldErrorCode.TOO_LONG),
                FieldError("description", FieldErrorCode.TOO_LONG),
                FieldError("types", FieldErrorCode.TOO_LONG),
                FieldError("secret", FieldErrorCode.TOO_LONG),
            ),
            fieldErrors {
                create(NewItem("x".repeat(121), "x".repeat(61), long, listOf("x".repeat(41)), long))
            },
        )
        assertEquals(0, repository.rows.size)
    }

    @Test
    fun `the same name is a duplicate unless the disambiguator is new`() {
        val first = create(NewItem("Gremio"))
        val error = assertFailsWith<DuplicateItemName> { create(NewItem("gremio")) }
        assertEquals(listOf(first.id), error.matches.map { it.id })
        create(NewItem("Gremio", "de Ventormenta"))
        assertFailsWith<DuplicateItemName> { create(NewItem("Gremio", "De Ventormenta")) }
    }

    @Test
    fun `update merges, sets and clears the secret and reindexes it as secret`() {
        val item = create(NewItem("Culto", description = "Pescadores"))
        val changed = update(item.id, ItemChanges(secret = Change.Set("Su líder es el alcalde")))
        assertEquals("Pescadores", changed.description)
        val field =
            indexer.documents
                .last()
                .fields
                .single { it.key == "secret" }
        assertTrue(field.secret)
        assertNull(update(item.id, ItemChanges(secret = Change.Set(null))).secret)
        assertTrue(
            indexer.documents
                .last()
                .fields
                .none { it.key == "secret" },
        )
        assertFailsWith<ItemNotFound> { update(Uuid.generateV7(), ItemChanges()) }
    }

    @Test
    fun `renaming into another name is a duplicate, keeping the own name is not`() {
        create(NewItem("Gremio"))
        val culto = create(NewItem("Culto"))
        assertFailsWith<DuplicateItemName> {
            update(culto.id, ItemChanges(name = Change.Set("GREMIO")))
        }
        update(culto.id, ItemChanges(name = Change.Set("CULTO")))
    }

    @Test
    fun `the list is alphabetical ignoring case and accents`() {
        listOf("Zafiro Negro", "culto del Abismo", "Ángeles de Hierro", "Casa Vance")
            .forEach { create(NewItem(it)) }
        assertEquals(
            listOf("Ángeles de Hierro", "Casa Vance", "culto del Abismo", "Zafiro Negro"),
            ListItems(repository)().map { it.name },
        )
    }

    @Test
    fun `suggests the used types by prefix after the starting ones, sorted and without case repeats`() {
        create(NewItem("Gremio", types = listOf("gremio", "comercio")))
        create(NewItem("Culto", types = listOf("culto", "Comercio")))
        val suggest = SuggestItemTypes(repository)
        assertEquals(listOf("comercio", "culto"), suggest("c"))
        assertEquals(listOf("gremio"), suggest("GRE"))
        assertEquals(emptyList(), suggest("z"))
    }

    @Test
    fun `the describer exposes the fields with the secret marked`() {
        val item = create(NewItem("Culto", "x", "d", listOf("culto"), "s"))
        val document = ItemDescriber(repository).searchDocument(item.id)
        assertEquals(
            listOf(
                "name" to false,
                "disambiguator" to false,
                "description" to false,
                "tags" to false,
                "secret" to true,
            ),
            document?.fields?.map { it.key to it.secret },
        )
        assertEquals("Culto", ItemDescriber(repository).summary(item.id)?.name)
    }

    @Test
    fun `new texts are synchronised and stored canonical`() {
        val item =
            create(NewItem("Gremio", description = "Lo fundó el viejo", secret = "Teme al viejo"))
        assertEquals("Lo fundó el nuevo", item.description)
        assertEquals("Teme al nuevo", item.secret)
        assertEquals(
            listOf(
                MentionCall(item.id, MentionField.DESCRIPTION, "Lo fundó el viejo"),
                MentionCall(item.id, MentionField.SECRET, "Teme al viejo"),
            ),
            mentions.calls,
        )
    }

    @Test
    fun `only the texts that are set are synchronised`() {
        val id = create(NewItem("Gremio")).id
        mentions.calls.clear()
        update(id, ItemChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList<MentionCall>(), mentions.calls)
        val updated = update(id, ItemChanges(description = Change.Set("Del viejo")))
        assertEquals("Del nuevo", updated.description)
        assertEquals(listOf(MentionCall(id, MentionField.DESCRIPTION, "Del viejo")), mentions.calls)
    }

    @Test
    fun `a change of name or disambiguator is reported to the mentions, other changes are not`() {
        val id = create(NewItem("Gremio")).id
        update(id, ItemChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList<Uuid>(), mentionRenames.ids)
        update(id, ItemChanges(name = Change.Set("Gremio Mayor")))
        update(id, ItemChanges(disambiguator = Change.Set("del puerto")))
        assertEquals(listOf(id, id), mentionRenames.ids)
    }

    @Test
    fun `rewriting a text keeps updatedAt and reindexes`() {
        val id = create(NewItem("Gremio")).id
        val before = repository.rows.getValue(id)
        val documents = indexer.documents.size
        rewrite(id, MentionField.SECRET, "Vigila a Elira")
        val after = repository.rows.getValue(id)
        assertEquals("Vigila a Elira", after.secret)
        assertEquals(before.updatedAt, after.updatedAt)
        assertEquals(documents + 1, indexer.documents.size)
        assertFailsWith<IllegalArgumentException> { rewrite(id, MentionField.BONDS, "x") }
        assertFailsWith<ItemNotFound> { rewrite(Uuid.random(), MentionField.SECRET, "x") }
    }

    private val deletionLinks = RecordingDeletionLinks()
    private val removedDocuments = mutableListOf<Uuid>()
    private val delete =
        DeleteItem(
            repository,
            deletionLinks,
            ItemDocumentRemover {
                removedDocuments +=
                    it
            },
            ImmediateTransactions,
        )
    private val deletionImpact = ItemDeletionImpact(repository, deletionLinks)

    @Test
    fun `deleting removes the row, its links and its search document, and unknown ids fail`() {
        val id = create(NewItem("Gremio de la Marea")).id
        delete(id)
        assertEquals(emptyMap(), repository.rows)
        assertEquals(listOf(id), deletionLinks.removed)
        assertEquals(listOf(id), removedDocuments)
        assertFailsWith<ItemNotFound> { delete(id) }
        assertEquals(listOf(id), deletionLinks.removed)
    }

    @Test
    fun `the impact gives the name and the counts and changes nothing`() {
        val id = create(NewItem("Gremio de la Marea")).id
        val impact = deletionImpact(id)
        assertEquals("Gremio de la Marea", impact.name)
        assertEquals(deletionLinks.ties, impact.ties)
        assertEquals(emptyList(), deletionLinks.removed)
        assertEquals(setOf(id), repository.rows.keys)
        assertFailsWith<ItemNotFound> { deletionImpact(Uuid.random()) }
    }
}

private class RecordingDeletionLinks : ItemDeletionLinks {
    val removed = mutableListOf<Uuid>()
    var ties = ItemLinkTies(mentionedIn = 1, informationItems = 3)

    override fun ties(entityId: Uuid): ItemLinkTies = ties

    override fun removeAll(entityId: Uuid) {
        removed += entityId
    }
}
