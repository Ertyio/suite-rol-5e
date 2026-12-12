// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.gamma.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition

// Gamma owns a type; this file names one, but GammaOther names another (review F1).
class GammaType : EntityTypeDefinition {
    override val type = EntityType.ORGANIZATION
}
