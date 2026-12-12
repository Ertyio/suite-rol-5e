// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.application.AboutSources
import io.github.ertyio.suiterol.features.links.application.AboutTargets
import io.github.ertyio.suiterol.features.links.application.AddAbout
import io.github.ertyio.suiterol.features.links.application.AddFrequents
import io.github.ertyio.suiterol.features.links.application.AddMember
import io.github.ertyio.suiterol.features.links.application.AddOperatesIn
import io.github.ertyio.suiterol.features.links.application.AddPcFrequents
import io.github.ertyio.suiterol.features.links.application.AddSpecialization
import io.github.ertyio.suiterol.features.links.application.AttitudesOfNpc
import io.github.ertyio.suiterol.features.links.application.AttitudesTowardsPc
import io.github.ertyio.suiterol.features.links.application.CategorySuggestions
import io.github.ertyio.suiterol.features.links.application.ClassHolders
import io.github.ertyio.suiterol.features.links.application.ClassLineage
import io.github.ertyio.suiterol.features.links.application.ClassNamesOfCharacters
import io.github.ertyio.suiterol.features.links.application.ClassesOf
import io.github.ertyio.suiterol.features.links.application.CountFreeRelations
import io.github.ertyio.suiterol.features.links.application.CreateFreeRelation
import io.github.ertyio.suiterol.features.links.application.DeleteFreeRelation
import io.github.ertyio.suiterol.features.links.application.EntityDirectory
import io.github.ertyio.suiterol.features.links.application.EntitySummaries
import io.github.ertyio.suiterol.features.links.application.FreeRelationRepository
import io.github.ertyio.suiterol.features.links.application.FrequentedLocations
import io.github.ertyio.suiterol.features.links.application.FrequentsChanged
import io.github.ertyio.suiterol.features.links.application.GetFreeRelation
import io.github.ertyio.suiterol.features.links.application.HighlightRelation
import io.github.ertyio.suiterol.features.links.application.HoldersOfItem
import io.github.ertyio.suiterol.features.links.application.InventoryOfNpc
import io.github.ertyio.suiterol.features.links.application.InventoryOfPc
import io.github.ertyio.suiterol.features.links.application.ItemsOfLocation
import io.github.ertyio.suiterol.features.links.application.KnowledgeSourcesOf
import io.github.ertyio.suiterol.features.links.application.LabelSuggestions
import io.github.ertyio.suiterol.features.links.application.LinkCounts
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.application.ListFreeRelations
import io.github.ertyio.suiterol.features.links.application.ListRelationRows
import io.github.ertyio.suiterol.features.links.application.LocationTree
import io.github.ertyio.suiterol.features.links.application.LocationsOfItem
import io.github.ertyio.suiterol.features.links.application.LocationsOfOrganization
import io.github.ertyio.suiterol.features.links.application.MemberOrganizations
import io.github.ertyio.suiterol.features.links.application.MembersOfOrganization
import io.github.ertyio.suiterol.features.links.application.MembershipChanged
import io.github.ertyio.suiterol.features.links.application.MentionedIn
import io.github.ertyio.suiterol.features.links.application.MentionedTexts
import io.github.ertyio.suiterol.features.links.application.MentionsRenamed
import io.github.ertyio.suiterol.features.links.application.NpcsOfLocation
import io.github.ertyio.suiterol.features.links.application.OrganizationDetails
import io.github.ertyio.suiterol.features.links.application.OrganizationsOfLocation
import io.github.ertyio.suiterol.features.links.application.OrganizationsOfNpc
import io.github.ertyio.suiterol.features.links.application.OrganizationsOfPc
import io.github.ertyio.suiterol.features.links.application.PcFrequents
import io.github.ertyio.suiterol.features.links.application.PcsAtLocation
import io.github.ertyio.suiterol.features.links.application.PcsOfLocation
import io.github.ertyio.suiterol.features.links.application.RelationSearchDocuments
import io.github.ertyio.suiterol.features.links.application.RelationsByKey
import io.github.ertyio.suiterol.features.links.application.RelationsChanged
import io.github.ertyio.suiterol.features.links.application.RelationsRemoved
import io.github.ertyio.suiterol.features.links.application.RemoveAbout
import io.github.ertyio.suiterol.features.links.application.RemoveAttitude
import io.github.ertyio.suiterol.features.links.application.RemoveEntityLinks
import io.github.ertyio.suiterol.features.links.application.RemoveFrequents
import io.github.ertyio.suiterol.features.links.application.RemoveHolding
import io.github.ertyio.suiterol.features.links.application.RemoveLocatedIn
import io.github.ertyio.suiterol.features.links.application.RemoveMember
import io.github.ertyio.suiterol.features.links.application.RemoveOperatesIn
import io.github.ertyio.suiterol.features.links.application.RemovePcFrequents
import io.github.ertyio.suiterol.features.links.application.RemoveSpecialization
import io.github.ertyio.suiterol.features.links.application.SetAttitude
import io.github.ertyio.suiterol.features.links.application.SetClass
import io.github.ertyio.suiterol.features.links.application.SetHolding
import io.github.ertyio.suiterol.features.links.application.SetLocatedIn
import io.github.ertyio.suiterol.features.links.application.SyncMentions
import io.github.ertyio.suiterol.features.links.application.UnhighlightRelation
import io.github.ertyio.suiterol.features.links.application.UnsetClass
import io.github.ertyio.suiterol.features.links.application.UpdateFreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.LabelUse
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.LinkHighlight
import io.github.ertyio.suiterol.features.links.domain.OrganizationInfo
import io.github.ertyio.suiterol.features.links.domain.ParentLink
import io.github.ertyio.suiterol.features.links.domain.relationKey
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

