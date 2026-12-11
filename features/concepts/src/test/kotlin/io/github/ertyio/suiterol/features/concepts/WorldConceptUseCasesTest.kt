// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.concepts.application.CreateWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.DeleteWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.DuplicateWorldConceptName
import io.github.ertyio.suiterol.features.concepts.application.GetWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.ListWorldConcepts
import io.github.ertyio.suiterol.features.concepts.application.NewWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.RewriteWorldConceptText
import io.github.ertyio.suiterol.features.concepts.application.SuggestWorldConceptTypes
import io.github.ertyio.suiterol.features.concepts.application.UpdateWorldConcept
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptChanges
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDeletionImpact
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDeletionLinks
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDescriber
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptDocumentRemover
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptLinkTies
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptNotFound
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptRepository
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptSearchIndexer
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : WorldConceptRepository {
    val rows = linkedMapOf<Uuid, WorldConcept>()

    override fun insert(concept: WorldConcept) {
        rows[concept.id] = concept
    }

    override fun update(concept: WorldConcept) {
        rows[concept.id] = concept
    }

    override fun find(id: Uuid): WorldConcept? = rows[id]

    override fun findByNameKey(key: NameKey): List<WorldConcept> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<WorldConcept> = rows.values.toList()

    override fun allTypes(): List<String> = rows.values.flatMap { it.types }.distinct()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size
}

private class RecordingIndexer : WorldConceptSearchIndexer {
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

class WorldConceptUseCasesTest {
    private val repository = FakeRepository()
    private val indexer = RecordingIndexer()
    private val mentions = RecordingMentions()
    private val mentionRenames = RecordingRenamed()
    private val knowledge = FakeKnowledge()
    private val create = CreateWorldConcept(repository, indexer, knowledge, mentions, ImmediateTransactions, FixedClock)
    private val update =
        UpdateWorldConcept(
            repository,
            indexer,
            knowledge,
            mentions,
            mentionRenames,
            ImmediateTransactions,
            FixedClock,
        )
    private val rewrite = RewriteWorldConceptText(repository, indexer, knowledge, ImmediateTransactions)

    private fun fieldErrors(block: () -> Unit): List<FieldError> = assertFailsWith<InvalidFields> { block() }.errors

    @Test
    fun `creates a concept with only a name and indexes it`() {
        val concept = create(NewWorldConcept(" Gremio de la Marea "))
        assertEquals("Gremio de la Marea", concept.name)
        assertEquals(emptyList(), concept.types)
        assertNull(concept.secret)
        assertEquals(concept, GetWorldConcept(repository)(concept.id))
        assertEquals(
            EntityType.WORLD_CONCEPT,
            indexer.documents
                .single()
                .ref.type,
        )
    }

    @Test
    fun `types are trimmed and repeated ones dropped`() {
        val types = listOf("gremio", " comercio ", "Gremio", "gremio ")
        val concept = create(NewWorldConcept("Gremio", types = types))
        assertEquals(listOf("gremio", "comercio"), concept.types)
    }

    @Test
    fun `a type typed like a starting type or a used one takes the existing spelling`() {
        create(NewWorldConcept("Común", types = listOf("Lengua Arcana")))
        val concept = create(NewWorldConcept("Élfico", types = listOf("IDIOMA", "lengua arcana", "tradicion")))
        assertEquals(listOf("idioma", "Lengua Arcana", "tradición"), concept.types)
        val updated = update(concept.id, WorldConceptChanges(types = Change.Set(listOf("TECNOLOGIA", "nuevo "))))
        assertEquals(listOf("tecnología", "nuevo"), updated.types)
    }

    @Test
    fun `suggestions give the ten starting types first, then the used ones`() {
        create(NewWorldConcept("A", types = listOf("zeta", "Alfa", "idioma")))
        create(NewWorldConcept("B", types = listOf("alfa", "Beta")))
        val suggest = SuggestWorldConceptTypes(repository)
        assertEquals(
            listOf(
                "idioma",
                "cultura",
                "pueblo",
                "material",
                "doctrina",
                "tradición",
                "tecnología",
                "historia",
                "criatura",
                "fenómeno",
            ),
            suggest("").take(10),
        )
        assertEquals(listOf("Alfa", "Beta", "zeta"), suggest("").drop(10))
        assertEquals(listOf("tradición", "tecnología"), suggest("T"))
        assertEquals(listOf("fenómeno"), suggest("fenomen"))
        assertEquals(listOf("Beta"), suggest("b"))
    }

    @Test
    fun `variants of one type keep the first spelling used, in suggestions and in new writes`() {
        create(NewWorldConcept("Ámbar negro", types = listOf("reliquia")))
        val later = create(NewWorldConcept("Árbol del alba"))
        // An imported package may bring another spelling of the same type.
        repository.rows[later.id] = later.copy(types = listOf("Reliquia"))
        assertEquals(listOf("reliquia"), SuggestWorldConceptTypes(repository)("rel"))
        assertEquals(listOf("reliquia"), create(NewWorldConcept("Cáliz", types = listOf("RELIQUIA"))).types)
    }

