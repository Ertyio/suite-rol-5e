// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.organizations.application.CreateOrganization
import io.github.ertyio.suiterol.features.organizations.application.DeleteOrganization
import io.github.ertyio.suiterol.features.organizations.application.DuplicateOrganizationName
import io.github.ertyio.suiterol.features.organizations.application.GetOrganization
import io.github.ertyio.suiterol.features.organizations.application.ListOrganizations
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.organizations.application.OrganizationChanges
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDeletionImpact
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDeletionLinks
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDescriber
import io.github.ertyio.suiterol.features.organizations.application.OrganizationDocumentRemover
import io.github.ertyio.suiterol.features.organizations.application.OrganizationLinkTies
import io.github.ertyio.suiterol.features.organizations.application.OrganizationNotFound
import io.github.ertyio.suiterol.features.organizations.application.OrganizationRepository
import io.github.ertyio.suiterol.features.organizations.application.OrganizationSearchIndexer
import io.github.ertyio.suiterol.features.organizations.application.RewriteOrganizationText
import io.github.ertyio.suiterol.features.organizations.application.SuggestOrganizationTypes
import io.github.ertyio.suiterol.features.organizations.application.UpdateOrganization
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : OrganizationRepository {
    val rows = linkedMapOf<Uuid, Organization>()

    override fun insert(organization: Organization) {
        rows[organization.id] = organization
    }

    override fun update(organization: Organization) {
        rows[organization.id] = organization
    }

    override fun find(id: Uuid): Organization? = rows[id]

    override fun findByNameKey(key: NameKey): List<Organization> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<Organization> = rows.values.toList()

    override fun allTypes(): List<String> = rows.values.flatMap { it.types }.distinct()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size
}

private class RecordingIndexer : OrganizationSearchIndexer {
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

class OrganizationUseCasesTest {
    private val repository = FakeRepository()
    private val indexer = RecordingIndexer()
    private val mentions = RecordingMentions()
    private val mentionRenames = RecordingRenamed()
    private val knowledge = FakeKnowledge()
    private val create = CreateOrganization(repository, indexer, knowledge, mentions, ImmediateTransactions, FixedClock)
    private val renamed = mutableListOf<Uuid>()
    private val update =
        UpdateOrganization(
            repository,
            indexer,
            knowledge,
            { renamed += it },
            mentions,
            mentionRenames,
            ImmediateTransactions,
            FixedClock,
        )
    private val rewrite = RewriteOrganizationText(repository, indexer, knowledge, ImmediateTransactions)

    private fun fieldErrors(block: () -> Unit): List<FieldError> = assertFailsWith<InvalidFields> { block() }.errors

    @Test
    fun `creates an organization with only a name and indexes it`() {
        val organization = create(NewOrganization(" Gremio de la Marea "))
        assertEquals("Gremio de la Marea", organization.name)
        assertEquals(emptyList(), organization.types)
        assertNull(organization.secret)
        assertEquals(organization, GetOrganization(repository)(organization.id))
        assertEquals(
            EntityType.ORGANIZATION,
            indexer.documents
                .single()
                .ref.type,
        )
    }

    @Test
    fun `types are trimmed and repeated ones dropped`() {
        val types = listOf("gremio", " comercio ", "Gremio", "gremio ")
        val organization = create(NewOrganization("Gremio", types = types))
        assertEquals(listOf("gremio", "comercio"), organization.types)
    }

