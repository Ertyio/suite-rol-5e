// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.RelationClass
import io.github.ertyio.suiterol.features.links.domain.RelationRow
import io.github.ertyio.suiterol.features.links.domain.RelationRowFilter
import io.github.ertyio.suiterol.features.links.domain.RelationSearchText
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.TypedRelation
import io.github.ertyio.suiterol.features.links.domain.TypedRelationKind
import io.github.ertyio.suiterol.features.links.domain.insideKey
import io.github.ertyio.suiterol.features.links.domain.relationKey
import io.github.ertyio.suiterol.features.links.domain.toTypedRelation
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** The typed links of every kind the section lists, as typed relations (spec 010 FR-001). */
private fun LinkRepository.typedRelations(
    entityId: Uuid?,
    kind: TypedRelationKind? = null,
): List<TypedRelation> {
    val linkKinds = kind?.linkKind?.let(::setOf) ?: TypedRelationKind.storedLinkKinds
    return ofKinds(linkKinds, entityId)
        .mapNotNull { it.toTypedRelation() }
        .filter { kind == null || it.kind == kind }
}

private fun insideRelation(
    child: EntityRef,
    parent: EntityRef,
): TypedRelation =
    TypedRelation(
        key = insideKey(child.id),
        kind = TypedRelationKind.INSIDE,
        source = child,
        target = parent,
        linkId = null,
        attitude = null,
        note = null,
        changedAt = Instant.fromEpochMilliseconds(0),
    )

/** A typed link belongs to its pair, not to a direction (spec 010 FR-003): the pair as a set of two ids. */
private fun pairOf(
    a: Uuid,
    b: Uuid,
): Set<Uuid> = setOf(a, b)

private fun validityGroup(validity: RelationValidity): Int =
    when (validity) {
        RelationValidity.CURRENT, RelationValidity.UNSPECIFIED -> 0
        RelationValidity.FUTURE -> 1
        RelationValidity.PAST -> 2
    }

/** What a row sorts by (spec 009 FR-010): a typed-only row is "Sin indicar", not highlighted, dated by its link. */
private class RowOrder(
    val row: RelationRow,
    val highlighted: Boolean,
    val group: Int,
    val changedAt: Instant,
    val id: String,
)

private val rowOrder: Comparator<RowOrder> =
    compareBy<RowOrder> { if (it.highlighted) 0 else 1 }
        .thenBy { it.group }
        .thenByDescending { it.changedAt }
        .thenByDescending { it.id }

/**
 * Spec 010 FR-001 to FR-005: the rows of the "Relaciones" section. It reads the free relations, the typed links of the
 * seven kinds and the location hierarchy, merges them into rows (FR-003), filters (FR-004, FR-005) and orders them.
 */
