// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.features.npcs.domain.NpcRef
import kotlin.uuid.Uuid

sealed class NpcError(
    message: String,
) : RuntimeException(message)

/** The NPC does not exist in the campaign. */
class NpcNotFound(
    val id: Uuid,
) : NpcError("NPC $id not found")

/** FR-013: other NPCs already have the same name (and disambiguator); [matches] lists them. */
class DuplicateNpcName(
    val matches: List<NpcRef>,
) : NpcError("An NPC with the same name already exists")

/** Spec 012 FR-015: the image chosen as a portrait does not exist in the campaign. */
class PortraitImageNotFound(
    val imageId: Uuid,
) : NpcError("Image $imageId not found")
