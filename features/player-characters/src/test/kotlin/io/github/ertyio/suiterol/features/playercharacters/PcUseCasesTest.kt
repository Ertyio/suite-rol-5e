// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.playercharacters.application.CampaignRoles
import io.github.ertyio.suiterol.features.playercharacters.application.CreatePc
import io.github.ertyio.suiterol.features.playercharacters.application.DeletePc
import io.github.ertyio.suiterol.features.playercharacters.application.DuplicatePcName
import io.github.ertyio.suiterol.features.playercharacters.application.GetPc
import io.github.ertyio.suiterol.features.playercharacters.application.ListPcs
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.features.playercharacters.application.PcChanges
import io.github.ertyio.suiterol.features.playercharacters.application.PcDeletionImpact
import io.github.ertyio.suiterol.features.playercharacters.application.PcDeletionLinks
import io.github.ertyio.suiterol.features.playercharacters.application.PcDescriber
import io.github.ertyio.suiterol.features.playercharacters.application.PcDocumentRemover
import io.github.ertyio.suiterol.features.playercharacters.application.PcKnowledge
import io.github.ertyio.suiterol.features.playercharacters.application.PcLinkTies
import io.github.ertyio.suiterol.features.playercharacters.application.PcLocationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcNotFound
import io.github.ertyio.suiterol.features.playercharacters.application.PcOrganizationNames
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import io.github.ertyio.suiterol.features.playercharacters.application.PcSearchIndexer
import io.github.ertyio.suiterol.features.playercharacters.application.RewritePcText
import io.github.ertyio.suiterol.features.playercharacters.application.SuggestPcRoles
import io.github.ertyio.suiterol.features.playercharacters.application.UpdatePc
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : PcRepository {
    val rows = linkedMapOf<Uuid, PlayerCharacter>()

    override fun insert(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun update(pc: PlayerCharacter) {
        rows[pc.id] = pc
    }

    override fun find(id: Uuid): PlayerCharacter? = rows[id]

    override fun findByNameKey(key: NameKey): List<PlayerCharacter> = rows.values.filter { NameKey.of(it.name) == key }

    override fun all(): List<PlayerCharacter> = rows.values.toList()

    override fun allRoles(): List<String> = rows.values.flatMap { it.roles }.distinct()

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun count(): Int = rows.size

    override fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    ) {
        rows[id] = rows.getValue(id).copy(portraitImageId = imageId)
    }

    override fun clearPortrait(imageId: Uuid) {
        rows.replaceAll { _, pc -> if (pc.portraitImageId == imageId) pc.copy(portraitImageId = null) else pc }
    }

    override fun withPortrait(): List<PlayerCharacter> = rows.values.filter { it.portraitImageId != null }
}

private class RecordingIndexer : PcSearchIndexer {
    val documents = mutableListOf<SearchDocument>()

    override fun index(document: SearchDocument) {
        documents += document
    }
}

private class CountingTransactions : TransactionRunner {
    var runs = 0

    override fun <T> inTransaction(block: () -> T): T {
        runs++
        return block()
    }
}

private class FakeOrganizationNames : PcOrganizationNames {
    val names = mutableMapOf<Uuid, List<String>>()

    override fun of(pcId: Uuid): List<String> = names[pcId].orEmpty()
}

private class FakeLocationNames : PcLocationNames {
    val names = mutableMapOf<Uuid, List<String>>()

    override fun of(pcId: Uuid): List<String> = names[pcId].orEmpty()
}

private class FakeCampaignRoles : CampaignRoles {
    var roles = listOf<String>()

    override fun all(): List<String> = roles
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-01-01T10:00:00Z")
}

class PcUseCasesTest {
    private val repository = FakeRepository()
    private val indexer = RecordingIndexer()
    private val transactions = CountingTransactions()
    private val mentions = RecordingMentions()
    private val renamed = RecordingRenamed()
    private val create = CreatePc(repository, indexer, mentions, transactions, FixedClock)
    private val organizationNames = FakeOrganizationNames()
    private val locationNames = FakeLocationNames()
    private val campaignRoles = FakeCampaignRoles()
    private val update =
        UpdatePc(repository, indexer, organizationNames, locationNames, mentions, renamed, transactions, FixedClock)
    private val rewrite = RewritePcText(repository, indexer, organizationNames, locationNames, transactions)

