// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.uuid.Uuid

/** Persistence of the PCs of the open campaign. Implemented by the persistence adapter. */
@Suppress("TooManyFunctions")
interface PcRepository {
    fun insert(pc: PlayerCharacter)

    /** Replaces the stored values of the PC with the same id. */
    fun update(pc: PlayerCharacter)

    fun find(id: Uuid): PlayerCharacter?

    /** PCs whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<PlayerCharacter>

    /** Every PC, in no particular order. */
    fun all(): List<PlayerCharacter>

    /** The distinct roles in use (case variants may repeat). */
    fun allRoles(): List<String>

    /** Removes the PC and its roles; its links and search document are removed by the caller. */
    fun delete(id: Uuid)

    /** Sets (or with null removes) the portrait of the PC; nothing else of the PC changes, `updatedAt` included. */
    fun setPortrait(
        id: Uuid,
        imageId: Uuid?,
    )

    /** Removes [imageId] as the portrait of every PC that has it. */
    fun clearPortrait(imageId: Uuid)

    /** The PCs that have a portrait; their roles are not read. */
    fun withPortrait(): List<PlayerCharacter>

    fun count(): Int
}

/**
 * The names of the organizations a PC belongs to, each once (FR-022); wired to `links` in `apps/api`. An organization
 * with a disambiguator is written "Name Disambiguator".
 */
fun interface PcOrganizationNames {
    /** Empty when the PC belongs to no organization or does not exist. */
    fun of(pcId: Uuid): List<String>
}

/**
 * The names of the locations a PC knows and of every location containing them, each once (spec 008 FR-007); wired to
 * `links` and `locations` in `apps/api`. A location with a disambiguator is written "Name Disambiguator".
 */
fun interface PcLocationNames {
    /** Empty when the PC knows no location or does not exist. */
    fun of(pcId: Uuid): List<String>
}

/** Every role of the PCs and the NPCs of the campaign, for suggestions (spec 008 FR-005); wired in `apps/api`. */
fun interface CampaignRoles {
    /** Case variants may repeat. */
    fun all(): List<String>
}

/** Keeps the search document of a PC in sync; wired to the search feature in `apps/api` (FR-023). */
fun interface PcSearchIndexer {
    fun index(document: SearchDocument)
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
