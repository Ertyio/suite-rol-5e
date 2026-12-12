// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.alpha.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition

// Alpha owns a type: its files may name that one type.
class AlphaType : EntityTypeDefinition {
    override val type = EntityType.NPC
}