class FakeLinks : LinkRepository {
    val rows = mutableListOf<Link>()

    /** The free relations (spec 009); they count as `FREE_RELATION` links for [involving] and [deleteAllOf]. */
    val freeRelations = mutableListOf<FreeRelation>()

    override fun insertIfAbsent(link: Link): Boolean {
        require(link.kind != LinkKind.MENTION && link.kind != LinkKind.FREE_RELATION)
        if (rows.any { it.kind == link.kind && it.source == link.source && it.target == link.target }) return false
        rows += link
        return true
    }

    /** Highlights as (link id, holder id), like the table. */
    val highlights = mutableSetOf<Pair<Uuid, Uuid>>()

    override fun delete(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean {
        val gone = rows.filter { it.kind == kind && it.source.id == sourceId && it.target.id == targetId }
        highlights.removeAll { (linkId, _) -> gone.any { it.id == linkId } }
        return rows.removeAll(gone)
    }

    override fun find(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Link? = rows.firstOrNull { it.kind == kind && it.source.id == sourceId && it.target.id == targetId }

    override fun findById(id: Uuid): Link? = rows.firstOrNull { it.id == id }

    override fun updateAttitude(
        linkId: Uuid,
        attitude: String,
        note: String?,
    ) {
        rows.replaceAll { if (it.id == linkId) it.copy(attitude = attitude, note = note) else it }
    }

    override fun updateQuantity(
        linkId: Uuid,
        quantity: String?,
        unit: String?,
    ) {
        rows.replaceAll { if (it.id == linkId) it.copy(quantity = quantity, unit = unit) else it }
    }

    override fun addHighlight(
        linkId: Uuid,
        holderId: Uuid,
        createdAt: Instant,
    ) {
        highlights += linkId to holderId
    }

    override fun removeHighlight(
        linkId: Uuid,
        holderId: Uuid,
    ) {
        highlights -= linkId to holderId
    }

    override fun highlighted(holderId: Uuid): Set<Uuid> =
        highlights.filter { (_, holder) -> holder == holderId }.mapTo(mutableSetOf()) {
            it.first
        }

    override fun allHighlights(): List<LinkHighlight> =
        highlights.map { (linkId, holderId) -> LinkHighlight(linkId, holderId, Instant.fromEpochMilliseconds(0)) }

    override fun fromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ): List<Link> = rows.filter { it.kind == kind && it.source.id == sourceId }

    override fun fromSources(
        kind: LinkKind,
        sourceIds: Collection<Uuid>,
    ): List<Link> = rows.filter { it.kind == kind && it.source.id in sourceIds }

    override fun deleteFromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ) {
        rows.removeAll { it.kind == kind && it.source.id == sourceId }
    }

    override fun toTargets(
        kind: LinkKind,
        targetIds: Collection<Uuid>,
    ): List<Link> = rows.filter { it.kind == kind && it.target.id in targetIds }

    override fun replaceMentions(
        sourceId: Uuid,
        field: MentionField,
        links: List<Link>,
    ) {
        rows.removeAll { it.kind == LinkKind.MENTION && it.source.id == sourceId && it.field == field }
        rows += links
    }

    override fun ofKinds(
        kinds: Set<LinkKind>,
        entityId: Uuid?,
    ): List<Link> =
        rows
            .filter { it.kind in kinds && (entityId == null || it.source.id == entityId || it.target.id == entityId) }
            .sortedBy { it.createdAt }

    override fun specializationEdges(): List<Pair<Uuid, Uuid>> =
        rows.filter { it.kind == LinkKind.SPECIALIZES }.map { it.source.id to it.target.id }

