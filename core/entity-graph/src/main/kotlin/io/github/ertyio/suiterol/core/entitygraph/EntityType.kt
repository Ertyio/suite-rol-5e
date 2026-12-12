// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/** Kinds of entity that the campaign graph knows about. */
enum class EntityType {
    /** A non-player character. */
    NPC,

    /** A place in the campaign world. */
    LOCATION,

    /** A player character (PC). */
    PC,

    /** A group such as a guild, a cult or a family. */
    ORGANIZATION,

    /** A piece of information about the world (a clue, a rumour, a fact). */
    INFORMATION,

    /** A class or a trade (a rogue, a blacksmith) that PCs and NPCs can have in their roles (spec 008). */
    CHARACTER_CLASS,

    /** A concept of the world: a language, a culture, a people, a material, a doctrine, a creature... (ADR-0017). */
    WORLD_CONCEPT,

    /** An object of the story: an heirloom, a magic item, a document, a treasure... (spec 016). */
    ITEM,
}
