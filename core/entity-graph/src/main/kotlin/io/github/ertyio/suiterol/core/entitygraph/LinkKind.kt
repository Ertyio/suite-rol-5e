// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/** Kinds of link between two entities, with the entity types each end must have. */
enum class LinkKind(
    val sourceType: EntityType,
    val targetType: EntityType,
) {
    /** An NPC frequents a location. */
    FREQUENTS(EntityType.NPC, EntityType.LOCATION),
}
