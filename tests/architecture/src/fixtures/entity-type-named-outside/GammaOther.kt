// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.gamma.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType

// One type in this file, but not Gamma's own.
fun isPlace(ref: EntityRef): Boolean = ref.type == EntityType.LOCATION
