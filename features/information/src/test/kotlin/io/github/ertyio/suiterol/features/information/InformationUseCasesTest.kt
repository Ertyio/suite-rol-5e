// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.information.application.AboutLinks
import io.github.ertyio.suiterol.features.information.application.CanonFilter
import io.github.ertyio.suiterol.features.information.application.CreateInfoItem
import io.github.ertyio.suiterol.features.information.application.DeleteInfoItem
import io.github.ertyio.suiterol.features.information.application.EntityRenamed
import io.github.ertyio.suiterol.features.information.application.GetInfoItem
import io.github.ertyio.suiterol.features.information.application.InfoDeletionImpact
import io.github.ertyio.suiterol.features.information.application.InfoDeletionLinks
import io.github.ertyio.suiterol.features.information.application.InfoFilter
import io.github.ertyio.suiterol.features.information.application.InfoItemChanges
import io.github.ertyio.suiterol.features.information.application.InfoItemDescriber
import io.github.ertyio.suiterol.features.information.application.InfoItemNotFound
import io.github.ertyio.suiterol.features.information.application.InfoItemRepository
import io.github.ertyio.suiterol.features.information.application.InfoLinkTies
import io.github.ertyio.suiterol.features.information.application.InfoSearchIndexer
import io.github.ertyio.suiterol.features.information.application.LinkAbout
import io.github.ertyio.suiterol.features.information.application.ListInfoItems
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.information.application.PlainText
import io.github.ertyio.suiterol.features.information.application.RewriteInfoText
import io.github.ertyio.suiterol.features.information.application.TextMentions
import io.github.ertyio.suiterol.features.information.application.UnlinkAbout
import io.github.ertyio.suiterol.features.information.application.UpdateInfoItem
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class FakeRepository : InfoItemRepository {
    val rows = linkedMapOf<Uuid, InfoItem>()

    override fun insert(item: InfoItem) {
        rows[item.id] = item
    }

    override fun update(item: InfoItem) {
        rows[item.id] = item
    }

    override fun find(id: Uuid): InfoItem? = rows[id]

    override fun delete(id: Uuid) {
        rows.remove(id)
    }

    override fun all(
        draft: Boolean?,
        rumor: Boolean?,
    ): List<InfoItem> =
        rows.values
            .filter { (draft == null || it.draft == draft) && (rumor == null || it.rumor == rumor) }
            .sortedByDescending { it.updatedAt }

    override fun count(): Int = rows.size
}

private class FakeIndexer : InfoSearchIndexer {
    val documents = linkedMapOf<EntityRef, SearchDocument>()

    override fun index(document: SearchDocument) {
        documents[document.ref] = document
    }

    override fun remove(ref: EntityRef) {
        documents.remove(ref)
    }
}

/** The `links` removal as the fake sees it: it drops the `ABOUT` links of the item and records the call. */
private class FakeDeletionLinks(
    private val about: FakeAbout,
) : InfoDeletionLinks {
    val removed = mutableListOf<Uuid>()
    var ties = InfoLinkTies(0, 0, 0, 0, 0, 0, 0)

    override fun ties(itemId: Uuid): InfoLinkTies = ties

    override fun removeAll(itemId: Uuid) {
        removed += itemId
        about.removeAll(itemId)
    }
}

private class FakeAbout : AboutLinks {
    val known = mutableMapOf<Uuid, EntitySummary>()
    val links = linkedSetOf<Pair<Uuid, Uuid>>()

    fun entity(name: String): Uuid {
        val ref = EntityRef(EntityType.NPC, Uuid.generateV7())
        known[ref.id] = EntitySummary(ref, name)
        return ref.id
    }

    override fun add(
        itemId: Uuid,
        entityId: Uuid,
    ): Boolean {
        check(entityId in known) { "unknown entity" }
        return links.add(itemId to entityId)
    }

    override fun remove(
        itemId: Uuid,
        entityId: Uuid,
    ): Boolean = links.remove(itemId to entityId)

    override fun targetsOf(itemIds: Collection<Uuid>): Map<Uuid, List<EntitySummary>> =
        links
            .filter { it.first in itemIds }
            .groupBy({ it.first }, { known.getValue(it.second) })

    override fun itemsAbout(entityId: Uuid): Set<Uuid> =
        links.filter { it.second == entityId }.mapTo(mutableSetOf()) { it.first }

    /** The items that mention each entity. */
    val mentioning = mutableMapOf<Uuid, Set<Uuid>>()

    override fun itemsMentioning(entityId: Uuid): Set<Uuid> = mentioning[entityId].orEmpty()

    override fun removeAll(itemId: Uuid) {
        links.removeAll { it.first == itemId }
    }
}

