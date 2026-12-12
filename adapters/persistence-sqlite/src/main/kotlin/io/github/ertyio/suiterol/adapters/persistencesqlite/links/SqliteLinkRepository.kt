// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.LinkHighlight
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [LinkRepository] over the `link` table of a campaign database (plan 004 section 3). Writes join the transaction
 * opened by the use case; instants are epoch millis. It has one function per operation of the port, which covers
 * links and their highlights.
 */
@Suppress("TooManyFunctions")
class SqliteLinkRepository(
    private val database: SuiteDatabase,
) : LinkRepository {
    private val queries = database.linkQueries

    override fun insertIfAbsent(link: Link): Boolean {
        require(link.kind != LinkKind.MENTION) { "a MENTION link is stored with replaceMentions" }
        require(link.kind != LinkKind.FREE_RELATION) { "a FREE_RELATION link is stored by FreeRelationRepository" }
        if (exists(link.kind, link.source.id, link.target.id)) return false
        queries.insertLink(
            link.id.toString(),
            link.kind.name,
            link.source.type.name,
            link.source.id.toString(),
            link.target.type.name,
            link.target.id.toString(),
            link.createdAt.toEpochMilliseconds(),
            link.attitude,
            link.note,
            link.quantity,
            link.unit,
        )
        return true
    }

    override fun delete(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean =
        database.transactionWithResult {
            val link = find(kind, sourceId, targetId)
            if (link != null) queries.deleteHighlightsOfLink(link.id.toString())
            queries.deleteLink(kind.name, sourceId.toString(), targetId.toString())
            link != null
        }

    override fun find(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Link? = queries.selectLink(kind.name, sourceId.toString(), targetId.toString(), ::row).executeAsOneOrNull()

    override fun findById(id: Uuid): Link? = queries.selectLinkById(id.toString(), ::row).executeAsOneOrNull()

    override fun updateAttitude(
        linkId: Uuid,
        attitude: String,
        note: String?,
    ) {
        queries.updateAttitude(attitude, note, linkId.toString())
    }

    override fun updateQuantity(
        linkId: Uuid,
        quantity: String?,
        unit: String?,
    ) {
        queries.updateQuantity(quantity, unit, linkId.toString())
    }

    override fun addHighlight(
        linkId: Uuid,
        holderId: Uuid,
        createdAt: Instant,
    ) {
        queries.insertHighlight(linkId.toString(), holderId.toString(), createdAt.toEpochMilliseconds())
    }

    override fun removeHighlight(
        linkId: Uuid,
        holderId: Uuid,
    ) {
        queries.deleteHighlight(linkId.toString(), holderId.toString())
    }

    override fun highlighted(holderId: Uuid): Set<Uuid> =
        queries
            .selectHighlightedLinkIds(holderId.toString())
            .executeAsList()
            .map(Uuid::parse)
            .toSet()

    override fun allHighlights(): List<LinkHighlight> =
        queries
            .selectAllHighlights { linkId, holderId, createdAt ->
                LinkHighlight(Uuid.parse(linkId), Uuid.parse(holderId), Instant.fromEpochMilliseconds(createdAt))
            }.executeAsList()

    override fun fromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ): List<Link> = queries.selectFromSource(kind.name, sourceId.toString(), ::row).executeAsList()

    override fun fromSources(
        kind: LinkKind,
        sourceIds: Collection<Uuid>,
    ): List<Link> {
        if (sourceIds.isEmpty()) return emptyList()
        return queries.selectFromSources(kind.name, sourceIds.map { it.toString() }, ::row).executeAsList()
    }

    override fun deleteFromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ) {
        database.transaction {
            queries.deleteHighlightsOfSource(kind.name, sourceId.toString())
            queries.deleteFromSource(kind.name, sourceId.toString())
        }
    }

    override fun toTargets(
        kind: LinkKind,
        targetIds: Collection<Uuid>,
    ): List<Link> {
        if (targetIds.isEmpty()) return emptyList()
        return queries.selectToTargets(kind.name, targetIds.map { it.toString() }, ::row).executeAsList()
    }

    override fun replaceMentions(
        sourceId: Uuid,
        field: MentionField,
        links: List<Link>,
    ) {
        database.transaction {
            queries.deleteMentionsOfField(sourceId.toString(), field.stored)
            links.forEach { link ->
                require(link.kind == LinkKind.MENTION && link.source.id == sourceId && link.field == field) {
                    "not a MENTION link of ${field.stored} from $sourceId: $link"
                }
                queries.insertMention(
                    link.id.toString(),
                    link.source.type.name,
                    link.source.id.toString(),
                    link.target.type.name,
                    link.target.id.toString(),
                    link.createdAt.toEpochMilliseconds(),
                    field.stored,
                )
            }
        }
    }

    override fun ofKinds(
        kinds: Set<LinkKind>,
        entityId: Uuid?,
    ): List<Link> {
        if (kinds.isEmpty()) return emptyList()
        val names = kinds.map { it.name }
        return if (entityId == null) {
            queries.selectOfKinds(names, ::row).executeAsList()
        } else {
            queries.selectOfKindsInvolving(names, entityId.toString(), ::row).executeAsList()
        }
    }

    override fun specializationEdges(): List<Pair<Uuid, Uuid>> =
        queries
            .selectSpecializationEdges { sourceId, targetId -> Uuid.parse(sourceId) to Uuid.parse(targetId) }
            .executeAsList()

    override fun involving(entityId: Uuid): List<Link> =
        queries.selectInvolving(entityId.toString(), ::row).executeAsList()

    override fun highlightCountOf(entityId: Uuid): Int =
        queries.countHighlightsInvolving(entityId.toString()).executeAsOne().toInt()

    override fun deleteAllOf(entityId: Uuid) {
        database.transaction {
            queries.deleteHighlightsInvolving(entityId.toString())
            queries.deleteCategoriesInvolving(entityId.toString())
            queries.deleteLinksInvolving(entityId.toString())
        }
    }

    private fun exists(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean = queries.existsLink(kind.name, sourceId.toString(), targetId.toString()).executeAsOne() > 0
}

// Maps the columns of the generated queries.
@Suppress("LongParameterList")
private fun row(
    id: String,
    kind: String,
    sourceType: String,
    sourceId: String,
    targetType: String,
    targetId: String,
    createdAt: Long,
    attitude: String?,
    note: String?,
    field: String?,
    // The columns of free relations (spec 009) are read by SqliteFreeRelationRepository, not here.
    @Suppress("UNUSED_PARAMETER") label: String?,
    @Suppress("UNUSED_PARAMETER") labelKey: String?,
    @Suppress("UNUSED_PARAMETER") inverseLabel: String?,
    @Suppress("UNUSED_PARAMETER") inverseLabelKey: String?,
    @Suppress("UNUSED_PARAMETER") validity: String?,
    @Suppress("UNUSED_PARAMETER") draft: Long?,
    @Suppress("UNUSED_PARAMETER") description: String?,
    @Suppress("UNUSED_PARAMETER") highlighted: Long?,
    @Suppress("UNUSED_PARAMETER") updatedAt: Long?,
    // The quantity is text with a point, never a number (spec 016 FR-009).
    quantity: String?,
    unit: String?,
) = Link(
    id = Uuid.parse(id),
    kind = LinkKind.valueOf(kind),
    source = EntityRef(EntityType.valueOf(sourceType), Uuid.parse(sourceId)),
    target = EntityRef(EntityType.valueOf(targetType), Uuid.parse(targetId)),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    attitude = attitude,
    note = note,
    field = field?.let(MentionField::fromStored),
    quantity = quantity,
    unit = unit,
)
