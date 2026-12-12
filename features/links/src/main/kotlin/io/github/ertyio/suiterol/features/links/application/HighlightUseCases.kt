// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** A PC's own "Tiene" cannot be highlighted: no highlight for the new kinds in spec 016 (spec §3). */
private fun Link.hasPcEnd(pcId: Uuid): Boolean =
    kind != LinkKind.HOLDS &&
        ((source.type == EntityType.PC && source.id == pcId) || (target.type == EntityType.PC && target.id == pcId))

/** FR-025: a PC marks one of its relations (a link that has it as an end) as highlighted. */
class HighlightRelation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws [EntityNotFound] for an unknown PC and [LinkNotFound] for a link that is not one of the PC's. */
    operator fun invoke(
        pcId: Uuid,
        linkId: Uuid,
    ) {
        transactions.inTransaction {
            directory.require(pcRef(pcId))
            val link = repository.findById(linkId)
            if (link == null || !link.hasPcEnd(pcId)) throw LinkNotFound(linkId)
            repository.addHighlight(linkId, pcId, clock.now())
        }
    }
}

/** FR-025: a PC unmarks a highlighted relation; unmarking one that is not highlighted changes nothing. */
class UnhighlightRelation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
) {
    /**
     * Throws [EntityNotFound] for an unknown PC and [LinkNotFound] for a link that exists but is not one of the PC's;
     * a link that no longer exists changed nothing to undo.
     */
    operator fun invoke(
        pcId: Uuid,
        linkId: Uuid,
    ) {
        transactions.inTransaction {
            directory.require(pcRef(pcId))
            val link = repository.findById(linkId)
            if (link != null && !link.hasPcEnd(pcId)) throw LinkNotFound(linkId)
            repository.removeHighlight(linkId, pcId)
        }
    }
}
