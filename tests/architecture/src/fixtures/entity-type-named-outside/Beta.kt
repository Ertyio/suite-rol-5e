// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.beta.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType

// Beta owns no entity type, and it branches on two of them.
fun badgeOf(ref: EntityRef): String =
    when (ref.type) {
        EntityType.NPC -> "npc"
        EntityType.PC -> "pc"
        else -> "other"
    }
