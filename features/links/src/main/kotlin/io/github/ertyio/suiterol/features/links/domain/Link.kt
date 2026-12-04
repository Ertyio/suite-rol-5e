// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.Visibility
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A typed link between two entities (ADR-0009 section 2); [visibility] defaults to game master only (FR-021). */
data class Link(
    val id: Uuid,
    val kind: LinkKind,
    val source: EntityRef,
    val target: EntityRef,
    val visibility: Visibility,
    val createdAt: Instant,
)

/** A location an NPC frequents, with its [path] from the root of the location tree (itself last). */
data class FrequentedLocation(
    val location: EntitySummary,
    val path: List<EntitySummary>,
)

/**
 * An NPC that frequents [location]. [relativePath] runs from just below the location that was asked for down to
 * [location]; it is empty when [location] is the asked-for one (FR-023).
 */
data class NpcAtLocation(
    val npc: EntitySummary,
    val location: EntitySummary,
    val relativePath: List<EntitySummary>,
)

private fun key(text: String?): String = NameKey.of(text.orEmpty()).value

/** Orders summaries alphabetically ignoring case and accents, then by disambiguator and id. */
val summaryOrder: Comparator<EntitySummary> =
    compareBy<EntitySummary>({ key(it.name) }, { key(it.disambiguator) }).thenBy { it.ref.id.toString() }
