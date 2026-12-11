// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import io.github.ertyio.suiterol.features.knowledge.domain.KnowledgeRoles

/** The roles the owners declare today, listed in the order the sources were listed before the registry. */
val testRoles =
    KnowledgeRoles(
        mapOf(
            EntityType.ORGANIZATION to KnowledgeRole.SOURCE,
            EntityType.LOCATION to KnowledgeRole.SOURCE,
            EntityType.CHARACTER_CLASS to KnowledgeRole.SOURCE,
            EntityType.WORLD_CONCEPT to KnowledgeRole.SOURCE,
            EntityType.PC to KnowledgeRole.HOLDER,
            EntityType.NPC to KnowledgeRole.NONE,
            EntityType.INFORMATION to KnowledgeRole.NONE,
        ),
    )
