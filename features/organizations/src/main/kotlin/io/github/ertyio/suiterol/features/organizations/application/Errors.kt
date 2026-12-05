// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.features.organizations.domain.OrganizationRef
import kotlin.uuid.Uuid

sealed class OrganizationError(
    message: String,
) : RuntimeException(message)

/** The organization does not exist in the campaign. */
class OrganizationNotFound(
    val id: Uuid,
) : OrganizationError("Organization $id not found")

/** Other organizations already have the same name (and disambiguator); [matches] lists them. */
class DuplicateOrganizationName(
    val matches: List<OrganizationRef>,
) : OrganizationError("An organization with the same name already exists")
