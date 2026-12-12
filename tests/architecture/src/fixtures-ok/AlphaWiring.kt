// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.core.entitygraph.EntityType

// A wiring file names the one type it wires.
internal object AlphaWiring : EntityTypeWiring<Unit> {
    override val type = EntityType.NPC
}
