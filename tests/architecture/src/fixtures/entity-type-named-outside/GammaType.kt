// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.gamma.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition

// Gamma owns a type, but this file names two.
class GammaType : EntityTypeDefinition {
    override val type = EntityType.ORGANIZATION
    val other = EntityType.INFORMATION
}
