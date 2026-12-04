// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef

sealed class LinkError(
    message: String,
) : RuntimeException(message)

/** An entity a link refers to (or asks about) does not exist in the campaign. */
class EntityNotFound(
    val ref: EntityRef,
) : LinkError("${ref.type} ${ref.id} not found")