    override fun involving(entityId: Uuid): List<Link> =
        rows.filter { it.source.id == entityId || it.target.id == entityId } +
            freeRelations
                .filter { it.source.id == entityId || it.target.id == entityId }
                .map { Link(it.id, LinkKind.FREE_RELATION, it.source, it.target, it.createdAt) }

    override fun highlightCountOf(entityId: Uuid): Int {
        val ids = involving(entityId).mapTo(mutableSetOf()) { it.id }
        return highlights.count { (linkId, holder) -> linkId in ids || holder == entityId }
    }

    override fun deleteAllOf(entityId: Uuid) {
        val gone = involving(entityId).mapTo(mutableSetOf()) { it.id }
        highlights.removeAll { (linkId, holder) -> linkId in gone || holder == entityId }
        rows.removeAll { it.id in gone }
        freeRelations.removeAll { it.id in gone }
    }
}

/** Free relations held in memory over the list of [FakeLinks], so that deleting an entity deletes them too. */
class FakeFreeRelations(
    private val links: FakeLinks,
) : FreeRelationRepository {
    override fun insert(relation: FreeRelation) {
        links.freeRelations += relation
    }

    override fun update(relation: FreeRelation) {
        links.freeRelations.replaceAll { if (it.id == relation.id) relation else it }
    }

    override fun find(id: Uuid): FreeRelation? = links.freeRelations.firstOrNull { it.id == id }

    override fun findByEnds(
        sourceId: Uuid,
        targetId: Uuid,
        labelKey: String,
    ): FreeRelation? =
        links.freeRelations.firstOrNull {
            it.source.id == sourceId && it.target.id == targetId && it.labelKey == labelKey
        }

    override fun delete(id: Uuid): Boolean = links.freeRelations.removeAll { it.id == id }

    override fun list(filter: FreeRelationFilter): List<FreeRelation> =
        links.freeRelations.filter { relation ->
            val ends = setOf(relation.source.id, relation.target.id)
            (filter.entityId == null || filter.entityId in ends) &&
                (filter.otherEntityId == null || filter.otherEntityId in ends) &&
                (filter.validity == null || filter.validity == relation.validity) &&
                (filter.categoryKey == null || relation.categories.any { relationKey(it) == filter.categoryKey })
        }

    override fun involving(entityId: Uuid): List<FreeRelation> =
        links.freeRelations.filter { it.source.id == entityId || it.target.id == entityId }

    override fun categories(): List<String> =
        links.freeRelations
            .flatMap { it.categories }
            .distinctBy(::relationKey)

    override fun labelUses(): List<LabelUse> =
        links.freeRelations
            .groupingBy { it.label to it.inverseLabel }
            .eachCount()
            .map { (pair, uses) -> LabelUse(pair.first, pair.second, uses) }
}

/** The pairs reported to [RelationsChanged], in order. */
class RecordingRelationsChanged : RelationsChanged {
    val pairs = mutableListOf<Pair<EntityRef, EntityRef>>()

    override fun changed(
        a: EntityRef,
        b: EntityRef,
    ) {
        pairs += a to b
    }

    fun clear() = pairs.clear()
}

class RecordingRelationsRemoved : RelationsRemoved {
    val ids = mutableListOf<Uuid>()

    override fun removed(entityId: Uuid) {
        ids += entityId
    }
}

/** The long texts of the entities, keyed by entity and field; records what was written. */
class FakeTexts : MentionedTexts {
    val texts = mutableMapOf<Pair<EntityRef, MentionField>, String>()
    val writes = mutableListOf<Triple<EntityRef, MentionField, String>>()

    /** Called after each write, as the owner of an untitled information item would report a rename. */
    var afterWrite: (EntityRef) -> Unit = {}

    override fun read(
        source: EntityRef,
        field: MentionField,
    ): String? = texts[source to field]

    override fun write(
        source: EntityRef,
        field: MentionField,
        markdown: String,
    ) {
        texts[source to field] = markdown
        writes += Triple(source, field, markdown)
        afterWrite(source)
    }
}

