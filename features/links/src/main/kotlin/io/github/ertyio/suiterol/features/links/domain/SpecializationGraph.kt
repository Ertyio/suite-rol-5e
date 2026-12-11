// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

import kotlin.uuid.Uuid

/**
 * The specializations of a campaign as a directed graph (spec 014 FR-016, FR-017): each edge goes from a
 * specialization (the child) to the more general class (the parent). Pure and in memory: the cycle check loads every
 * edge once and walks it here, which keeps a campaign with 2 000 edges far below the 200 ms of NFR-004.
 */
class SpecializationGraph(
    edges: Collection<Pair<Uuid, Uuid>> = emptyList(),
) {
    private val parentsOf = HashMap<Uuid, MutableList<Uuid>>()
    private val childrenOf = HashMap<Uuid, MutableList<Uuid>>()

    init {
        edges.forEach { (child, parent) -> add(child, parent) }
    }

    /** Adds the edge "[child] is a specialization of [parent]"; the caller has checked [cycleIfAdded]. */
    fun add(
        child: Uuid,
        parent: Uuid,
    ) {
        parentsOf.getOrPut(child) { mutableListOf() } += parent
        childrenOf.getOrPut(parent) { mutableListOf() } += child
    }

    /** Every class [id] is, directly or through others, a specialization of, without [id]; nearest first. */
    fun ancestorsOf(id: Uuid): List<Uuid> = reach(id, parentsOf).keys.toList()

    /** Every class that is, directly or through others, a specialization of [id], without [id]; nearest first. */
    fun descendantsOf(id: Uuid): List<Uuid> = reach(id, childrenOf).keys.toList()

    /**
     * Null when adding "[child] is a specialization of [parent]" is allowed. Otherwise the path that would close the
     * cycle, from [child] through [parent] and the classes between them back to [child]; for a class and itself,
     * `[child, child]`.
     */
    fun cycleIfAdded(
        child: Uuid,
        parent: Uuid,
    ): List<Uuid>? {
        val reached = if (child == parent) null else reach(parent, parentsOf)
        return when {
            child == parent -> listOf(child, child)
            reached == null || child !in reached -> null
            else -> listOf(child, parent) + wayBack(reached, from = child, to = parent)
        }
    }

    /** The nodes after [to] up to [from] (both ends included) along the predecessors of [reached]. */
    private fun wayBack(
        reached: Map<Uuid, Uuid>,
        from: Uuid,
        to: Uuid,
    ): List<Uuid> {
        val way = ArrayDeque<Uuid>()
        var current = from
        while (current != to) {
            way.addFirst(current)
            current = reached.getValue(current)
        }
        return way
    }

    /** Breadth-first search from [start] along [next]; maps each node reached (not [start]) to the one it came from. */
    private fun reach(
        start: Uuid,
        next: Map<Uuid, List<Uuid>>,
    ): Map<Uuid, Uuid> {
        val reached = linkedMapOf<Uuid, Uuid>()
        val queue = ArrayDeque<Uuid>()
        queue += start
        val seen = mutableSetOf(start)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            for (other in next[node].orEmpty()) {
                if (seen.add(other)) {
                    reached[other] = node
                    queue += other
                }
            }
        }
        return reached
    }
}