/** One call of [TextMentions.sync]. */
private data class MentionCall(
    val entityId: Uuid,
    val field: MentionField,
    val markdown: String?,
)

/** Records the syncs and canonicalises the text by replacing "viejo" with "nuevo", as a rename would. */
private class FakeMentions : TextMentions {
    val calls = mutableListOf<MentionCall>()

    override fun sync(
        entityId: Uuid,
        field: MentionField,
        markdown: String?,
    ): String? {
        calls += MentionCall(entityId, field, markdown)
        return markdown?.replace("viejo", "nuevo")
    }
}

private class FakeRenamed : EntityRenamed {
    val ids = mutableListOf<Uuid>()

    override fun renamed(entityId: Uuid) {
        ids += entityId
    }
}

private object Direct : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}

/** Each reading moves the clock one second, so the order of the changes is visible. */
private class TickingClock : Clock {
    private var current = Instant.parse("2026-01-01T10:00:00Z")

    override fun now(): Instant {
        current += 1.seconds
        return current
    }
}

/** Drops `*` and `_` marks, which is all the tests need from the real converter. */
private val plain = PlainText { it.replace("*", "").replace("_", "") }

class InformationUseCasesTest {
    private val repository = FakeRepository()
    private val indexer = FakeIndexer()
    private val about = FakeAbout()
    private val clock = TickingClock()
    private val mentions = FakeMentions()
    private val renamed = FakeRenamed()
    private val create = CreateInfoItem(repository, indexer, about, plain, mentions, Direct, clock)
    private val get = GetInfoItem(repository, about, plain)
    private val update = UpdateInfoItem(repository, indexer, about, plain, mentions, renamed, Direct, clock)
    private val rewrite = RewriteInfoText(repository, indexer, plain, renamed, Direct)
    private val list = ListInfoItems(repository, about, plain)
    private val link = LinkAbout(repository, about, Direct, clock)
    private val unlink = UnlinkAbout(repository, about, Direct, clock)
    private val deletionLinks = FakeDeletionLinks(about)
    private val delete = DeleteInfoItem(repository, indexer, deletionLinks, Direct)
    private val deletionImpact = InfoDeletionImpact(get, deletionLinks)

    private fun names(filter: InfoFilter = InfoFilter()) = list(filter).map { it.displayName }

    @Test
    fun `a text alone creates a canon item without title, links or rumour mark, and indexes it`() {
        val view = create(NewInfoItem("  Valther vende mapas  "))
        assertEquals("Valther vende mapas", view.item.text)
        assertNull(view.item.title)
        assertFalse(view.item.draft)
        assertFalse(view.item.rumor)
        assertEquals(emptyList(), view.about)
        val document = indexer.documents.getValue(view.item.ref)
        assertEquals(listOf("text"), document.fields.map { it.key })
        assertTrue(document.fields.single().markdown)
    }

    @Test
    fun `a title is indexed as the name and may be cleared`() {
        val view = create(NewInfoItem("Texto", title = " Mapas "))
        assertEquals("Mapas", view.displayName)
        assertEquals(
            listOf("name", "text"),
            indexer.documents
                .getValue(view.item.ref)
                .fields
                .map { it.key },
        )
        val cleared = update(view.item.id, InfoItemChanges(title = Change.Set(null)))
        assertEquals("Texto", cleared.displayName)
        assertEquals(
            listOf("text"),
            indexer.documents
                .getValue(view.item.ref)
                .fields
                .map { it.key },
        )
    }

    @Test
    fun `a blank text and over-long fields are refused and nothing is stored`() {
        val blank = assertFailsWith<InvalidFields> { create(NewInfoItem("   ")) }
        assertEquals(listOf("text" to FieldErrorCode.REQUIRED), blank.errors.map { it.field to it.code })
        val long = assertFailsWith<InvalidFields> { create(NewInfoItem("x".repeat(20_001), "y".repeat(121))) }
        assertEquals(setOf("title", "text"), long.errors.map { it.field }.toSet())
        create(NewInfoItem("x".repeat(20_000), "y".repeat(120)))
        assertEquals(1, repository.rows.size)
    }

    @Test
    fun `emptying the text keeps the stored one`() {
        val id = create(NewInfoItem("Texto")).item.id
        assertFailsWith<InvalidFields> { update(id, InfoItemChanges(text = Change.Set("  "))) }
        assertEquals("Texto", get(id).item.text)
    }