/** NPCs and locations (with parents) held in memory; plays both [EntityDirectory] and [LocationTree]. */
class FakeWorld :
    EntityDirectory,
    LocationTree,
    EntitySummaries {
    private val summaries = mutableMapOf<EntityRef, EntitySummary>()
    private val parents = mutableMapOf<Uuid, Uuid?>()

    fun npc(
        name: String,
        disambiguator: String? = null,
    ): Uuid = add(EntityType.NPC, name, disambiguator)

    fun location(
        name: String,
        parent: Uuid? = null,
    ): Uuid = add(EntityType.LOCATION, name, null).also { parents[it] = parent }

    fun pc(
        name: String,
        inactive: Boolean = false,
    ): Uuid = add(EntityType.PC, name, null, inactive)

    fun organization(
        name: String,
        disambiguator: String? = null,
    ): Uuid = add(EntityType.ORGANIZATION, name, disambiguator)

    fun information(name: String): Uuid = add(EntityType.INFORMATION, name, null)

    fun characterClass(name: String): Uuid = add(EntityType.CHARACTER_CLASS, name, null)

    fun item(
        name: String,
        disambiguator: String? = null,
    ): Uuid = add(EntityType.ITEM, name, disambiguator)

    private fun add(
        type: EntityType,
        name: String,
        disambiguator: String?,
        inactive: Boolean = false,
    ): Uuid {
        val ref = EntityRef(type, Uuid.generateV7())
        summaries[ref] = EntitySummary(ref, name, disambiguator, inactive)
        return ref.id
    }

    override fun summary(ref: EntityRef): EntitySummary? = summaries[ref]

    /** How many batch reads [summaries] served; a list must make one. */
    var batchReads = 0

    override fun summaries(refs: Collection<EntityRef>): Map<EntityRef, EntitySummary> {
        batchReads++
        return refs.mapNotNull { ref -> summaries[ref]?.let { ref to it } }.toMap()
    }

    fun rename(
        ref: EntityRef,
        name: String,
    ) {
        summaries[ref] = summaries.getValue(ref).copy(name = name)
    }

    fun touch(
        ref: EntityRef,
        updatedAt: Instant,
    ) {
        summaries[ref] = summaries.getValue(ref).copy(updatedAt = updatedAt)
    }

    fun forget(ref: EntityRef) {
        summaries.remove(ref)
    }

    override fun path(locationId: Uuid): List<EntitySummary> {
        val path = mutableListOf<EntitySummary>()
        var current: Uuid? = locationId
        while (current != null) {
            path.add(0, summaries[EntityRef(EntityType.LOCATION, current)] ?: return emptyList())
            current = parents[current]
        }
        return path
    }

    override fun descendants(locationId: Uuid): List<EntitySummary> =
        parents.keys
            .filter { it != locationId && generateSequence(it) { id -> parents[id] }.any { id -> id == locationId } }
            .mapNotNull { summaries[EntityRef(EntityType.LOCATION, it)] }

    override fun parentLinks(): List<ParentLink> =
        parents.mapNotNull { (childId, parentId) ->
            val child = summaries[EntityRef(EntityType.LOCATION, childId)] ?: return@mapNotNull null
            val parent = parentId?.let { summaries[EntityRef(EntityType.LOCATION, it)] } ?: return@mapNotNull null
            ParentLink(child, parent, child.updatedAt ?: Instant.fromEpochMilliseconds(0))
        }

    override fun children(locationId: Uuid): List<EntitySummary> =
        parents
            .filterValues { it == locationId }
            .keys
            .mapNotNull { summaries[EntityRef(EntityType.LOCATION, it)] }

    /** Moves the location [id] below [parent] (null: to the root). */
    fun move(
        id: Uuid,
        parent: Uuid?,
    ) {
        parents[id] = parent
    }
}

class RecordingFrequentsChanged : FrequentsChanged {
    val npcs = mutableListOf<Uuid>()

    override fun changed(character: EntityRef) {
        npcs += character.id
    }
}

class RecordingMembershipChanged : MembershipChanged {
    val members = mutableListOf<EntityRef>()

    override fun changed(member: EntityRef) {
        members += member
    }
}

class CountingTransactions : TransactionRunner {
    var runs = 0

    override fun <T> inTransaction(block: () -> T): T {
        runs++
        return block()
    }
}

object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-01-01T10:00:00Z")
}

