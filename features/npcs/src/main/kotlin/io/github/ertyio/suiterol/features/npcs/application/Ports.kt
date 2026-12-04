// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import kotlin.uuid.Uuid

/** Persistence of the NPCs of the open campaign. Implemented by the persistence adapter. */
interface NpcRepository {
    /** Stores a new NPC with its roles. */
    fun insert(npc: Npc)

    /** Replaces the stored values and roles of the NPC with the same id. */
    fun update(npc: Npc)

    fun find(id: Uuid): Npc?

    /** NPCs whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<Npc>

    /** Every NPC of the campaign, in no particular order. */
    fun all(): List<Npc>

    /** The distinct roles in use (case variants may repeat). */
    fun allRoles(): List<String>

    fun count(): Int
}

/** Keeps the search document of an NPC in sync; wired to the search feature in `apps/api` (FR-026). */
fun interface NpcSearchIndexer {
    fun index(document: SearchDocument)
}

/** Links an NPC to the location it frequents; wired to the `links` feature in `apps/api` (FR-022). */
fun interface NpcLocationLinker {
    /** Throws when [locationId] does not exist or the link cannot be written; the caller rolls back then. */
    fun link(
        npcId: Uuid,
        locationId: Uuid,
    )
}

/**
 * The names of the locations an NPC frequents and of every location containing them, each once (FR-031); wired to
 * `links` and `locations` in `apps/api`. A location with a disambiguator is written "Name Disambiguator".
 */
fun interface FrequentedLocationNames {
    /** Empty when the NPC frequents nothing or does not exist. */
    fun of(npcId: Uuid): List<String>
}
