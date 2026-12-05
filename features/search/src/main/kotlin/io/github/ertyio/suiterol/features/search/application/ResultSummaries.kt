// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary

/**
 * Port: the summaries of the entities found by a search, read from their features by primary key. The search index
 * is never used for this: its identifying columns are not indexed (NFR-004).
 */
fun interface ResultSummaries {
    /** The summary of each of [refs] that still exists, in one batch. */
    fun of(refs: List<EntityRef>): Map<EntityRef, EntitySummary>
}
