// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * What lists and search show about an entity: its [ref], [name] and an optional [disambiguator].
 * [inactive] is set only for inactive player characters; [draft] and [rumor] only for information items.
 * [updatedAt] is when the entity last changed, or null when the describer does not know it; "mentioned in" lists
 * orders by it (spec 007 FR-006). [portraitImageId] is the image of the portrait of an NPC or a PC, or null (spec 012).
 */
data class EntitySummary(
    val ref: EntityRef,
    val name: String,
    val disambiguator: String? = null,
    val inactive: Boolean = false,
    val draft: Boolean = false,
    val rumor: Boolean = false,
    val updatedAt: Instant? = null,
    val portraitImageId: Uuid? = null,
)
