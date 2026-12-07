// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.LabelSuggestion
import io.github.ertyio.suiterol.features.links.domain.RELATION_CATEGORY_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_DESCRIPTION_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_LABEL_MAX
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.SUGGESTED_CATEGORIES
import io.github.ertyio.suiterol.features.links.domain.freeRelationOrder
import io.github.ertyio.suiterol.features.links.domain.oneLine
import io.github.ertyio.suiterol.features.links.domain.relationKey
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of free-relation use cases the REST layer receives (spec 009). */
@Suppress("LongParameterList")
class FreeRelationUseCases(
    val create: CreateFreeRelation,
    val update: UpdateFreeRelation,
    val get: GetFreeRelation,
    val delete: DeleteFreeRelation,
    val list: ListFreeRelations,
    val labelSuggestions: LabelSuggestions,
    val categorySuggestions: CategorySuggestions,
    val labels: FreeRelationLabels,
    val count: CountFreeRelations,
)

/** A free relation with the summaries of its two ends, as lists and the REST layer show it. */
data class FreeRelationView(
    val relation: FreeRelation,
    val source: EntitySummary,
    val target: EntitySummary,
)

/** The entity with this id, whatever its type; throws [EntityNotFound] (typed NPC, as the other use cases do). */
internal fun EntityDirectory.requireAny(id: Uuid): EntitySummary =
    EntityType.entries.firstNotNullOfOrNull { summary(EntityRef(it, id)) }
        ?: throw EntityNotFound(EntityRef(EntityType.NPC, id))

private fun reportEnds(
    relation: FreeRelation,
    ends: RelationEndsChanged,
    relationsChanged: RelationsChanged,
) {
    ends.changed(relation.source)
    ends.changed(relation.target)
    relationsChanged.changed(relation.source, relation.target)
}

/** The fields of a relation once validated and made one line (FR-003, FR-004). */
private class ValidFields(
    val label: String?,
    val inverseLabel: String?,
    val categories: List<String>?,
    val description: String?,
)

private fun validFields(
    label: String?,
    inverseLabel: String?,
    categories: List<String>?,
    description: String?,
): ValidFields =
    TextRules.validate {
        ValidFields(
            label = label?.let { required("label", oneLine(it), RELATION_LABEL_MAX) },
            inverseLabel = inverseLabel?.let { optional("inverseLabel", oneLine(it), RELATION_LABEL_MAX) },
            categories = categories?.map { required("categories", oneLine(it), RELATION_CATEGORY_MAX) },
            description = description?.let { optional("description", it, RELATION_DESCRIPTION_MAX) },
        )
    }

/**
 * The categories, without repeats (same key, the first kept), each with the spelling already used in the campaign, or
 * else that of the suggested list (FR-004, FR-016).
 */
private fun FreeRelationRepository.resolveCategories(typed: List<String>): List<String> {
    val known = HashMap<String, String>()
    SUGGESTED_CATEGORIES.forEach { known.putIfAbsent(relationKey(it), it) }
    categories().forEach { known[relationKey(it)] = it }
    val seen = mutableSetOf<String>()
    return typed.mapNotNull { text ->
        val key = relationKey(text)
        if (seen.add(key)) known[key] ?: text else null
    }
}

private fun FreeRelationRepository.requireNoDuplicate(
    sourceId: Uuid,
    targetId: Uuid,
    label: String,
    exceptId: Uuid?,
) {
    val existing = findByEnds(sourceId, targetId, relationKey(label))
    if (existing != null && existing.id != exceptId) throw DuplicateRelation(existing.id)
}

/** The data of a new free relation (FR-001, FR-004). */
data class NewFreeRelation(
    val sourceId: Uuid,
    val targetId: Uuid,
    val label: String,
    val inverseLabel: String? = null,
    val categories: List<String> = emptyList(),
    val validity: RelationValidity = RelationValidity.UNSPECIFIED,
    val draft: Boolean = false,
    val description: String? = null,
    val highlighted: Boolean = false,
)