    @Test
    fun `at most twenty suggestions`() {
        create(NewWorldConcept("A", types = (1..30).map { "tipo%02d".format(it) }))
        assertEquals(20, SuggestWorldConceptTypes(repository)("").size)
    }

    @Test
    fun `the list carries the types of each concept`() {
        create(NewWorldConcept("Élfico", types = listOf("idioma")))
        assertEquals(listOf(listOf("idioma")), ListWorldConcepts(repository)().map { it.types })
    }

    @Test
    fun `an empty name and long fields are rejected`() {
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), fieldErrors { create(NewWorldConcept("")) })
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
                create(NewWorldConcept("x".repeat(121), "x".repeat(61), long, listOf("x".repeat(41)), long))
            },
        )
        assertEquals(0, repository.rows.size)
    }

    @Test
    fun `the same name is a duplicate unless the disambiguator is new`() {
        val first = create(NewWorldConcept("Gremio"))
        val error = assertFailsWith<DuplicateWorldConceptName> { create(NewWorldConcept("gremio")) }
        assertEquals(listOf(first.id), error.matches.map { it.id })
        create(NewWorldConcept("Gremio", "de Ventormenta"))
        assertFailsWith<DuplicateWorldConceptName> { create(NewWorldConcept("Gremio", "De Ventormenta")) }
    }

    @Test
    fun `update merges, sets and clears the secret and reindexes it as secret`() {
        val concept = create(NewWorldConcept("Culto", description = "Pescadores"))
        val changed = update(concept.id, WorldConceptChanges(secret = Change.Set("Su líder es el alcalde")))
        assertEquals("Pescadores", changed.description)
        val field =
            indexer.documents
                .last()
                .fields
                .single { it.key == "secret" }
        assertTrue(field.secret)
        assertNull(update(concept.id, WorldConceptChanges(secret = Change.Set(null))).secret)
        assertTrue(
            indexer.documents
                .last()
                .fields
                .none { it.key == "secret" },
        )
        assertFailsWith<WorldConceptNotFound> { update(Uuid.generateV7(), WorldConceptChanges()) }
    }

    @Test
    fun `renaming into another name is a duplicate, keeping the own name is not`() {
        create(NewWorldConcept("Gremio"))
        val culto = create(NewWorldConcept("Culto"))
        assertFailsWith<DuplicateWorldConceptName> {
            update(culto.id, WorldConceptChanges(name = Change.Set("GREMIO")))
        }
        update(culto.id, WorldConceptChanges(name = Change.Set("CULTO")))
    }

    @Test
    fun `the list is alphabetical ignoring case and accents`() {
        listOf("Zafiro Negro", "culto del Abismo", "Ángeles de Hierro", "Casa Vance")
            .forEach { create(NewWorldConcept(it)) }
        assertEquals(
            listOf("Ángeles de Hierro", "Casa Vance", "culto del Abismo", "Zafiro Negro"),
            ListWorldConcepts(repository)().map { it.name },
        )
    }

    @Test
    fun `suggests the used types by prefix after the starting ones, sorted and without case repeats`() {
        create(NewWorldConcept("Gremio", types = listOf("gremio", "comercio")))
        create(NewWorldConcept("Culto", types = listOf("culto", "Comercio")))
        val suggest = SuggestWorldConceptTypes(repository)
        assertEquals(listOf("cultura", "criatura", "comercio", "culto"), suggest("c"))
        assertEquals(listOf("gremio"), suggest("GRE"))
        assertEquals(emptyList(), suggest("z"))
    }

    @Test
    fun `the describer exposes the fields with the secret marked`() {
        val concept = create(NewWorldConcept("Culto", "x", "d", listOf("culto"), "s"))
        val document = WorldConceptDescriber(repository, knowledge).searchDocument(concept.id)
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
        assertEquals("Culto", WorldConceptDescriber(repository, knowledge).summary(concept.id)?.name)
    }

    @Test
    fun `every search document of a concept carries its block and its bold spans`() {
        val id = create(NewWorldConcept("Gremio")).id
        knowledge.texts[id] = "Se saludan con **tres golpes**"
        knowledge.emphases[id] = "tres golpes"

        fun lastDocumentFields() =
            indexer.documents
                .last()
                .fields
                .associate { it.key to it.text }
        update(id, WorldConceptChanges(description = Change.Set("Comerciantes")))
        assertEquals("Se saludan con **tres golpes**", lastDocumentFields()["commonKnowledge"])
        assertEquals("tres golpes", lastDocumentFields()["commonKnowledgeEmphasis"])
        rewrite(id, MentionField.DESCRIPTION, "Otros")
        assertEquals("Se saludan con **tres golpes**", lastDocumentFields()["commonKnowledge"])
        assertEquals("tres golpes", lastDocumentFields()["commonKnowledgeEmphasis"])
        val described = WorldConceptDescriber(repository, knowledge).searchDocument(id)
        assertEquals("tres golpes", described?.fields?.single { it.key == "commonKnowledgeEmphasis" }?.text)
        assertTrue(described?.fields?.single { it.key == "commonKnowledge" }?.markdown == true)
    }

    @Test
    fun `new texts are synchronised and stored canonical`() {
        val concept =
            create(NewWorldConcept("Gremio", description = "Lo fundó el viejo", secret = "Teme al viejo"))
        assertEquals("Lo fundó el nuevo", concept.description)
        assertEquals("Teme al nuevo", concept.secret)
        assertEquals(
            listOf(
                MentionCall(concept.id, MentionField.DESCRIPTION, "Lo fundó el viejo"),
                MentionCall(concept.id, MentionField.SECRET, "Teme al viejo"),
            ),
            mentions.calls,
        )
    }

    @Test
    fun `only the texts that are set are synchronised`() {
        val id = create(NewWorldConcept("Gremio")).id
        mentions.calls.clear()
        update(id, WorldConceptChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList<MentionCall>(), mentions.calls)
        val updated = update(id, WorldConceptChanges(description = Change.Set("Del viejo")))
        assertEquals("Del nuevo", updated.description)
        assertEquals(listOf(MentionCall(id, MentionField.DESCRIPTION, "Del viejo")), mentions.calls)
    }

    @Test
    fun `a change of name or disambiguator is reported to the mentions, other changes are not`() {
        val id = create(NewWorldConcept("Gremio")).id
        update(id, WorldConceptChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList<Uuid>(), mentionRenames.ids)
        update(id, WorldConceptChanges(name = Change.Set("Gremio Mayor")))
        update(id, WorldConceptChanges(disambiguator = Change.Set("del puerto")))
        assertEquals(listOf(id, id), mentionRenames.ids)
    }

    @Test
    fun `rewriting a text keeps updatedAt and reindexes`() {
        val id = create(NewWorldConcept("Gremio")).id
        val before = repository.rows.getValue(id)
        val documents = indexer.documents.size
        rewrite(id, MentionField.SECRET, "Vigila a Elira")
        val after = repository.rows.getValue(id)
        assertEquals("Vigila a Elira", after.secret)
        assertEquals(before.updatedAt, after.updatedAt)
        assertEquals(documents + 1, indexer.documents.size)
        assertFailsWith<IllegalArgumentException> { rewrite(id, MentionField.BONDS, "x") }
        assertFailsWith<WorldConceptNotFound> { rewrite(Uuid.random(), MentionField.SECRET, "x") }
    }

    private val deletionLinks = RecordingDeletionLinks()
    private val removedDocuments = mutableListOf<Uuid>()
    private val delete =
        DeleteWorldConcept(
            repository,
            deletionLinks,
            knowledge,
            WorldConceptDocumentRemover {
                removedDocuments +=
                    it
            },
            ImmediateTransactions,
        )
    private val deletionImpact = WorldConceptDeletionImpact(repository, deletionLinks, knowledge)

    @Test
    fun `deleting removes the row, its links and its search document, and unknown ids fail`() {
        val id = create(NewWorldConcept("Gremio de la Marea")).id
        delete(id)
        assertEquals(emptyMap(), repository.rows)
        assertEquals(listOf(id), deletionLinks.removed)
        assertEquals(listOf(id), removedDocuments)
        assertFailsWith<WorldConceptNotFound> { delete(id) }
        assertEquals(listOf(id), deletionLinks.removed)
    }

    @Test
    fun `deleting freezes the last name in the copies before the links go, the impact counts the copies kept`() {
        val id = create(NewWorldConcept("Gremio de la Marea")).id
        knowledge.copies[id] = 2
        assertEquals(2, deletionImpact(id).copiesKept)
        delete(id)
        assertEquals(listOf(id to "Gremio de la Marea"), knowledge.removed)
    }

    @Test
    fun `the impact gives the name and the counts and changes nothing`() {
        val id = create(NewWorldConcept("Gremio de la Marea")).id
        val impact = deletionImpact(id)
        assertEquals("Gremio de la Marea", impact.name)
        assertEquals(deletionLinks.ties, impact.ties)
        assertEquals(emptyList(), deletionLinks.removed)
        assertEquals(setOf(id), repository.rows.keys)
        assertFailsWith<WorldConceptNotFound> { deletionImpact(Uuid.random()) }
    }
}

private class RecordingDeletionLinks : WorldConceptDeletionLinks {
    val removed = mutableListOf<Uuid>()
    var ties = WorldConceptLinkTies(mentionedIn = 1, informationItems = 3)

    override fun ties(entityId: Uuid): WorldConceptLinkTies = ties

    override fun removeAll(entityId: Uuid) {
        removed += entityId
    }
}
