// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.features.images.application.PortraitUse
import io.github.ertyio.suiterol.features.images.application.PortraitUses
import io.github.ertyio.suiterol.features.npcs.application.NpcRepository
import io.github.ertyio.suiterol.features.playercharacters.application.PcRepository
import kotlin.uuid.Uuid

/**
 * The portraits of NPCs and PCs as `images` sees them (plan 012 section 2.5): both features own the portrait of their
 * entities; this reads and clears them through their repositories, inside the transaction of the caller.
 */
internal class PortraitUsesOverRepositories(
    private val npcs: NpcRepository,
    private val pcs: PcRepository,
) : PortraitUses {
    override fun all(): List<PortraitUse> =
        npcs.withPortrait().mapNotNull { npc -> npc.portraitImageId?.let { PortraitUse(it, npc.toSummary()) } } +
            pcs.withPortrait().mapNotNull { pc -> pc.portraitImageId?.let { PortraitUse(it, pc.toSummary()) } }

    override fun ofImage(imageId: Uuid): List<EntitySummary> = all().filter { it.imageId == imageId }.map { it.user }

    override fun clear(imageId: Uuid) {
        npcs.clearPortrait(imageId)
        pcs.clearPortrait(imageId)
    }
}