    @Test
    fun `an empty name and long fields are rejected`() {
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), fieldErrors { create(NewOrganization("")) })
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
                create(NewOrganization("x".repeat(121), "x".repeat(61), long, listOf("x".repeat(41)), long))
            },
        )
        assertEquals(0, repository.rows.size)
    }

    @Test
    fun `the same name is a duplicate unless the disambiguator is new`() {
        val first = create(NewOrganization("Gremio"))
        val error = assertFailsWith<DuplicateOrganizationName> { create(NewOrganization("gremio")) }
        assertEquals(listOf(first.id), error.matches.map { it.id })
        create(NewOrganization("Gremio", "de Ventormenta"))
        assertFailsWith<DuplicateOrganizationName> { create(NewOrganization("Gremio", "De Ventormenta")) }
    }

    @Test
    fun `update merges, sets and clears the secret and reindexes it as secret`() {
        val organization = create(NewOrganization("Culto", description = "Pescadores"))
        val changed = update(organization.id, OrganizationChanges(secret = Change.Set("Su líder es el alcalde")))
        assertEquals("Pescadores", changed.description)
        val field =
            indexer.documents
                .last()
                .fields
                .single { it.key == "secret" }
        assertTrue(field.secret)
        assertNull(update(organization.id, OrganizationChanges(secret = Change.Set(null))).secret)
        assertTrue(
            indexer.documents
                .last()
                .fields
                .none { it.key == "secret" },
        )
        assertFailsWith<OrganizationNotFound> { update(Uuid.generateV7(), OrganizationChanges()) }
    }

    @Test
    fun `renaming into another name is a duplicate, keeping the own name is not`() {
        create(NewOrganization("Gremio"))
        val culto = create(NewOrganization("Culto"))
        assertFailsWith<DuplicateOrganizationName> {
            update(culto.id, OrganizationChanges(name = Change.Set("GREMIO")))
        }
        update(culto.id, OrganizationChanges(name = Change.Set("CULTO")))
    }

    @Test
    fun `the list is alphabetical ignoring case and accents`() {
        listOf("Zafiro Negro", "culto del Abismo", "Ángeles de Hierro", "Casa Vance")
            .forEach { create(NewOrganization(it)) }
        assertEquals(
            listOf("Ángeles de Hierro", "Casa Vance", "culto del Abismo", "Zafiro Negro"),
            ListOrganizations(repository)().map { it.name },
        )
    }

    @Test
    fun `suggests the types in use by prefix, sorted and without case repeats`() {
        create(NewOrganization("Gremio", types = listOf("gremio", "comercio")))
        create(NewOrganization("Culto", types = listOf("culto", "Comercio")))
        val suggest = SuggestOrganizationTypes(repository)
        assertEquals(listOf("Comercio", "culto"), suggest("c"))
        assertEquals(listOf("gremio"), suggest("GRE"))
        assertEquals(emptyList(), suggest("z"))
    }

    @Test
    fun `the describer exposes the fields with the secret marked`() {
        val organization = create(NewOrganization("Culto", "x", "d", listOf("culto"), "s"))
        val document = OrganizationDescriber(repository, knowledge).searchDocument(organization.id)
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
        assertEquals("Culto", OrganizationDescriber(repository, knowledge).summary(organization.id)?.name)
    }

    @Test
    fun `every search document of an organization carries its block and its bold spans`() {
        val id = create(NewOrganization("Gremio")).id
        knowledge.texts[id] = "Se saludan con **tres golpes**"
        knowledge.emphases[id] = "tres golpes"

        fun lastDocumentFields() =
            indexer.documents
                .last()
                .fields
                .associate { it.key to it.text }
        update(id, OrganizationChanges(description = Change.Set("Comerciantes")))
        assertEquals("Se saludan con **tres golpes**", lastDocumentFields()["commonKnowledge"])
        assertEquals("tres golpes", lastDocumentFields()["commonKnowledgeEmphasis"])
        rewrite(id, MentionField.DESCRIPTION, "Otros")
        assertEquals("Se saludan con **tres golpes**", lastDocumentFields()["commonKnowledge"])
        assertEquals("tres golpes", lastDocumentFields()["commonKnowledgeEmphasis"])
        val described = OrganizationDescriber(repository, knowledge).searchDocument(id)
        assertEquals("tres golpes", described?.fields?.single { it.key == "commonKnowledgeEmphasis" }?.text)
        assertTrue(described?.fields?.single { it.key == "commonKnowledge" }?.markdown == true)
    }

    @Test
    fun `a change of name or disambiguator tells the members to reindex, nothing else does`() {
        val organization = create(NewOrganization("Gremio de la Marea"))
        update(organization.id, OrganizationChanges(description = Change.Set("Comerciantes")))
        update(organization.id, OrganizationChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList(), renamed)
        update(organization.id, OrganizationChanges(name = Change.Set("Hermandad del Faro")))
        update(organization.id, OrganizationChanges(disambiguator = Change.Set("de Ventormenta")))
        assertEquals(listOf(organization.id, organization.id), renamed)
        update(organization.id, OrganizationChanges(disambiguator = Change.Set("de Ventormenta")))
        assertEquals(2, renamed.size)
    }

    @Test
    fun `new texts are synchronised and stored canonical`() {
        val organization =
            create(NewOrganization("Gremio", description = "Lo fundó el viejo", secret = "Teme al viejo"))
        assertEquals("Lo fundó el nuevo", organization.description)
        assertEquals("Teme al nuevo", organization.secret)
        assertEquals(
            listOf(
                MentionCall(organization.id, MentionField.DESCRIPTION, "Lo fundó el viejo"),
                MentionCall(organization.id, MentionField.SECRET, "Teme al viejo"),
            ),
            mentions.calls,
        )
    }

    @Test
    fun `only the texts that are set are synchronised`() {
        val id = create(NewOrganization("Gremio")).id
        mentions.calls.clear()
        update(id, OrganizationChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList<MentionCall>(), mentions.calls)
        val updated = update(id, OrganizationChanges(description = Change.Set("Del viejo")))
        assertEquals("Del nuevo", updated.description)
        assertEquals(listOf(MentionCall(id, MentionField.DESCRIPTION, "Del viejo")), mentions.calls)
    }

    @Test
    fun `a change of name or disambiguator is reported to the mentions, other changes are not`() {
        val id = create(NewOrganization("Gremio")).id
        update(id, OrganizationChanges(types = Change.Set(listOf("gremio"))))
        assertEquals(emptyList<Uuid>(), mentionRenames.ids)
        update(id, OrganizationChanges(name = Change.Set("Gremio Mayor")))
        update(id, OrganizationChanges(disambiguator = Change.Set("del puerto")))
        assertEquals(listOf(id, id), mentionRenames.ids)
        assertEquals(listOf(id, id), renamed)
    }

    @Test
    fun `rewriting a text keeps updatedAt and reindexes`() {
        val id = create(NewOrganization("Gremio")).id
        val before = repository.rows.getValue(id)
        val documents = indexer.documents.size
        rewrite(id, MentionField.SECRET, "Vigila a Elira")
        val after = repository.rows.getValue(id)
        assertEquals("Vigila a Elira", after.secret)
        assertEquals(before.updatedAt, after.updatedAt)
        assertEquals(documents + 1, indexer.documents.size)
        assertFailsWith<IllegalArgumentException> { rewrite(id, MentionField.BONDS, "x") }
        assertFailsWith<OrganizationNotFound> { rewrite(Uuid.random(), MentionField.SECRET, "x") }
    }

    private val deletionLinks = RecordingDeletionLinks()
    private val removedDocuments = mutableListOf<Uuid>()
    private val delete =
        DeleteOrganization(
            repository,
            deletionLinks,
            knowledge,
            OrganizationDocumentRemover {
                removedDocuments +=
                    it
            },
            ImmediateTransactions,
        )
    private val deletionImpact = OrganizationDeletionImpact(repository, deletionLinks, knowledge)

    @Test
    fun `deleting removes the row, its links and its search document, and unknown ids fail`() {
        val id = create(NewOrganization("Gremio de la Marea")).id
        delete(id)
        assertEquals(emptyMap(), repository.rows)
        assertEquals(listOf(id), deletionLinks.removed)
        assertEquals(listOf(id), removedDocuments)
        assertFailsWith<OrganizationNotFound> { delete(id) }
        assertEquals(listOf(id), deletionLinks.removed)
    }

    @Test
    fun `deleting freezes the last name in the copies before the links go, the impact counts the copies kept`() {
        val id = create(NewOrganization("Gremio de la Marea")).id
        knowledge.copies[id] = 2
        assertEquals(2, deletionImpact(id).copiesKept)
        delete(id)
        assertEquals(listOf(id to "Gremio de la Marea"), knowledge.removed)
    }

    @Test
    fun `the impact gives the name and the counts and changes nothing`() {
        val id = create(NewOrganization("Gremio de la Marea")).id
        val impact = deletionImpact(id)
        assertEquals("Gremio de la Marea", impact.name)
        assertEquals(deletionLinks.ties, impact.ties)
        assertEquals(emptyList(), deletionLinks.removed)
        assertEquals(setOf(id), repository.rows.keys)
        assertFailsWith<OrganizationNotFound> { deletionImpact(Uuid.random()) }
    }
}

private class RecordingDeletionLinks : OrganizationDeletionLinks {
    val removed = mutableListOf<Uuid>()
    var ties = OrganizationLinkTies(1, 2, 0, 3, 4, 5, 6)

    override fun ties(entityId: Uuid): OrganizationLinkTies = ties

    override fun removeAll(entityId: Uuid) {
        removed += entityId
    }
}
