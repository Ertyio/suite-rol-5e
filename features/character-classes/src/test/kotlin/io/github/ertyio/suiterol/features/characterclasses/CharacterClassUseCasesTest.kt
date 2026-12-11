// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassChanges
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassCommonKnowledge
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDeletionImpact
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDeletionLinks
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDescriber
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassDocumentRemover
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassKnowledge
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassLinkTies
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassNotFound
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassSearchIndexer
import io.github.ertyio.suiterol.features.characterclasses.application.CreateCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.DeleteCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.DuplicateCharacterClassName
import io.github.ertyio.suiterol.features.characterclasses.application.GetCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.application.ListCharacterClasses
import io.github.ertyio.suiterol.features.characterclasses.application.RewriteCharacterClassText
import io.github.ertyio.suiterol.features.characterclasses.application.TextMentions
import io.github.ertyio.suiterol.features.characterclasses.application.UpdateCharacterClass
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : CharacterClassRepository {
    val rows = linkedMapOf<Uuid, CharacterClass>()

    override fun insert(characterClass: CharacterClass) {
        rows[characterClass.id] = characterClass
    }

    override fun update(characterClass: CharacterClass) {
        rows[characterClass.id] = characterClass
    }

    override fun find(id: Uuid): CharacterClass? = rows[id]

    override fun findByNameKey(key: NameKey): List<CharacterClass> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<CharacterClass> = rows.values.toList()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size
}

private class RecordingIndexer : CharacterClassSearchIndexer {
    val documents = mutableListOf<SearchDocument>()

    override fun index(document: SearchDocument) {
        documents += document
    }
}

private class FakeKnowledge :
    CharacterClassCommonKnowledge,
    CharacterClassKnowledge {
    val texts = mutableMapOf<Uuid, String>()
    val emphases = mutableMapOf<Uuid, String>()
    var copies = 0
    val removed = mutableListOf<Pair<Uuid, String>>()

    override fun text(id: Uuid): String? = texts[id]

    override fun emphasis(id: Uuid): String? = emphases[id]

    override fun copiesKept(id: Uuid): Int = copies

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) {
        removed += id to lastName
    }
}

private class FakeLinks : CharacterClassDeletionLinks {
    val calls = mutableListOf<String>()

    override fun ties(entityId: Uuid) =
        CharacterClassLinkTies(roles = 3, mentionedIn = 2, specializations = 5, informationItems = 1)

    override fun removeAll(entityId: Uuid) {
        calls += "removeAll"
    }
}

private object ImmediateTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-01-01T10:00:00Z")
}

private class LaterClock : Clock {
    override fun now(): Instant = Instant.parse("2026-02-01T10:00:00Z")
}

class CharacterClassUseCasesTest {
    private val repository = FakeRepository()
    private val indexer = RecordingIndexer()
    private val knowledge = FakeKnowledge()
    private val create = CreateCharacterClass(repository, indexer, knowledge, ImmediateTransactions, FixedClock)
    private val renamedIds = mutableListOf<Uuid>()
    private val synced = mutableListOf<Triple<Uuid, MentionField, String?>>()
    private val mentions =
        TextMentions { id, field, text ->
            synced += Triple(id, field, text)
            text?.replace("@[Puerto Gris]", "@[Puerto Gris](entity:00000000-0000-7000-8000-000000000001)")
        }
    private val update =
        UpdateCharacterClass(
            repository,
            indexer,
            knowledge,
            mentions,
            { renamedIds += it },
            ImmediateTransactions,
            LaterClock(),
        )

    private fun rename(
        id: Uuid,
        name: String,
    ) = update(id, CharacterClassChanges(name = Change.Set(name)))

    private fun describe(
        id: Uuid,
        description: String?,
    ) = update(id, CharacterClassChanges(description = Change.Set(description)))

    @Test
    fun `creates a class with a trimmed name and indexes it`() {
        val rogue = create("  Pícaro ")
        assertEquals("Pícaro", rogue.name)
        assertEquals(rogue, GetCharacterClass(repository)(rogue.id))
        val document = indexer.documents.single()
        assertEquals(EntityType.CHARACTER_CLASS, document.ref.type)
        assertEquals(listOf("name"), document.fields.map { it.key })
    }

