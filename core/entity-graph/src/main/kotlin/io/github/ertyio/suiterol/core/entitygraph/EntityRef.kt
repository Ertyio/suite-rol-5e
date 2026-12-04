// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.uuid.Uuid

/** Reference to an entity: its [type] and its [id]. */
data class EntityRef(
    val type: EntityType,
    val id: Uuid,
)
