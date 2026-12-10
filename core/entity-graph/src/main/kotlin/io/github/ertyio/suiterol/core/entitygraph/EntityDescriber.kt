// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.uuid.Uuid

/** Port implemented by every feature that owns entities of one [type]; registered in the composition root. */
interface EntityDescriber {
    /** The entity type this describer handles. */
    val type: EntityType

    /** The summary of the entity [id], or null when it does not exist. */
    fun summary(id: Uuid): EntitySummary?

    /** The search document of the entity [id], or null when it does not exist. */
    fun searchDocument(id: Uuid): SearchDocument?

    /** What this feature contributes to the export and import of a campaign (spec 013); it has no default. */
    val porting: PortableContributor
}
