// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

import io.github.ertyio.suiterol.features.search.domain.RelationDocument
import io.github.ertyio.suiterol.features.search.domain.RelationHit
import kotlin.uuid.Uuid

/** Port towards the relation index of the open campaign (spec 010); every write joins the caller's transaction. */
interface RelationIndexStore {
    /** Replaces the documents of every relation between [a] and [b], in either direction, by [documents]. */
    fun replaceBetween(
        a: Uuid,
        b: Uuid,
        documents: List<RelationDocument>,
    )

    /** Replaces the documents of every relation that starts or ends at [entityId] by [documents]. */
    fun replaceInvolving(
        entityId: Uuid,
        documents: List<RelationDocument>,
    )

    /** Removes the documents of every relation that starts or ends at [entityId]. */
    fun removeInvolving(entityId: Uuid)

    /** Replaces every document of the campaign by [documents]. */
    fun replaceAll(documents: List<RelationDocument>)

    /** True when the index holds no document (one indexed query). */
    fun isEmpty(): Boolean

    /**
     * The relations in which every word of [words] (one of its alternatives) matches one of the four texts of the
     * document **and** at least one word matches the reading from the source or from the target (FR-010). Ranked by
     * relevance, then by key; at most [limit] hits.
     */
    fun find(
        words: List<List<TermAlternative>>,
        limit: Int,
    ): List<RelationHit>
}

/**
 * Keeps the relation index current (spec 010 FR-012). The documents are built by `links`; `apps/api` passes them in
 * from inside the write transaction.
 */
class IndexRelations(
    private val store: RelationIndexStore,
) {
    /** Replaces the documents between [a] and [b] with the current ones. */
    fun between(
        a: Uuid,
        b: Uuid,
        documents: List<RelationDocument>,
    ) = store.replaceBetween(a, b, documents)

    /** Replaces the documents of the entity [entityId] with the current ones. */
    fun involving(
        entityId: Uuid,
        documents: List<RelationDocument>,
    ) = store.replaceInvolving(entityId, documents)

    /** Removes the documents of the entity [entityId] (it was deleted). */
    fun remove(entityId: Uuid) = store.removeInvolving(entityId)

    /** True when no relation is indexed. */
    fun isEmpty() = store.isEmpty()

    /** Rebuilds the whole index from [documents]. */
    fun rebuild(documents: List<RelationDocument>) = store.replaceAll(documents)
}
