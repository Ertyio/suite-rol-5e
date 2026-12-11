// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.features.links.domain.SpecializationGraph
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class SpecializationGraphTest {
    private val artisan = Uuid.generateV7()
    private val smith = Uuid.generateV7()
    private val engraver = Uuid.generateV7()
    private val echoForger = Uuid.generateV7()
    private val metallurgist = Uuid.generateV7()

    @Test
    fun `an empty graph has no ancestors, no descendants and allows any pair but a class with itself`() {
        val graph = SpecializationGraph(emptyList())
        assertEquals(emptyList(), graph.ancestorsOf(smith))
        assertEquals(emptyList(), graph.descendantsOf(smith))
        assertNull(graph.cycleIfAdded(smith, engraver))
    }

    @Test
    fun `a class that specializes itself is the cycle child and child`() {
        assertEquals(listOf(smith, smith), SpecializationGraph(emptyList()).cycleIfAdded(smith, smith))
    }

    @Test
    fun `a direct cycle is named from the would-be child through the would-be parent back to it`() {
        val graph = SpecializationGraph(listOf(echoForger to smith, echoForger to engraver))
        assertEquals(listOf(smith, echoForger, smith), graph.cycleIfAdded(smith, echoForger))
        assertEquals(listOf(engraver, echoForger, engraver), graph.cycleIfAdded(engraver, echoForger))
    }

    @Test
    fun `an indirect cycle lists every class in order`() {
        val graph = SpecializationGraph(listOf(echoForger to smith, smith to metallurgist))
        assertEquals(
            listOf(metallurgist, echoForger, smith, metallurgist),
            graph.cycleIfAdded(metallurgist, echoForger),
        )
    }

    @Test
    fun `several parents and two paths to the same class are not a cycle`() {
        val graph = SpecializationGraph(listOf(smith to artisan, engraver to artisan, echoForger to smith))
        assertNull(graph.cycleIfAdded(echoForger, engraver))
        assertNull(graph.cycleIfAdded(echoForger, artisan))
        graph.add(echoForger, engraver)
        graph.add(echoForger, artisan)
        assertEquals(setOf(smith, engraver, artisan), graph.ancestorsOf(echoForger).toSet())
    }

    @Test
    fun `ancestors and descendants are transitive and leave the class out`() {
        val graph = SpecializationGraph(listOf(echoForger to smith, smith to metallurgist, engraver to metallurgist))
        assertEquals(listOf(smith, metallurgist), graph.ancestorsOf(echoForger))
        assertEquals(emptyList(), graph.ancestorsOf(metallurgist))
        assertEquals(setOf(smith, engraver, echoForger), graph.descendantsOf(metallurgist).toSet())
        assertEquals(listOf(echoForger), graph.descendantsOf(smith))
        assertEquals(emptyList(), graph.descendantsOf(echoForger))
    }

    @Test
    fun `a diamond is allowed and every class is listed once`() {
        val graph = SpecializationGraph(listOf(smith to artisan, engraver to artisan, echoForger to smith))
        graph.add(echoForger, engraver)
        assertEquals(listOf(smith, engraver, artisan), graph.ancestorsOf(echoForger))
        assertEquals(setOf(smith, engraver, echoForger), graph.descendantsOf(artisan).toSet())
    }
}
