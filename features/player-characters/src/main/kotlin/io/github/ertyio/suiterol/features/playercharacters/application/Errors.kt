// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.features.playercharacters.domain.PcRef
import kotlin.uuid.Uuid

sealed class PcError(
    message: String,
) : RuntimeException(message)

/** The PC does not exist in the campaign. */
class PcNotFound(
    val id: Uuid,
) : PcError("Player character $id not found")

/** Other PCs already have the same name (and disambiguator); [matches] lists them. */
class DuplicatePcName(
    val matches: List<PcRef>,
) : PcError("A player character with the same name already exists")

/** Spec 012 FR-015: the image chosen as a portrait does not exist in the campaign. */
class PortraitImageNotFound(
    val imageId: Uuid,
) : PcError("Image $imageId not found")