    @Test
    fun `the name is required and at most 120 characters`() {
        val blank = assertFailsWith<InvalidFields> { create("   ") }
        assertEquals(FieldErrorCode.REQUIRED, blank.errors.single().code)
        assertFailsWith<InvalidFields> { create("x".repeat(121)) }
        assertEquals(0, repository.count())
    }

    @Test
    fun `names are unique ignoring case and accents`() {
        val rogue = create("Pícaro")
        val duplicate = assertFailsWith<DuplicateCharacterClassName> { create("PICARO") }
        assertEquals(listOf(rogue.id), duplicate.matches.map { it.id })
        assertEquals(1, repository.count())
    }

    @Test
    fun `lists classes alphabetically ignoring case and accents`() {
        create("zapatero")
        create("Ábaco")
        create("barbero")
        assertEquals(listOf("Ábaco", "barbero", "zapatero"), ListCharacterClasses(repository)().map { it.name })
    }

    @Test
    fun `renames a class, reindexes it and tells the mentions`() {
        val rogue = create("Pícaro")
        val renamed = rename(rogue.id, "Ladrón")
        assertEquals("Ladrón", renamed.name)
        assertEquals(Instant.parse("2026-02-01T10:00:00Z"), renamed.updatedAt)
        assertEquals(rogue.createdAt, renamed.createdAt)
        assertEquals(listOf(rogue.id), renamedIds)
        assertEquals(2, indexer.documents.size)
    }

    @Test
    fun `changing only the case of the name is allowed`() {
        val rogue = create("pícaro")
        assertEquals("Pícaro", rename(rogue.id, "Pícaro").name)
    }

    @Test
    fun `renaming to the same name changes nothing`() {
        val rogue = create("Pícaro")
        assertEquals(rogue, rename(rogue.id, "Pícaro"))
        assertEquals(emptyList(), renamedIds)
        assertEquals(1, indexer.documents.size)
    }

    @Test
    fun `renaming to another class name is a duplicate and changes nothing`() {
        val rogue = create("Pícaro")
        create("Herrero")
        assertFailsWith<DuplicateCharacterClassName> { rename(rogue.id, "herrero") }
        assertEquals("Pícaro", repository.find(rogue.id)?.name)
        assertEquals(emptyList(), renamedIds)
    }

    @Test
    fun `renaming an unknown class fails`() {
        assertFailsWith<CharacterClassNotFound> { rename(Uuid.random(), "Herrero") }
        assertFailsWith<CharacterClassNotFound> { GetCharacterClass(repository)(Uuid.random()) }
    }

    @Test
    fun `sets a description, syncs its mentions, indexes it and keeps the name`() {
        val smith = create("Herrero")
        val described = describe(smith.id, "  Trabajan en @[Puerto Gris] ")
        assertEquals("Herrero", described.name)
        assertEquals("Trabajan en @[Puerto Gris](entity:00000000-0000-7000-8000-000000000001)", described.description)
        assertEquals(
            listOf(
                Triple<Uuid, MentionField, String?>(smith.id, MentionField.DESCRIPTION, "Trabajan en @[Puerto Gris]"),
            ),
            synced,
        )
        assertEquals(Instant.parse("2026-02-01T10:00:00Z"), described.updatedAt)
        assertEquals(emptyList(), renamedIds)
        val document = indexer.documents.last()
        assertEquals(listOf("name", "description"), document.fields.map { it.key })
        assertEquals(true, document.fields.last().markdown)
    }

    @Test
    fun `a missing field keeps its value and a null description clears it`() {
        val smith = create("Herrero")
        describe(smith.id, "Templan el metal")
        val renamed = update(smith.id, CharacterClassChanges(name = Change.Set("Forjador")))
        assertEquals("Templan el metal", renamed.description)
        val cleared = describe(smith.id, null)
        assertNull(cleared.description)
        assertEquals("Forjador", cleared.name)
        assertEquals(
            listOf("name"),
            indexer.documents
                .last()
                .fields
                .map { it.key },
        )
    }

    @Test
    fun `the description admits 10 000 characters and not 10 001`() {
        val smith = create("Herrero")
        assertEquals(10_000, describe(smith.id, "x".repeat(10_000)).description?.length)
        val failure = assertFailsWith<InvalidFields> { describe(smith.id, "x".repeat(10_001)) }
        assertEquals("description", failure.errors.single().field)
        assertEquals(FieldErrorCode.TOO_LONG, failure.errors.single().code)
        assertEquals(10_000, repository.find(smith.id)?.description?.length)
    }

