// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import kotlin.uuid.Uuid

/** Persistence of the NPCs of the open campaign. Implemented by the persistence adapter. */
@Suppress("TooManyFunctions")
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

    /** Removes the NPC and its roles; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    /** Sets (or with null removes) the portrait of the NPC; nothing else of the NPC changes, `updatedAt` included. */
    fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    )

    /** Removes [imageId] as the portrait of every NPC that has it. */
    fun clearPortrait(imageId: Uuid)

    /** The NPCs that have a portrait; their roles are not read. */
    fun withPortrait(): List<Npc>

    fun count(): Int
}

/** Every role of the NPCs and the PCs of the campaign, for suggestions (spec 008 FR-005); wired in `apps/api`. */
fun interface CampaignRoles {
    /** Case variants may repeat. */
    fun all(): List<String>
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

/**
 * The names of the organizations an NPC belongs to, each once (FR-022); wired to `links` in `apps/api`. An
 * organization with a disambiguator is written "Name Disambiguator".
 */
fun interface MemberOrganizationNames {
    /** Empty when the NPC belongs to no organization or does not exist. */
    fun of(npcId: Uuid): List<String>
}

/**
 * Synchronises the mentions of a long text of an entity of this feature and returns the canonical text to store
 * (spec 007 FR-003, FR-004); wired to `links` in `apps/api`. Called inside the write transaction, before indexing.
 */
fun interface TextMentions {
    /** [markdown] null means no text. */
    fun sync(
        entityId: Uuid,
        field: MentionField,
        markdown: String?,
    ): String?
}

/**
 * Called inside the write transaction after the name or disambiguator of an entity of this feature changed, so the
 * texts that mention it carry the new name and are reindexed (FR-010); wired to `links` in `apps/api`.
 */
fun interface EntityRenamed {
    fun renamed(entityId: Uuid)
}

/** Whether an image of the campaign exists; wired to the `images` feature in `apps/api` (spec 012 FR-006, FR-015). */
fun interface PortraitImages {
    fun exists(imageId: Uuid): Boolean
}
