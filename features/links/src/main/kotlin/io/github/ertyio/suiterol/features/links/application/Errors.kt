// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import kotlin.uuid.Uuid

sealed class LinkError(
    message: String,
) : RuntimeException(message)

/** An entity a link refers to (or asks about) does not exist in the campaign. */
class EntityNotFound(
    val ref: EntityRef,
) : LinkError("${ref.type} ${ref.id} not found")

/** The link does not exist, or it does not have the PC as an end, so the PC cannot highlight it (FR-025). */
class LinkNotFound(
    val linkId: Uuid,
) : LinkError("link $linkId not found")

/** The id of an `ABOUT` target is not a PC, NPC, location or organization of the campaign. */
class AboutTargetNotFound(
    val entityId: Uuid,
) : LinkError("entity $entityId is not a PC, NPC, location or organization of the campaign")