    @Test
    fun `the name without a title is the first 60 characters of the plain text, cut at a word`() {
        val long = "Se dice que bajo el faro de Puerto Gris hay una cámara sellada por el Gremio de la Marea"
        assertEquals("Se dice que bajo el faro de Puerto Gris hay una cámara…", create(NewInfoItem(long)).displayName)
        assertEquals("Valther vende mapas", create(NewInfoItem("**Valther** vende *mapas*")).displayName)
        assertEquals("a".repeat(60) + "…", create(NewInfoItem("a".repeat(61))).displayName)
        assertEquals("a".repeat(58) + " b", create(NewInfoItem("a".repeat(58) + " b")).displayName)
        assertEquals("uno dos", create(NewInfoItem("uno\n\ndos")).displayName)
    }

    @Test
    fun `an item is created already linked, and an unknown entity stops the creation`() {
        val elira = about.entity("Elira")
        val view = create(NewInfoItem("Elira debe dinero", aboutEntityId = elira))
        assertEquals(listOf("Elira"), view.about.map { it.name })
        assertFailsWith<IllegalStateException> { create(NewInfoItem("Sin dueño", aboutEntityId = Uuid.random())) }
    }

    @Test
    fun `marks are set and unset one by one and editing or linking keeps them`() {
        val elira = about.entity("Elira")
        val id = create(NewInfoItem("Valther es un espía")).item.id
        update(id, InfoItemChanges(draft = Change.Set(true)))
        val both = update(id, InfoItemChanges(rumor = Change.Set(true)))
        assertTrue(both.item.draft && both.item.rumor)
        val edited = update(id, InfoItemChanges(text = Change.Set("Valther espía"), title = Change.Set("Espía")))
        assertTrue(edited.item.draft && edited.item.rumor)
        link(id, elira)
        assertTrue(get(id).item.draft && get(id).item.rumor)
        val unmarked = update(id, InfoItemChanges(draft = Change.Set(false)))
        assertFalse(unmarked.item.draft)
        assertTrue(unmarked.item.rumor)
    }

    @Test
    fun `any change moves an item to the top, but linking twice or unlinking nothing does not`() {
        val elira = about.entity("Elira")
        val first = create(NewInfoItem("Uno")).item.id
        create(NewInfoItem("Dos"))
        assertEquals(listOf("Dos", "Uno"), names())
        link(first, elira)
        assertEquals(listOf("Uno", "Dos"), names())
        create(NewInfoItem("Tres"))
        link(first, elira)
        unlink(first, Uuid.random())
        assertEquals(listOf("Tres", "Uno", "Dos"), names())
        unlink(first, elira)
        assertEquals(listOf("Uno", "Tres", "Dos"), names())
    }

    @Test
    fun `the view filters by canon, rumour, links and entity`() {
        val elira = about.entity("Elira")
        val canon = create(NewInfoItem("Canon")).item.id
        val draft = create(NewInfoItem("Borrador")).item.id
        val rumor = create(NewInfoItem("Rumor")).item.id
        update(draft, InfoItemChanges(draft = Change.Set(true)))
        update(rumor, InfoItemChanges(rumor = Change.Set(true)))
        link(canon, elira)
        assertEquals(listOf("Borrador"), names(InfoFilter(canon = CanonFilter.DRAFT)))
        assertEquals(listOf("Canon", "Rumor"), names(InfoFilter(canon = CanonFilter.CANON)))
        assertEquals(listOf("Rumor"), names(InfoFilter(rumor = true)))
        assertEquals(listOf("Canon", "Borrador"), names(InfoFilter(rumor = false)))
        assertEquals(listOf("Canon"), names(InfoFilter(linked = true)))
        assertEquals(listOf("Rumor", "Borrador"), names(InfoFilter(linked = false)))
        assertEquals(listOf("Canon"), names(InfoFilter(entityId = elira)))
        assertEquals(emptyList(), names(InfoFilter(entityId = Uuid.random())))
        assertEquals(emptyList(), names(InfoFilter(canon = CanonFilter.DRAFT, entityId = elira)))
    }

    @Test
    fun `the deletion impact names the item and reports the counts of links without changing anything`() {
        val id = create(NewInfoItem("Valther vende mapas", title = "Plan del muelle")).item.id
        deletionLinks.ties = InfoLinkTies(0, 0, 0, 0, 2, 0, 3)
        val impact = deletionImpact(id)
        assertEquals("Plan del muelle", impact.name)
        assertEquals(2, impact.ties.about)
        assertEquals(3, impact.ties.mentionedIn)
        assertEquals(emptyList(), deletionLinks.removed)
        assertEquals(setOf(id), repository.rows.keys)
        assertFailsWith<InfoItemNotFound> { deletionImpact(Uuid.random()) }
    }

