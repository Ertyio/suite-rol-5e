// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.concepts.application

import io.github.ertyio.suiterol.features.concepts.domain.WorldConceptRef
import kotlin.uuid.Uuid

sealed class WorldConceptError(
    message: String,
) : RuntimeException(message)

/** The concept does not exist in the campaign. */
class WorldConceptNotFound(
    val id: Uuid,
) : WorldConceptError("WorldConcept $id not found")

/** Other concepts already have the same name (and disambiguator); [matches] lists them. */
class DuplicateWorldConceptName(
    val matches: List<WorldConceptRef>,
) : WorldConceptError("A concept with the same name already exists")
