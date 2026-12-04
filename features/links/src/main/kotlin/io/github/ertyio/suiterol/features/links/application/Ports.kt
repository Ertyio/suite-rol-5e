// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.uuid.Uuid

/** Persistence of the links of the open campaign. Implemented by the persistence adapter. */
interface LinkRepository {
    /** Stores [link] unless a link of the same kind between the same two entities exists; true when stored. */
    fun insertIfAbsent(link: Link): Boolean

    /** Removes the link of [kind] from [sourceId] to [targetId]; true when there was one. */
    fun delete(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean

    /** The links of [kind] that start at [sourceId], in no particular order. */
    fun fromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ): List<Link>

    /** The links of [kind] that end at any of [targetIds], in no particular order. */
    fun toTargets(
        kind: LinkKind,
        targetIds: Collection<Uuid>,
    ): List<Link>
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
 * Called inside the write transaction after a frequents link of [npcId] was added or removed, so the search
 * document of the NPC is rebuilt (FR-026); wired in `apps/api`. The write is already visible to the callee.
 */
fun interface FrequentsChanged {
    fun changed(npcId: Uuid)
}