    private fun fieldErrors(block: () -> Unit): List<FieldError> = assertFailsWith<InvalidFields> { block() }.errors

    @Test
    fun `creates an active PC with only a name and indexes it in the transaction`() {
        val pc = create(NewPc("  Kael "))
        assertEquals("Kael", pc.name)
        assertTrue(pc.active)
        assertNull(pc.player)
        assertEquals(pc, GetPc(repository)(pc.id))
        assertEquals(1, transactions.runs)
        assertEquals(
            EntityType.PC,
            indexer.documents
                .single()
                .ref.type,
        )
    }

    @Test
    fun `an empty name and long fields are rejected and nothing is saved`() {
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), fieldErrors { create(NewPc(" ")) })
        val long = "x".repeat(10_001)
        assertEquals(
            listOf(
                FieldError("name", FieldErrorCode.TOO_LONG),
                FieldError("disambiguator", FieldErrorCode.TOO_LONG),
                FieldError("player", FieldErrorCode.TOO_LONG),
                FieldError("description", FieldErrorCode.TOO_LONG),
                FieldError("bonds", FieldErrorCode.TOO_LONG),
            ),
            fieldErrors { create(NewPc("x".repeat(121), "x".repeat(61), "x".repeat(121), long, long)) },
        )
        assertEquals(0, repository.rows.size)
        assertEquals(0, indexer.documents.size)
    }

    @Test
    fun `the same name is a duplicate unless the disambiguator is new`() {
        val first = create(NewPc("Kael"))
        val error = assertFailsWith<DuplicatePcName> { create(NewPc(" KAEL ")) }
        assertEquals(listOf(first.id), error.matches.map { it.id })
        create(NewPc("Kael", "el joven"))
        assertFailsWith<DuplicatePcName> { create(NewPc("kael", "El Joven")) }
    }

    @Test
    fun `update merges, absent is kept and null clears and active toggles`() {
        val pc = create(NewPc("Kael", player = "Marta", description = "Guerrero"))
        val changed = update(pc.id, PcChanges(description = Change.Set(null), bonds = Change.Set("Hermano de Elira")))
        assertEquals("Marta", changed.player)
        assertNull(changed.description)
        assertEquals("Hermano de Elira", changed.bonds)
        assertTrue(changed.active)
        assertEquals(false, update(pc.id, PcChanges(active = false)).active)
        assertEquals("Marta", repository.find(pc.id)?.player)
        assertEquals(true, update(pc.id, PcChanges(active = true)).active)
    }

    @Test
    fun `update reindexes and validates`() {
        val pc = create(NewPc("Kael"))
        update(pc.id, PcChanges(player = Change.Set("Lucía")))
        assertTrue(
            indexer.documents
                .last()
                .fields
                .any { it.key == "player" && it.text == "Lucía" },
        )
        assertEquals(
            listOf(FieldError("bonds", FieldErrorCode.TOO_LONG)),
            fieldErrors { update(pc.id, PcChanges(bonds = Change.Set("x".repeat(10_001)))) },
        )
        assertFailsWith<PcNotFound> { update(Uuid.generateV7(), PcChanges()) }
    }

    @Test
    fun `renaming into another PC's name is a duplicate, keeping the own name is not`() {
        create(NewPc("Kael"))
        val lyra = create(NewPc("Lyra"))
        assertFailsWith<DuplicatePcName> { update(lyra.id, PcChanges(name = Change.Set("kael"))) }
        update(lyra.id, PcChanges(name = Change.Set("LYRA")))
    }

    @Test
    fun `the list is alphabetical ignoring case and accents, active or not`() {
        create(NewPc("Zoe"))
        val agata = create(NewPc("Ágata"))
        create(NewPc("bruno"))
        update(agata.id, PcChanges(active = false))
        val listed = ListPcs(repository)()
        assertEquals(listOf("Ágata", "bruno", "Zoe"), listed.map { it.name })
        assertEquals(listOf(false, true, true), listed.map { it.active })
    }

    @Test
    fun `the describer marks inactive PCs and exposes the search fields`() {
        val pc = create(NewPc("Kael", "el joven", "Marta", "Guerrero", "Hermano de Elira"))
        val describer = PcDescriber(repository, organizationNames, locationNames)
        assertEquals(false, describer.summary(pc.id)?.inactive)
        update(pc.id, PcChanges(active = false))
        assertEquals(true, describer.summary(pc.id)?.inactive)
        assertEquals(
            listOf("name", "disambiguator", "player", "description", "bonds"),
            describer.searchDocument(pc.id)?.fields?.map { it.key },
        )
        assertNull(describer.summary(Uuid.generateV7()))
    }

    @Test
    fun `the search document and every update carry the organizations of the PC`() {
        val pc = create(NewPc("Kael"))
        val describer = PcDescriber(repository, organizationNames, locationNames)
        assertNull(describer.searchDocument(pc.id)?.fields?.find { it.key == "organizations" })
        organizationNames.names[pc.id] = listOf("Gremio de la Marea")
        val field = describer.searchDocument(pc.id)!!.fields.single { it.key == "organizations" }
        assertEquals("Gremio de la Marea", field.text)
        assertEquals(false, field.secret)
        update(pc.id, PcChanges(player = Change.Set("Marta")))
        assertEquals(
            "Gremio de la Marea",
            indexer.documents
                .last()
                .fields
                .single { it.key == "organizations" }
                .text,
        )
    }

    @Test
    fun `new texts are synchronised and stored canonical`() {
        val pc = create(NewPc("Kael", description = "Amigo del viejo", bonds = "Deuda con el viejo"))
        assertEquals("Amigo del nuevo", pc.description)
        assertEquals("Deuda con el nuevo", pc.bonds)
        assertEquals(
            listOf(
                MentionCall(pc.id, MentionField.DESCRIPTION, "Amigo del viejo"),
                MentionCall(pc.id, MentionField.BONDS, "Deuda con el viejo"),
            ),
            mentions.calls,
        )
    }

    @Test
    fun `only the texts that are set are synchronised`() {
        val id = create(NewPc("Kael")).id
        mentions.calls.clear()
        update(id, PcChanges(player = Change.Set("Ana")))
        assertEquals(emptyList<MentionCall>(), mentions.calls)
        val updated = update(id, PcChanges(bonds = Change.Set("Debe al viejo")))
        assertEquals("Debe al nuevo", updated.bonds)
        assertEquals(listOf(MentionCall(id, MentionField.BONDS, "Debe al viejo")), mentions.calls)
    }

    @Test
    fun `a change of name or disambiguator is reported to the mentions, other changes are not`() {
        val id = create(NewPc("Kael")).id
        update(id, PcChanges(player = Change.Set("Ana"), active = false))
        assertEquals(emptyList<Uuid>(), renamed.ids)
        update(id, PcChanges(name = Change.Set("Kael Vos")))
        update(id, PcChanges(disambiguator = Change.Set("el joven")))
        assertEquals(listOf(id, id), renamed.ids)
    }

    @Test
    fun `rewriting a text keeps updatedAt and reindexes`() {
        val id = create(NewPc("Kael")).id
        val before = repository.rows.getValue(id)
        val documents = indexer.documents.size
        rewrite(id, MentionField.BONDS, "Debe a Elira")
        val after = repository.rows.getValue(id)
        assertEquals("Debe a Elira", after.bonds)
        assertEquals(before.updatedAt, after.updatedAt)
        assertEquals(documents + 1, indexer.documents.size)
        assertEquals(emptyList<Uuid>(), renamed.ids)
        assertFailsWith<IllegalArgumentException> { rewrite(id, MentionField.SECRET, "x") }
        assertFailsWith<PcNotFound> { rewrite(Uuid.random(), MentionField.BONDS, "x") }
    }

    private val deletionLinks = RecordingDeletionLinks()
    private val knowledge = RecordingPcKnowledge()
    private val removedDocuments = mutableListOf<Uuid>()
    private val delete =
        DeletePc(repository, deletionLinks, knowledge, PcDocumentRemover { removedDocuments += it }, transactions)
    private val deletionImpact = PcDeletionImpact(repository, deletionLinks, knowledge)

    @Test
    fun `deleting deletes the copies of common knowledge and the impact counts them`() {
        val id = create(NewPc("Kael")).id
        knowledge.copies[id] = 3
        assertEquals(3, deletionImpact(id).copies)
        delete(id)
        assertEquals(listOf(id), knowledge.removed)
        assertFailsWith<PcNotFound> { delete(id) }
        assertEquals(listOf(id), knowledge.removed)
    }

    @Test
    fun `deleting removes the row, its links and its search document, and unknown ids fail`() {
        val id = create(NewPc("Kael")).id
        delete(id)
        assertEquals(emptyMap(), repository.rows)
        assertEquals(listOf(id), deletionLinks.removed)
        assertEquals(listOf(id), removedDocuments)
        assertFailsWith<PcNotFound> { delete(id) }
        assertEquals(listOf(id), deletionLinks.removed)
    }

    @Test
    fun `the impact gives the name and the counts and changes nothing`() {
        val id = create(NewPc("Kael")).id
        val impact = deletionImpact(id)
        assertEquals("Kael", impact.name)
        assertEquals(deletionLinks.ties, impact.ties)
        assertEquals(emptyList(), deletionLinks.removed)
        assertEquals(setOf(id), repository.rows.keys)
        assertFailsWith<PcNotFound> { deletionImpact(Uuid.random()) }
    }

    @Test
    fun `roles are trimmed, deduplicated ignoring case, kept in order and indexed as tags`() {
        val pc = create(NewPc("Borin", roles = listOf("mercenario", "  Mercenario ", "líder")))
        assertEquals(listOf("mercenario", "líder"), pc.roles)
        assertEquals(
            "mercenario, líder",
            indexer.documents
                .single()
                .fields
                .single { it.key == "tags" }
                .text,
        )
        assertEquals(listOf("explorador"), update(pc.id, PcChanges(roles = Change.Set(listOf("explorador")))).roles)
        assertEquals(listOf("explorador"), update(pc.id, PcChanges(player = Change.Set("Ana"))).roles)
        assertEquals(emptyList(), update(pc.id, PcChanges(roles = Change.Set(emptyList()))).roles)
    }

    @Test
    fun `a role longer than 40 characters is rejected and nothing changes`() {
        val pc = create(NewPc("Borin", roles = listOf("mercenario")))
        assertEquals(
            listOf(FieldError("roles", FieldErrorCode.TOO_LONG)),
            fieldErrors { update(pc.id, PcChanges(roles = Change.Set(listOf("x".repeat(41))))) },
        )
        assertEquals(listOf("mercenario"), repository.find(pc.id)?.roles)
    }

    @Test
    fun `the search document carries the known locations and a rewrite keeps them`() {
        val pc = create(NewPc("Mira"))
        locationNames.names[pc.id] = listOf("Puerto Gris", "Costa")
        update(pc.id, PcChanges(player = Change.Set("Ana")))
        val text = {
            indexer.documents
                .last()
                .fields
                .single { it.key == "locations" }
                .text
        }
        assertEquals("Puerto Gris, Costa", text())
        rewrite(pc.id, MentionField.BONDS, "Texto")
        assertEquals("Puerto Gris, Costa", text())
        assertEquals(
            "Puerto Gris, Costa",
            PcDescriber(repository, organizationNames, locationNames)
                .searchDocument(pc.id)!!
                .fields
                .single {
                    it.key ==
                        "locations"
                }.text,
        )
    }

    @Test
    fun `suggests the union of roles that start with the text, once per case variant, sorted`() {
        campaignRoles.roles = listOf("mercenario", "Mercader", "MERCENARIO", "explorador")
        val suggest = SuggestPcRoles(campaignRoles)
        assertEquals(listOf("MERCENARIO", "Mercader").sortedBy { NameKey.of(it).value }, suggest("mer"))
        assertEquals(listOf("explorador"), suggest("EXP"))
        assertEquals(emptyList(), suggest("zzz"))
    }
}

private class RecordingDeletionLinks : PcDeletionLinks {
    val removed = mutableListOf<Uuid>()
    var ties = PcLinkTies(1, 2, 0, 3, 4, 5, 6)

    override fun ties(entityId: Uuid): PcLinkTies = ties

    override fun removeAll(entityId: Uuid) {
        removed += entityId
    }
}

private class RecordingPcKnowledge : PcKnowledge {
    val copies = mutableMapOf<Uuid, Int>()
    val removed = mutableListOf<Uuid>()

    override fun copiesOf(pcId: Uuid): Int = copies[pcId] ?: 0

    override fun pcRemoved(pcId: Uuid) {
        removed += pcId
    }
}
