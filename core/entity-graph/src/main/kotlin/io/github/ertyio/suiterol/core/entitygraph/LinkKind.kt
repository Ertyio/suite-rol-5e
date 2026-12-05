// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import io.github.ertyio.suiterol.core.entitygraph.EntityType.LOCATION
import io.github.ertyio.suiterol.core.entitygraph.EntityType.NPC
import io.github.ertyio.suiterol.core.entitygraph.EntityType.ORGANIZATION
import io.github.ertyio.suiterol.core.entitygraph.EntityType.PC

/** Kinds of link between two entities, with the entity types each end may have. */
enum class LinkKind(
    val sourceTypes: Set<EntityType>,
    val targetType: EntityType,
) {
    /** An NPC frequents a location. */
    FREQUENTS(setOf(NPC), LOCATION),

    /** An NPC or a PC is a member of an organization. */
    MEMBER_OF(setOf(NPC, PC), ORGANIZATION),

    /** An organization operates in a location. */
    OPERATES_IN(setOf(ORGANIZATION), LOCATION),

    /** An NPC's attitude towards a PC. */
    ATTITUDE_TOWARDS(setOf(NPC), PC),
    ;

    /** True when a link of this kind may go from an entity of type [source] to one of type [target]. */
    fun admits(
        source: EntityType,
        target: EntityType,
    ): Boolean = source in sourceTypes && target == targetType
}