    @Test
    fun `writing the same description changes nothing`() {
        val smith = create("Herrero")
        val first = describe(smith.id, "Templan el metal")
        assertEquals(first, describe(smith.id, "Templan el metal"))
        assertEquals(2, indexer.documents.size)
    }

    @Test
    fun `a rewritten description keeps the update instant and reindexes`() {
        val smith = create("Herrero")
        val rewrite = RewriteCharacterClassText(repository, indexer, knowledge, ImmediateTransactions)
        rewrite(smith.id, MentionField.DESCRIPTION, "Trabajan en Puerto Gris")
        assertEquals("Trabajan en Puerto Gris", repository.find(smith.id)?.description)
        assertEquals(smith.updatedAt, repository.find(smith.id)?.updatedAt)
        assertEquals(2, indexer.documents.size)
        assertFailsWith<IllegalArgumentException> { rewrite(smith.id, MentionField.SECRET, "x") }
        assertFailsWith<CharacterClassNotFound> { rewrite(Uuid.random(), MentionField.DESCRIPTION, "x") }
    }

    @Test
    fun `the search document holds the block and its emphasis`() {
        val rogue = create("Pícaro")
        knowledge.texts[rogue.id] = "Conocen **la marca**"
        knowledge.emphases[rogue.id] = "la marca"
        val document = CharacterClassDescriber(repository, knowledge).searchDocument(rogue.id)!!
        assertEquals(listOf("name", "commonKnowledge", "commonKnowledgeEmphasis"), document.fields.map { it.key })
        assertEquals(listOf(false, true, false), document.fields.map { it.markdown })
        assertNull(CharacterClassDescriber(repository, knowledge).searchDocument(Uuid.random()))
    }

    @Test
    fun `the describer summarises a class`() {
        val rogue = create("Pícaro")
        val summary = CharacterClassDescriber(repository, knowledge).summary(rogue.id)!!
        assertEquals("Pícaro", summary.name)
        assertEquals(EntityType.CHARACTER_CLASS, summary.ref.type)
        assertEquals(rogue.updatedAt, summary.updatedAt)
        assertNull(CharacterClassDescriber(repository, knowledge).summary(Uuid.random()))
    }

    @Test
    fun `the impact counts roles, mentions and the copies kept`() {
        val rogue = create("Pícaro")
        knowledge.copies = 4
        val impact = CharacterClassDeletionImpact(repository, FakeLinks(), knowledge)(rogue.id)
        assertEquals("Pícaro", impact.name)
        val ties = CharacterClassLinkTies(roles = 3, mentionedIn = 2, specializations = 5, informationItems = 1)
        assertEquals(ties, impact.ties)
        assertEquals(4, impact.copiesKept)
        assertFailsWith<CharacterClassNotFound> {
            CharacterClassDeletionImpact(repository, FakeLinks(), knowledge)(Uuid.random())
        }
    }

    @Test
    fun `deleting a class keeps the copies, removes its links and its document`() {
        val rogue = create("Pícaro")
        val links = FakeLinks()
        val removedDocuments = mutableListOf<Uuid>()
        val delete =
            DeleteCharacterClass(
                repository,
                links,
                knowledge,
                CharacterClassDocumentRemover { removedDocuments += it },
                ImmediateTransactions,
            )
        delete(rogue.id)
        assertNull(repository.find(rogue.id))
        assertEquals(listOf(rogue.id to "Pícaro"), knowledge.removed)
        assertEquals(listOf("removeAll"), links.calls)
        assertEquals(listOf(rogue.id), removedDocuments)
    }

    @Test
    fun `deleting an unknown class changes nothing`() {
        val links = FakeLinks()
        val delete =
            DeleteCharacterClass(repository, links, knowledge, CharacterClassDocumentRemover { }, ImmediateTransactions)
        assertFailsWith<CharacterClassNotFound> { delete(Uuid.random()) }
        assertEquals(emptyList(), knowledge.removed)
        assertEquals(emptyList(), links.calls)
    }
}
