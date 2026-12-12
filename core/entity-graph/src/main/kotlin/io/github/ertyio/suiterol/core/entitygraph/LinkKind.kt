// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import io.github.ertyio.suiterol.core.entitygraph.EntityType.CHARACTER_CLASS
import io.github.ertyio.suiterol.core.entitygraph.EntityType.INFORMATION
import io.github.ertyio.suiterol.core.entitygraph.EntityType.ITEM
import io.github.ertyio.suiterol.core.entitygraph.EntityType.LOCATION
import io.github.ertyio.suiterol.core.entitygraph.EntityType.NPC
import io.github.ertyio.suiterol.core.entitygraph.EntityType.ORGANIZATION
import io.github.ertyio.suiterol.core.entitygraph.EntityType.PC
import io.github.ertyio.suiterol.core.entitygraph.EntityType.WORLD_CONCEPT

/** Kinds of link between two entities, with the entity types each end may have ([sourceTypes], [targetTypes]). */
enum class LinkKind(
    val sourceTypes: Set<EntityType>,
    val targetTypes: Set<EntityType>,
) {
    /** An NPC or a PC frequents a location (for a PC: a known location, spec 008). */
    FREQUENTS(setOf(NPC, PC), setOf(LOCATION)),

    /** An NPC or a PC is a member of an organization. */
    MEMBER_OF(setOf(NPC, PC), setOf(ORGANIZATION)),

    /** An organization operates in a location. */
    OPERATES_IN(setOf(ORGANIZATION), setOf(LOCATION)),

    /** An NPC's attitude towards a PC. */
    ATTITUDE_TOWARDS(setOf(NPC), setOf(PC)),

    /**
     * An information item is about a PC, an NPC, a location, an organization, a class or a trade, or a world
     * concept (spec 014 FR-013), or an object (spec 016).
     */
    ABOUT(setOf(INFORMATION), setOf(PC, NPC, LOCATION, ORGANIZATION, CHARACTER_CLASS, WORLD_CONCEPT, ITEM)),

    /** An NPC or a PC has a class or a trade in its roles (spec 008). */
    HAS_CLASS(setOf(PC, NPC), setOf(CHARACTER_CLASS)),

    /** A class or a trade specializes a more general one: the link goes from the specialization (spec 014 FR-016). */
    SPECIALIZES(setOf(CHARACTER_CLASS), setOf(CHARACTER_CLASS)),

    /** An NPC or a PC has an object, with an optional quantity and unit (spec 016). */
    HOLDS(setOf(NPC, PC), setOf(ITEM)),

    /** An object is in a location, with an optional quantity and unit (spec 016). */
    LOCATED_IN(setOf(ITEM), setOf(LOCATION)),

    /**
     * A long text of an entity mentions another entity with `@[Name](entity:<uuid>)` (ADR-0009). Any type may
     * mention any type; the text is identified by a [MentionField].
     */
    MENTION(EntityType.entries.toSet(), EntityType.entries.toSet()),

    /**
     * A free relation the game master writes between any two entities, with a label of their own (spec 009). Any
     * type may relate to any type; its label, categories and the rest live in `features/links`.
     */
    FREE_RELATION(EntityType.entries.toSet(), EntityType.entries.toSet()),
    ;

    /** True when a link of this kind may go from an entity of type [source] to one of type [target]. */
    fun admits(
        source: EntityType,
        target: EntityType,
    ): Boolean = source in sourceTypes && target in targetTypes
}
