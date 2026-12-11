// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.SpecializationGraph
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * Spec 014 FR-016, FR-017: a class is a specialization of another, one link from the specialization to the more
 * general class. The same pair again is accepted and changes nothing; several parents are allowed.
 */
class AddSpecialization(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val relationsChanged: RelationsChanged,
) {
    /**
     * Throws [EntityNotFound] when either is not a class of the campaign, and [SpecializationCycle], naming the
     * classes, when it is the same class or the parent already is, directly or through others, a specialization of
     * the child; every other link stays as it was.
     */
    operator fun invoke(
        childId: Uuid,
        parentId: Uuid,
    ) {
        transactions.inTransaction {
            val child = directory.require(characterClassRef(childId))
            val parent = directory.require(characterClassRef(parentId))
            if (repository.find(LinkKind.SPECIALIZES, childId, parentId) != null) return@inTransaction
            val cycle =
                SpecializationGraph(repository.specializationEdges()).cycleIfAdded(childId, parentId)
            if (cycle != null) {
                val named = cycle.map { id -> listOf(child, parent).firstOrNull { it.ref.id == id } ?: summaryOf(id) }
                throw SpecializationCycle(named)
            }
            val link = Link(Uuid.generateV7(), LinkKind.SPECIALIZES, child.ref, parent.ref, clock.now())
            if (repository.insertIfAbsent(link)) relationsChanged.changed(child.ref, parent.ref)
        }
    }

    private fun summaryOf(id: Uuid): EntitySummary = directory.require(characterClassRef(id))
}

/** Spec 014 FR-016: a class is no longer a specialization of another; only the link goes, never a class. */
class RemoveSpecialization(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [SpecializationNotFound] when the link does not exist. */
    operator fun invoke(
        childId: Uuid,
        parentId: Uuid,
    ) {
        transactions.inTransaction {
            if (!repository.delete(LinkKind.SPECIALIZES, childId, parentId)) {
                throw SpecializationNotFound(childId, parentId)
            }
            relationsChanged.changed(characterClassRef(childId), characterClassRef(parentId))
        }
    }
}

/**
 * A class's place among the specializations (spec 014 FR-016, FR-017): its direct [parents] and [specializations],
 * each alphabetically ignoring case and accents, and the ids of every [ancestorIds] and [descendantIds], from which
 * the web disables the classes that would close a cycle.
 */
data class ClassLineageView(
    val parents: List<EntitySummary>,
    val specializations: List<EntitySummary>,
    val ancestorIds: List<Uuid>,
    val descendantIds: List<Uuid>,
)

/** Spec 014 FR-016, FR-017: the lineage of a class, from one read of every `SPECIALIZES` edge. */
class ClassLineage(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the class does not exist. */
    operator fun invoke(classId: Uuid): ClassLineageView {
        directory.require(characterClassRef(classId))
        val graph = SpecializationGraph(repository.specializationEdges())
        return ClassLineageView(
            parents = repository.fromSource(LinkKind.SPECIALIZES, classId).summaries { it.target },
            specializations = repository.toTargets(LinkKind.SPECIALIZES, listOf(classId)).summaries { it.source },
            ancestorIds = graph.ancestorsOf(classId),
            descendantIds = graph.descendantsOf(classId),
        )
    }

    private fun List<Link>.summaries(end: (Link) -> EntityRef) =
        mapNotNull { directory.summary(end(it)) }.sortedWith(summaryOrder)
}