/** FR-001, FR-002, FR-004, FR-005: creates a free relation between two entities of any type. */
class CreateFreeRelation(
    private val repository: FreeRelationRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val ends: RelationEndsChanged,
    private val relationsChanged: RelationsChanged,
) {
    /**
     * Throws `InvalidFields` for a label that is empty or too long, [SameEntity] when both ends are one entity,
     * [EntityNotFound] when an end does not exist and [DuplicateRelation] when the same ends, direction and label
     * (ignoring case and accents) already have a relation. Nothing is stored then. Both ends are reported to
     * [RelationEndsChanged] and the pair to [RelationsChanged].
     */
    operator fun invoke(data: NewFreeRelation): FreeRelationView {
        val fields = validFields(data.label, data.inverseLabel, data.categories, data.description)
        if (data.sourceId == data.targetId) throw SameEntity(data.sourceId)
        return transactions.inTransaction {
            val source = directory.requireAny(data.sourceId)
            val target = directory.requireAny(data.targetId)
            val label = checkNotNull(fields.label)
            repository.requireNoDuplicate(source.ref.id, target.ref.id, label, null)
            val now = clock.now()
            val relation =
                FreeRelation(
                    id = Uuid.generateV7(),
                    source = source.ref,
                    target = target.ref,
                    label = label,
                    inverseLabel = fields.inverseLabel,
                    categories = repository.resolveCategories(checkNotNull(fields.categories)),
                    validity = data.validity,
                    draft = data.draft,
                    description = fields.description,
                    highlighted = data.highlighted,
                    createdAt = now,
                    updatedAt = now,
                )
            repository.insert(relation)
            reportEnds(relation, ends, relationsChanged)
            FreeRelationView(relation, source, target)
        }
    }
}

/**
 * The changes of an edit (FR-012): a null field stays as it is. An empty [inverseLabel] or [description] removes it.
 * [invert] reads the relation from the other end: it swaps source and target and the label with the inverse label.
 */
data class FreeRelationPatch(
    val label: String? = null,
    val inverseLabel: String? = null,
    val categories: List<String>? = null,
    val validity: RelationValidity? = null,
    val draft: Boolean? = null,
    val description: String? = null,
    val highlighted: Boolean? = null,
    val invert: Boolean = false,
)

/** FR-005, FR-011, FR-012: edits a free relation. */
class UpdateFreeRelation(
    private val repository: FreeRelationRepository,
    private val summaries: EntitySummaries,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val ends: RelationEndsChanged,
    private val relationsChanged: RelationsChanged,
) {
    /**
     * Throws `InvalidFields` for an invalid text, [FreeRelationNotFound], [DuplicateRelation] when the new label, or
     * the swapped ends and labels, match another relation, and [NoInverseLabel] when inverting a relation without
     * one. Stores the time of the change and reports both ends.
     */
    operator fun invoke(
        id: Uuid,
        patch: FreeRelationPatch,
    ): FreeRelationView {
        val fields = validFields(patch.label, patch.inverseLabel, patch.categories, patch.description)
        return transactions.inTransaction {
            val current = repository.find(id) ?: throw FreeRelationNotFound(id)
            if (patch.invert && current.inverseLabel == null) throw NoInverseLabel(id)
            val base = if (patch.invert) current.fromOtherEnd() else current
            val label = fields.label ?: base.label
            val source = base.source
            val target = base.target
            repository.requireNoDuplicate(source.id, target.id, label, id)
            val relation =
                base.copy(
                    source = source,
                    target = target,
                    label = label,
                    inverseLabel = if (patch.inverseLabel != null) fields.inverseLabel else base.inverseLabel,
                    categories = fields.categories?.let(repository::resolveCategories) ?: base.categories,
                    validity = patch.validity ?: current.validity,
                    draft = patch.draft ?: current.draft,
                    description = if (patch.description != null) fields.description else current.description,
                    highlighted = patch.highlighted ?: current.highlighted,
                    updatedAt = clock.now(),
                )
            repository.update(relation)
            reportEnds(relation, ends, relationsChanged)
            view(relation, summaries)
        }
    }
}

/** The same relation read from the other end: ends swapped, and label swapped with the inverse label (FR-012). */
private fun FreeRelation.fromOtherEnd(): FreeRelation =
    copy(source = target, target = source, label = checkNotNull(inverseLabel), inverseLabel = label)

private fun view(
    relation: FreeRelation,
    summaries: EntitySummaries,
): FreeRelationView {
    val found = summaries.summaries(listOf(relation.source, relation.target))
    return FreeRelationView(
        relation,
        found[relation.source] ?: throw EntityNotFound(relation.source),
        found[relation.target] ?: throw EntityNotFound(relation.target),
    )
}

/** FR-011: reads one free relation with the summaries of its ends. */
class GetFreeRelation(
    private val repository: FreeRelationRepository,
    private val summaries: EntitySummaries,
) {
    /** Throws [FreeRelationNotFound] when it does not exist. */
    operator fun invoke(id: Uuid): FreeRelationView =
        view(repository.find(id) ?: throw FreeRelationNotFound(id), summaries)
}

/** FR-013, FR-014: deletes a free relation with its categories. */
class DeleteFreeRelation(
    private val repository: FreeRelationRepository,
    private val transactions: TransactionRunner,
    private val ends: RelationEndsChanged,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [FreeRelationNotFound] when it does not exist. Reports both ends and the pair. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            val relation = repository.find(id) ?: throw FreeRelationNotFound(id)
            repository.delete(id)
            reportEnds(relation, ends, relationsChanged)
        }
    }
}

