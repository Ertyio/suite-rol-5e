// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.domain

import kotlin.uuid.Uuid

/**
 * The searchable texts of one relation (spec 010 FR-010): its [key] (the free relation's or the typed link's), its
 * two ends, the readings from the source and from the target ([targetReading] is null when a free relation has no
 * inverse label) and the names of the ends, with their disambiguators. It is a type of this feature because `search`
 * does not import `links`; `apps/api` maps one to the other.
 */
data class RelationDocument(
    val key: String,
    val sourceId: Uuid,
    val targetId: Uuid,
    val sourceReading: String,
    val targetReading: String?,
    val sourceName: String,
    val targetName: String,
)

/**
 * A relation found by a search: [fromTarget] is true when the matching words are only in the reading from the target;
 * [parts] is that reading, or the reading from the source otherwise, with the match highlighted.
 */
data class RelationHit(
    val key: String,
    val fromTarget: Boolean,
    val parts: List<FragmentPart>,
)