class ListRelationRows(
    private val freeRelations: FreeRelationRepository,
    private val links: LinkRepository,
    private val tree: LocationTree,
    private val directory: EntityDirectory,
    private val summaries: EntitySummaries,
) {
    /**
     * Throws [EntityNotFound] when a filtered entity does not exist. A filter with only `otherEntityId` counts as the
     * entity filter. Contradictory filters give an empty list, not an error. The ends' summaries come from one batch
     * read. Free rows keep the order of spec 009 FR-010 and typed-only rows, "Sin indicar", are dated by their link.
     */
    operator fun invoke(filter: RelationRowFilter = RelationRowFilter()): List<RelationRow> {
        val first = filter.entityId ?: filter.otherEntityId
        val second = if (filter.entityId != null) filter.otherEntityId else null
        first?.let(directory::requireAny)
        second?.let(directory::requireAny)

        val wantFree = filter.kind != RelationClass.TYPED && filter.typedKind == null
        val wantTyped = filter.kind != RelationClass.FREE
        if (!wantFree && !wantTyped) return emptyList()
        val ownRowsAllowed =
            filter.categoryKey == null && (filter.validity == null || filter.validity == RelationValidity.UNSPECIFIED)

        val allFree = if (wantFree) freeRelations.list(FreeRelationFilter(first, second)) else emptyList()
        val matching = allFree.filter { it.passes(filter) }
        val typed = if (wantTyped) typedRelations(first, second, filter.typedKind) else emptyList()

        val typedByPair = typed.groupBy { pairOf(it.source.id, it.target.id) }
        val withChips =
            matching.map { relation ->
                val chips = typedByPair[pairOf(relation.source.id, relation.target.id)].orEmpty()
                Draft(relation.source, relation.target, relation, if (wantTyped) chips else emptyList())
            }
        val freePairs = allFree.mapTo(mutableSetOf()) { pairOf(it.source.id, it.target.id) }
        val own =
            if (ownRowsAllowed) {
                typed
                    .filter { !wantFree || pairOf(it.source.id, it.target.id) !in freePairs }
                    .map { Draft(it.source, it.target, null, listOf(it)) }
            } else {
                emptyList()
            }
        return build(withChips + own)
    }

    private class Draft(
        val source: EntityRef,
        val target: EntityRef,
        val relation: FreeRelation?,
        val typed: List<TypedRelation>,
    )

    private fun FreeRelation.passes(filter: RelationRowFilter): Boolean =
        (filter.validity == null || validity == filter.validity) &&
            (filter.categoryKey == null || categories.any { relationKey(it) == filter.categoryKey })

    private fun typedRelations(
        first: Uuid?,
        second: Uuid?,
        kind: TypedRelationKind?,
    ): List<TypedRelation> {
        val stored = if (kind == TypedRelationKind.INSIDE) emptyList() else links.typedRelations(first, kind)
        val inside =
            if (kind == null || kind == TypedRelationKind.INSIDE) {
                tree.parentLinks().map { it.toTypedRelation() }.filter { first == null || it.involves(first) }
            } else {
                emptyList()
            }
        return (stored + inside)
            .filter { second == null || it.involves(second) }
            .sortedWith(compareBy<TypedRelation> { it.kind.ordinal }.thenBy { it.changedAt }.thenBy { it.key })
    }

    private fun build(drafts: List<Draft>): List<RelationRow> {
        val found = summaries.summaries(drafts.flatMapTo(mutableSetOf()) { listOf(it.source, it.target) })
        return drafts
            .mapNotNull { draft ->
                val source = found[draft.source] ?: return@mapNotNull null
                val target = found[draft.target] ?: return@mapNotNull null
                val row = RelationRow(source, target, draft.relation, draft.typed)
                val relation = draft.relation
                if (relation != null) {
                    RowOrder(
                        row,
                        relation.highlighted,
                        validityGroup(relation.validity),
                        relation.updatedAt,
                        relation.id.toString(),
                    )
                } else {
                    val newest = draft.typed.maxBy { it.changedAt }
                    RowOrder(row, false, 0, newest.changedAt, newest.key)
                }
            }.sortedWith(rowOrder)
            .map { it.row }
    }
}

/** The name of an entity as search documents carry it: the name, then the disambiguator when there is one. */
private fun EntitySummary.searchName(): String = listOfNotNull(name, disambiguator).joinToString(" ")

/**
 * Spec 010 FR-010, FR-012: the search texts of the free relations and typed links of a pair, of an entity or of the
 * whole campaign, built from the current state. `apps/api` hands them to the relation index.
 */
class RelationSearchDocuments(
    private val freeRelations: FreeRelationRepository,
    private val links: LinkRepository,
    private val tree: LocationTree,
    private val summaries: EntitySummaries,
) {
    /** The relations between [a] and [b], in either direction. */
    fun between(
        a: EntityRef,
        b: EntityRef,
    ): List<RelationSearchText> {
        if (a.id == b.id) return emptyList()
        val free = freeRelations.list(FreeRelationFilter(a.id, b.id))
        val typed = links.typedRelations(a.id).filter { it.involves(b.id) }
        return texts(free, typed + insideBetween(a, b) + insideBetween(b, a))
    }

    /** Every relation of [entityId], including a location's parent and its direct children. */
    fun involving(entityId: Uuid): List<RelationSearchText> {
        val path = tree.path(entityId)
        val self = path.lastOrNull()?.ref
        val parent = path.dropLast(1).lastOrNull()?.ref
        val inside =
            buildList {
                if (self != null && parent != null) add(insideRelation(self, parent))
                tree
                    .children(
                        entityId,
                    ).forEach { add(insideRelation(it.ref, EntityRef(EntityType.LOCATION, entityId))) }
            }
        return texts(freeRelations.involving(entityId), links.typedRelations(entityId) + inside)
    }

    /** Every relation of the campaign, for the rebuild after migrating. */
    fun all(): List<RelationSearchText> =
        texts(
            freeRelations.list(FreeRelationFilter()),
            links.typedRelations(null) + tree.parentLinks().map { it.toTypedRelation() },
        )

    /** "[child] dentro de [parent]" when [parent] is the parent of the location [child]; nothing otherwise. */
    private fun insideBetween(
        child: EntityRef,
        parent: EntityRef,
    ): List<TypedRelation> {
        if (child.type != EntityType.LOCATION || parent.type != EntityType.LOCATION) return emptyList()
        val actual =
            tree
                .path(child.id)
                .dropLast(1)
                .lastOrNull()
                ?.ref
        return if (actual == parent) listOf(insideRelation(child, parent)) else emptyList()
    }

    private fun texts(
        free: List<FreeRelation>,
        typed: List<TypedRelation>,
    ): List<RelationSearchText> {
        val refs = free.flatMapTo(mutableSetOf()) { listOf(it.source, it.target) }
        typed.forEach {
            refs += it.source
            refs += it.target
        }
        val found = summaries.summaries(refs)
        val fromFree =
            free.mapNotNull { relation ->
                val source = found[relation.source] ?: return@mapNotNull null
                val target = found[relation.target] ?: return@mapNotNull null
                RelationSearchText(
                    relation.id.toString(),
                    relation.source,
                    relation.target,
                    relation.label,
                    relation.inverseLabel,
                    source.searchName(),
                    target.searchName(),
                )
            }
        val fromTyped =
            typed.mapNotNull { relation ->
                val source = found[relation.source] ?: return@mapNotNull null
                val target = found[relation.target] ?: return@mapNotNull null
                RelationSearchText(
                    relation.key,
                    relation.source,
                    relation.target,
                    relation.kind.sourceReading,
                    relation.kind.targetReading,
                    source.searchName(),
                    target.searchName(),
                )
            }
        return fromFree + fromTyped
    }
}

