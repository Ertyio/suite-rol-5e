// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.LabelUse
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.LinkHighlight
import io.github.ertyio.suiterol.features.links.domain.OrganizationInfo
import io.github.ertyio.suiterol.features.links.domain.ParentLink
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Persistence of the links of the open campaign. Implemented by the persistence adapter. */
@Suppress("TooManyFunctions")
interface LinkRepository {
    /**
     * Stores [link] unless a link of the same kind between the same two entities exists; true when stored. A
     * `MENTION` link is not stored here but through [replaceMentions], and a `FREE_RELATION` through
     * [FreeRelationRepository], so both are rejected.
     */
    fun insertIfAbsent(link: Link): Boolean

    /** Removes the link of [kind] from [sourceId] to [targetId] and its highlights; true when there was one. */
    fun delete(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean

    /** The link of [kind] from [sourceId] to [targetId], or null. */
    fun find(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Link?

    /** The link with this [id], whatever its kind, or null. */
    fun findById(id: Uuid): Link?

    /** Replaces the attitude and the note of the link [linkId]; its id and its highlights stay. */
    fun updateAttitude(
        linkId: Uuid,
        attitude: String,
        note: String?,
    )

    /** Replaces the quantity and the unit of the link [linkId] (spec 016); its id stays. */
    fun updateQuantity(
        linkId: Uuid,
        quantity: String?,
        unit: String?,
    )

    /** Marks the link [linkId] as highlighted by the PC [holderId]; marking it again changes nothing. */
    fun addHighlight(
        linkId: Uuid,
        holderId: Uuid,
        createdAt: Instant,
    )

    fun removeHighlight(
        linkId: Uuid,
        holderId: Uuid,
    )

    /** The ids of the links the PC [holderId] highlighted. */
    fun highlighted(holderId: Uuid): Set<Uuid>

    /** Every highlight of the campaign, oldest first (spec 013 export). */
    fun allHighlights(): List<LinkHighlight>

    /** The links of [kind] that start at [sourceId], in no particular order. */
    fun fromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ): List<Link>

    /** The links of [kind] that start at any of [sourceIds], oldest first. */
    fun fromSources(
        kind: LinkKind,
        sourceIds: Collection<Uuid>,
    ): List<Link>

    /** Removes every link of [kind] that starts at [sourceId] (with its highlights, if any). */
    fun deleteFromSource(
        kind: LinkKind,
        sourceId: Uuid,
    )

    /** The links of [kind] that end at any of [targetIds], in no particular order. */
    fun toTargets(
        kind: LinkKind,
        targetIds: Collection<Uuid>,
    ): List<Link>

    /**
     * Replaces the `MENTION` links of the text [field] of [sourceId] with [links] (all of kind `MENTION`, from that
     * source and with that field; one per target). An empty list removes them.
     */
    fun replaceMentions(
        sourceId: Uuid,
        field: MentionField,
        links: List<Link>,
    )

    /**
     * The links of any of [kinds] that start or end at [entityId], or every one of them when [entityId] is null,
     * oldest first (spec 010).
     */
    fun ofKinds(
        kinds: Set<LinkKind>,
        entityId: Uuid?,
    ): List<Link>

    /**
     * Every `SPECIALIZES` link of the campaign as (specialization, more general class) ids, in one query (spec 014
     * plan 2.5); the cycle check walks them in memory.
     */
    fun specializationEdges(): List<Pair<Uuid, Uuid>>

    /** Every link, of any kind, that starts or ends at [entityId], oldest first. */
    fun involving(entityId: Uuid): List<Link>

    /** How many highlights sit on the links that start or end at [entityId], or are held by it. */
    fun highlightCountOf(entityId: Uuid): Int

    /** Removes every link that starts or ends at [entityId], and every highlight on them or held by it. */
    fun deleteAllOf(entityId: Uuid)
}

/** Reads entities of any type through the describers registry; implemented in `apps/api` (ADR-0009). */
fun interface EntityDirectory {
    /** The summary of the entity [ref], or null when it does not exist. */
    fun summary(ref: EntityRef): EntitySummary?
}

/** The location hierarchy as `links` needs it; implemented in `apps/api` over the locations use cases. */
interface LocationTree {
    /** The locations from the root down to [locationId], itself last; empty when it does not exist. */
    fun path(locationId: Uuid): List<EntitySummary>

