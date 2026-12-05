// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import kotlin.uuid.Uuid

/** Persistence of the PCs of the open campaign. Implemented by the persistence adapter. */
interface PcRepository {
    fun insert(pc: PlayerCharacter)

    /** Replaces the stored values of the PC with the same id. */
    fun update(pc: PlayerCharacter)

    fun find(id: Uuid): PlayerCharacter?

    /** PCs whose name has the same [NameKey], in no particular order. */
    fun findByNameKey(key: NameKey): List<PlayerCharacter>

    /** Every PC, in no particular order. */
    fun all(): List<PlayerCharacter>

    fun count(): Int
}

/** Keeps the search document of a PC in sync; wired to the search feature in `apps/api` (FR-023). */
fun interface PcSearchIndexer {
    fun index(document: SearchDocument)
}