/** The use cases over in-memory fakes. */
class World {
    val entities = FakeWorld()
    val links = FakeLinks()
    val transactions = CountingTransactions()
    val changed = RecordingFrequentsChanged()
    val relationsChanged = RecordingRelationsChanged()
    val add = AddFrequents(links, entities, transactions, FixedClock, changed, relationsChanged)
    val remove = RemoveFrequents(links, transactions, changed, relationsChanged)
    val frequented = FrequentedLocations(links, entities, entities)
    val npcsOf = NpcsOfLocation(links, entities, entities)
    val membership = RecordingMembershipChanged()
    val organizationInfo = mutableMapOf<Uuid, OrganizationInfo>()
    private val details = OrganizationDetails { organizationInfo[it] }
    val setAttitude = SetAttitude(links, entities, transactions, FixedClock, relationsChanged)
    val removeAttitude = RemoveAttitude(links, transactions, relationsChanged)
    val attitudesOfNpc = AttitudesOfNpc(links, entities)
    val attitudesTowardsPc = AttitudesTowardsPc(links, entities)
    val addMember = AddMember(links, entities, transactions, FixedClock, membership, relationsChanged)
    val removeMember = RemoveMember(links, transactions, membership, relationsChanged)
    val members = MembersOfOrganization(links, entities)
    val organizationsOfNpc = OrganizationsOfNpc(links, entities)
    val organizationsOfPc = OrganizationsOfPc(links, entities, details)
    val memberOrganizations = MemberOrganizations(links, entities)
    val addOperatesIn = AddOperatesIn(links, entities, transactions, FixedClock, relationsChanged)
    val removeOperatesIn = RemoveOperatesIn(links, transactions, relationsChanged)
    val locationsOfOrganization = LocationsOfOrganization(links, entities, entities)
    val organizationsOfLocation = OrganizationsOfLocation(links, entities, entities)
    val highlight = HighlightRelation(links, entities, transactions, FixedClock)
    val unhighlight = UnhighlightRelation(links, entities, transactions)
    val addAbout = AddAbout(links, entities, transactions, FixedClock)
    val removeAbout = RemoveAbout(links, transactions)
    val aboutTargets = AboutTargets(links, entities)
    val aboutSources = AboutSources(links)
    val texts = FakeTexts()
    val sync = SyncMentions(links, entities, transactions, FixedClock)
    val renamed = MentionsRenamed(links, entities, texts, transactions)
    val relationsRemoved = RecordingRelationsRemoved()
    val removeEntityLinks = RemoveEntityLinks(links, texts, transactions, changed, membership, relationsRemoved)
    val mentionedIn = MentionedIn(links, entities)
    val linkCounts = LinkCounts(links, entities)
    val addPcFrequents = AddPcFrequents(links, entities, transactions, FixedClock, changed, relationsChanged)
    val removePcFrequents = RemovePcFrequents(links, transactions, changed, relationsChanged)
    val pcFrequents = PcFrequents(links, entities, entities)
    val pcsOfLocation = PcsOfLocation(links, entities, entities)
    val pcsAt = PcsAtLocation(links, entities, entities)
    val setClass = SetClass(links, entities, transactions, FixedClock, relationsChanged)
    val unsetClass = UnsetClass(links, transactions, relationsChanged)
    val classesOf = ClassesOf(links, entities)
    val classHolders = ClassHolders(links, entities)
    val classNames = ClassNamesOfCharacters(links, entities)
    val knowledgeSources = KnowledgeSourcesOf(links)
    val addSpecialization = AddSpecialization(links, entities, transactions, FixedClock, relationsChanged)
    val removeSpecialization = RemoveSpecialization(links, transactions, relationsChanged)
    val classLineage = ClassLineage(links, entities)
    val setHolding = SetHolding(links, entities, transactions, FixedClock, relationsChanged)
    val removeHolding = RemoveHolding(links, transactions, relationsChanged)
    val holdersOfItem = HoldersOfItem(links, entities)
    val inventoryOfNpc = InventoryOfNpc(links, entities)
    val inventoryOfPc = InventoryOfPc(links, entities)
    val setLocatedIn = SetLocatedIn(links, entities, transactions, FixedClock, relationsChanged)
    val removeLocatedIn = RemoveLocatedIn(links, transactions, relationsChanged)
    val locationsOfItem = LocationsOfItem(links, entities, entities)
    val itemsOfLocation = ItemsOfLocation(links, entities, entities)
    val freeRelations = FakeFreeRelations(links)
    val createFreeRelation =
        CreateFreeRelation(freeRelations, entities, transactions, FixedClock, relationsChanged)
    val updateFreeRelation =
        UpdateFreeRelation(freeRelations, entities, transactions, FixedClock, relationsChanged)
    val getFreeRelation = GetFreeRelation(freeRelations, entities)
    val deleteFreeRelation = DeleteFreeRelation(freeRelations, transactions, relationsChanged)
    val listFreeRelations = ListFreeRelations(freeRelations, entities, entities)
    val labelSuggestions = LabelSuggestions(freeRelations)
    val categorySuggestions = CategorySuggestions(freeRelations)
    val countFreeRelations = CountFreeRelations(freeRelations)
    val listRelationRows = ListRelationRows(freeRelations, links, entities, entities, entities)
    val relationsByKey = RelationsByKey(freeRelations, links, entities, entities)
    val relationDocuments = RelationSearchDocuments(freeRelations, links, entities, entities)
}