/**
 * Spec 010 FR-011: the relations behind the keys of search results, as rows. A free relation's key gives its row with
 * the typed links of its pair in either direction; a typed link's key gives a row with that link alone. A key
 * that no longer exists is absent from the answer.
 */
class RelationsByKey(
    private val freeRelations: FreeRelationRepository,
    private val links: LinkRepository,
    private val tree: LocationTree,
    private val summaries: EntitySummaries,
) {
    operator fun invoke(keys: Collection<String>): Map<String, RelationRow> {
        val drafts = keys.distinct().mapNotNull { key -> draftOf(key)?.let { key to it } }
        val found =
            summaries.summaries(
                drafts.flatMapTo(mutableSetOf()) { (_, draft) -> listOf(draft.source, draft.target) },
            )
        return drafts
            .mapNotNull { (key, draft) ->
                val source = found[draft.source] ?: return@mapNotNull null
                val target = found[draft.target] ?: return@mapNotNull null
                key to RelationRow(source, target, draft.relation, draft.typed)
            }.toMap()
    }

    private class Draft(
        val source: EntityRef,
        val target: EntityRef,
        val relation: FreeRelation?,
        val typed: List<TypedRelation>,
    )

    private fun draftOf(key: String): Draft? {
        val id = runCatching { Uuid.parse(key.removePrefix(INSIDE_PREFIX)) }.getOrNull()
        return when {
            id == null -> null
            key.startsWith(INSIDE_PREFIX) -> insideDraft(id)
            else -> freeDraft(id) ?: typedDraft(id)
        }
    }

    private fun insideDraft(childId: Uuid): Draft? =
        tree
            .parentLinks()
            .firstOrNull { it.child.ref.id == childId }
            ?.toTypedRelation()
            ?.let { Draft(it.source, it.target, null, listOf(it)) }

    private fun freeDraft(id: Uuid): Draft? =
        freeRelations.find(id)?.let { relation ->
            val chips =
                links
                    .typedRelations(relation.source.id)
                    .filter { it.involves(relation.target.id) }
            Draft(
                relation.source,
                relation.target,
                relation,
                chips + insideChip(relation.source, relation.target) + insideChip(relation.target, relation.source),
            )
        }

    private fun insideChip(
        child: EntityRef,
        target: EntityRef,
    ): List<TypedRelation> {
        val bothLocations = child.type == EntityType.LOCATION && target.type == EntityType.LOCATION
        val parent =
            if (bothLocations) {
                tree
                    .path(child.id)
                    .dropLast(1)
                    .lastOrNull()
                    ?.ref
            } else {
                null
            }
        return if (parent != null && parent == target) {
            listOf(insideRelation(child, parent))
        } else {
            emptyList()
        }
    }

    private fun typedDraft(id: Uuid): Draft? =
        links.findById(id)?.toTypedRelation()?.let { Draft(it.source, it.target, null, listOf(it)) }

    private companion object {
        const val INSIDE_PREFIX = "inside:"
    }
}
