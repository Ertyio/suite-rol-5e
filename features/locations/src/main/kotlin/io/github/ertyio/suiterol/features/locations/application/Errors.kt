// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.application

import io.github.ertyio.suiterol.features.locations.domain.LocationRef
import kotlin.uuid.Uuid

sealed class LocationError(
    message: String,
) : RuntimeException(message)

/** The location (or the requested parent) does not exist in the campaign. */
class LocationNotFound(
    val id: Uuid,
) : LocationError("Location $id not found")

/** FR-013: other locations already have the same name (and disambiguator); [matches] lists them. */
class DuplicateLocationName(
    val matches: List<LocationRef>,
) : LocationError("A location with the same name already exists")

/** FR-014: the location has locations inside and the request did not say what to do with them. */
class ContainedChoiceRequired(
    val id: Uuid,
    val contained: Int,
) : LocationError("Location $id contains $contained locations: choose to delete them or move them up")

/** FR-019: the new parent is the location itself or one of its contained locations. */
class LocationCycle(
    val id: Uuid,
) : LocationError("Location $id cannot be inside itself or inside one of its contained locations")