/** FR-007, FR-008, FR-010: the free relations of the campaign, filtered and ordered. */
class ListFreeRelations(
    private val repository: FreeRelationRepository,
    private val directory: EntityDirectory,
    private val summaries: EntitySummaries,
) {
    /**
     * Throws [EntityNotFound] when a filtered entity does not exist. A filter with only [FreeRelationFilter.otherEntityId]
     * counts as the entity filter. Ordered as [freeRelationOrder]; the ends' summaries come from one batch read.
     */
    operator fun invoke(filter: FreeRelationFilter = FreeRelationFilter()): List<FreeRelationView> {
        val first = filter.entityId ?: filter.otherEntityId
        val second = if (filter.entityId != null) filter.otherEntityId else null
        first?.let(directory::requireAny)
        second?.let(directory::requireAny)
        val relations =
            repository
                .list(filter.copy(entityId = first, otherEntityId = second))
                .sortedWith(freeRelationOrder)
        val found = summaries.summaries(relations.flatMapTo(mutableSetOf()) { listOf(it.source, it.target) })
        return relations.mapNotNull { relation ->
            val source = found[relation.source]
            val target = found[relation.target]
            if (source != null && target != null) FreeRelationView(relation, source, target) else null
        }
    }
}

private const val SUGGESTION_MAX = 10

/** The spellings of one text (or of one key) with how many relations use each. */
private class Spellings {
    private val counts = mutableMapOf<String, Int>()

    val uses: Int get() = counts.values.sum()

    fun add(
        text: String,
        uses: Int,
    ) {
        counts.merge(text, uses, Int::plus)
    }

    /** The most used spelling; ties go to the smaller text. */
    fun best(): String =
        counts.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key },
            ).first()
            .key
}

/** FR-015: the labels and inverse labels in use that contain a text, most used first. */
class LabelSuggestions(
    private val repository: FreeRelationRepository,
) {
    private class Entry {
        val spellings = Spellings()
        val partners = mutableMapOf<String, Spellings>()
    }

    /**
     * At most 10 suggestions whose text contains [query] ignoring case and accents (every text when it is blank),
     * most used first, then alphabetically. A text counts once for each relation that has it as label or as inverse
     * label. `pairedWith` is the text most often used on the other side with it (ties: the alphabetically first).
     */
    operator fun invoke(query: String): List<LabelSuggestion> {
        val needle = relationKey(query)
        val entries = mutableMapOf<String, Entry>()

        fun add(
            text: String,
            partner: String?,
            uses: Int,
        ) {
            val entry = entries.getOrPut(relationKey(text)) { Entry() }
            entry.spellings.add(text, uses)
            if (partner != null) entry.partners.getOrPut(relationKey(partner)) { Spellings() }.add(partner, uses)
        }
        repository.labelUses().forEach { use ->
            add(use.label, use.inverseLabel, use.uses)
            use.inverseLabel?.let { add(it, use.label, use.uses) }
        }
        return entries
            .filterKeys { needle in it }
            .map { (_, entry) ->
                val partner =
                    entry.partners.entries
                        .sortedWith(
                            compareByDescending<Map.Entry<String, Spellings>> { it.value.uses }.thenBy { it.key },
                        ).firstOrNull()
                LabelSuggestion(entry.spellings.best(), partner?.value?.best(), entry.spellings.uses)
            }.sortedWith(compareByDescending<LabelSuggestion> { it.uses }.thenBy { relationKey(it.text) })
            .take(SUGGESTION_MAX)
    }
}

/** FR-016: the suggested categories, then the campaign's own, alphabetically. */
class CategorySuggestions(
    private val repository: FreeRelationRepository,
) {
    operator fun invoke(): List<String> {
        val suggested = SUGGESTED_CATEGORIES.mapTo(mutableSetOf(), ::relationKey)
        val others =
            repository
                .categories()
                .filter { relationKey(it) !in suggested }
                .sortedWith(compareBy({ relationKey(it) }, { it }))
        return SUGGESTED_CATEGORIES + others
    }
}

/** FR-018: the labels of the free relations of an entity as read from it, for its search document. */
class FreeRelationLabels(
    private val repository: FreeRelationRepository,
) {
    /** One text per distinct label, in no particular order; no existence check. */
    operator fun invoke(entityId: Uuid): List<String> =
        repository
            .involving(entityId)
            .sortedWith(freeRelationOrder)
            .mapNotNull { it.labelFrom(entityId) }
            .distinct()
}

/** FR-019: how many free relations the deletion of some entities takes with it. */
class CountFreeRelations(
    private val repository: FreeRelationRepository,
) {
    /** The distinct relations that start or end at any of [entityIds]; a relation between two of them counts once. */
    operator fun invoke(entityIds: Collection<Uuid>): Int =
        entityIds.flatMapTo(mutableSetOf()) { id -> repository.involving(id).map { it.id } }.size
}