    @Test
    fun `deleting removes the item, its links and its search document, and unknown ids fail`() {
        val elira = about.entity("Elira")
        val id = create(NewInfoItem("Texto", aboutEntityId = elira)).item.id
        delete(id)
        assertEquals(emptyMap(), repository.rows)
        assertEquals(emptySet(), about.links)
        assertEquals(listOf(id), deletionLinks.removed)
        assertEquals(emptyMap(), indexer.documents)
        assertTrue(elira in about.known)
        assertFailsWith<InfoItemNotFound> { delete(id) }
        assertFailsWith<InfoItemNotFound> { get(id) }
        assertFailsWith<InfoItemNotFound> { link(id, elira) }
        assertFailsWith<InfoItemNotFound> { update(id, InfoItemChanges()) }
    }

    @Test
    fun `the describer gives the display name, the marks and the search document`() {
        val describer = InfoItemDescriber(repository, plain)
        val id = create(NewInfoItem("**Texto**")).item.id
        update(id, InfoItemChanges(rumor = Change.Set(true)))
        val summary = describer.summary(id)!!
        assertEquals(EntityType.INFORMATION, summary.ref.type)
        assertEquals("Texto", summary.name)
        assertTrue(summary.rumor)
        assertFalse(summary.draft)
        assertEquals(
            "**Texto**",
            describer
                .searchDocument(id)!!
                .fields
                .single()
                .text,
        )
        assertNull(describer.summary(Uuid.random()))
        assertNull(describer.searchDocument(Uuid.random()))
    }

    @Test
    fun `a new text is synchronised and stored canonical`() {
        val view = create(NewInfoItem("Habla el viejo"))
        assertEquals("Habla el nuevo", view.item.text)
        assertEquals(listOf(MentionCall(view.item.id, MentionField.TEXT, "Habla el viejo")), mentions.calls)
        assertEquals(
            "Habla el nuevo",
            indexer.documents
                .getValue(view.item.ref)
                .fields
                .single()
                .text,
        )
    }

    @Test
    fun `only a text that is set is synchronised`() {
        val id = create(NewInfoItem("Texto")).item.id
        mentions.calls.clear()
        update(id, InfoItemChanges(rumor = Change.Set(true)))
        assertEquals(emptyList<MentionCall>(), mentions.calls)
        val view = update(id, InfoItemChanges(text = Change.Set("otro viejo")))
        assertEquals("otro nuevo", view.item.text)
        assertEquals(listOf(MentionCall(id, MentionField.TEXT, "otro viejo")), mentions.calls)
    }

    @Test
    fun `a rename is reported when the display name changes and not otherwise`() {
        val titled = create(NewInfoItem("Texto", title = "Plan")).item.id
        update(titled, InfoItemChanges(text = Change.Set("Otro texto"), rumor = Change.Set(true)))
        assertEquals(emptyList<Uuid>(), renamed.ids)
        update(titled, InfoItemChanges(title = Change.Set("Plan B")))
        update(titled, InfoItemChanges(title = Change.Set(null)))
        assertEquals(listOf(titled, titled), renamed.ids)
        renamed.ids.clear()
        update(titled, InfoItemChanges(text = Change.Set("Texto final")))
        assertEquals(listOf(titled), renamed.ids)
    }

    @Test
    fun `rewriting a text keeps updatedAt, reindexes, and reports the rename of an untitled item`() {
        val untitled = create(NewInfoItem("Habla Elira")).item
        val titled = create(NewInfoItem("Habla Elira", title = "Plan")).item
        rewrite(untitled.id, MentionField.TEXT, "Habla Elira Vance")
        rewrite(titled.id, MentionField.TEXT, "Habla Elira Vance")
        assertEquals(untitled.updatedAt, repository.rows.getValue(untitled.id).updatedAt)
        assertEquals("Habla Elira Vance", repository.rows.getValue(titled.id).text)
        assertEquals(
            "Habla Elira Vance",
            indexer.documents
                .getValue(titled.ref)
                .fields
                .last()
                .text,
        )
        assertEquals(listOf(untitled.id), renamed.ids)
        assertFailsWith<IllegalArgumentException> { rewrite(titled.id, MentionField.SECRET, "x") }
        assertFailsWith<InfoItemNotFound> { rewrite(Uuid.random(), MentionField.TEXT, "x") }
    }

    @Test
    fun `the entity filter also takes the items that mention the entity`() {
        val elira = about.entity("Elira")
        val about1 = create(NewInfoItem("Sobre ella", aboutEntityId = elira)).item.id
        val mentions1 = create(NewInfoItem("La menciona")).item.id
        create(NewInfoItem("Otra"))
        about.mentioning[elira] = setOf(mentions1, about1)
        assertEquals(setOf("Sobre ella", "La menciona"), names(InfoFilter(entityId = elira)).toSet())
        assertEquals(listOf("La menciona"), names(InfoFilter(entityId = elira, linked = false)))
    }
}
