// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.OrganizationInfo
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Persistence of the links of the open campaign. Implemented by the persistence adapter. */
@Suppress("TooManyFunctions")
interface LinkRepository {
    /**
     * Stores [link] unless a link of the same kind between the same two entities exists; true when stored. A
     * `MENTION` link is not stored here but through [replaceMentions], so it is rejected.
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