    /** Every location contained, directly or not, in [locationId]; empty when there are none. */
    fun descendants(locationId: Uuid): List<EntitySummary>

    /** Every location that has a parent, with both ends and the child's last change (spec 010, "dentro de"). */
    fun parentLinks(): List<ParentLink>

    /** The locations directly inside [locationId]; empty when there are none or it does not exist. */
    fun children(locationId: Uuid): List<EntitySummary>
}

/**
 * Called inside the write transaction after a frequents link of [character] (an NPC or a PC) was added or removed,
 * so its search document is rebuilt (FR-026; spec 008 FR-007); wired in `apps/api`. The write is already visible to
 * the callee.
 */
fun interface FrequentsChanged {
    fun changed(character: EntityRef)
}

/** The types and the description of an organization; implemented in `apps/api` over the organizations use cases. */
fun interface OrganizationDetails {
    /** Null when the organization does not exist. */
    fun of(organizationId: Uuid): OrganizationInfo?
}

/**
 * Called inside the write transaction after a membership of [member] (an NPC or a PC) was added or removed, so its
 * search document is rebuilt (FR-023); wired in `apps/api`. The write is already visible to the callee.
 */
fun interface MembershipChanged {
    fun changed(member: EntityRef)
}

/**
 * Reads and writes the long texts that can hold mentions, whichever feature owns them; implemented in `apps/api`
 * over the owners' use cases, because `links` imports none of them (plan 007 section 2.3). [write] stores the text
 * without touching the entity's `updatedAt` and keeps its search document current.
 */
interface MentionedTexts {
    /** The Markdown of the text [field] of [source], or null when the entity or the text does not exist. */
    fun read(
        source: EntityRef,
        field: MentionField,
    ): String?

    /** Stores [markdown] as the text [field] of [source]; the links do not change. */
    fun write(
        source: EntityRef,
        field: MentionField,
        markdown: String,
    )
}

/**
 * Persistence of free relations (spec 009), rows of `link` of kind `FREE_RELATION` and their categories. Writes join
 * the transaction opened by the use case. Implemented by the persistence adapter.
 */
@Suppress("TooManyFunctions")
interface FreeRelationRepository {
    /** Stores [relation] with its categories, in order. */
    fun insert(relation: FreeRelation)

    /** Replaces everything of the relation with the id of [relation]: ends, texts, marks and categories. */
    fun update(relation: FreeRelation)

    /** The relation with this [id], or null. */
    fun find(id: Uuid): FreeRelation?

    /** The relation from [sourceId] to [targetId] whose label has the key [labelKey], or null. */
    fun findByEnds(
        sourceId: Uuid,
        targetId: Uuid,
        labelKey: String,
    ): FreeRelation?

    /** Removes the relation and its categories; true when there was one. */
    fun delete(id: Uuid): Boolean

    /**
     * The relations that pass [filter], in no particular order. With both entity filters, a relation passes when its
     * ends are those two entities in either direction.
     */
    fun list(filter: FreeRelationFilter): List<FreeRelation>

    /** Every relation that starts or ends at [entityId], in no particular order. */
    fun involving(entityId: Uuid): List<FreeRelation>

    /** The categories used in the campaign, one spelling for each key. */
    fun categories(): List<String>

    /** The distinct pairs of label and inverse label in use, with how many relations have each. */
    fun labelUses(): List<LabelUse>
}

/** Reads the names and types of many entities at once; implemented in `apps/api` over the describers (spec 009). */
fun interface EntitySummaries {
    /** The summaries of the entities in [refs] that exist; a ref that does not exist is absent. */
    fun summaries(refs: Collection<EntityRef>): Map<EntityRef, EntitySummary>
}

/**
 * Called inside the write transaction after a free relation or a typed link between [a] and [b] was stored, changed
 * or removed, in either direction, so the search documents between them are rebuilt (spec 010 FR-012); wired in
 * `apps/api`. The write is already visible to the callee.
 */
fun interface RelationsChanged {
    fun changed(
        a: EntityRef,
        b: EntityRef,
    )
}

/**
 * Called inside the deletion of an entity, once its links are gone, so the search documents of its relations are
 * removed (spec 010 FR-012); wired in `apps/api`.
 */
fun interface RelationsRemoved {
    fun removed(entityId: Uuid)
}
