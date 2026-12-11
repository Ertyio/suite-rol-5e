// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.SpecializationCycle
import io.github.ertyio.suiterol.features.links.application.SpecializationNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.Uuid

class SpecializationUseCasesTest {
    private val world = World()
    private val entities = world.entities
    private val smith = entities.characterClass("Herrero")
    private val engraver = entities.characterClass("Grabador")
    private val echoForger = entities.characterClass("Forjador de ecos")
    private val metallurgist = entities.characterClass("Metalúrgico")

    private fun classRef(id: Uuid) = EntityRef(EntityType.CHARACTER_CLASS, id)

    private fun specializations() = world.links.rows.filter { it.kind == LinkKind.SPECIALIZES }

    @Test
    fun `a class is a specialization of another with one link from the specialization`() {
        world.addSpecialization(echoForger, smith)
        val link = specializations().single()
        assertEquals(classRef(echoForger), link.source)
        assertEquals(classRef(smith), link.target)
        assertEquals(listOf(classRef(echoForger) to classRef(smith)), world.relationsChanged.pairs)
    }

    @Test
    fun `a class may have several parents and the same pair again changes nothing`() {
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(echoForger, engraver)
        world.relationsChanged.clear()
        world.addSpecialization(echoForger, smith)
        assertEquals(2, specializations().size)
        assertEquals(emptyList(), world.relationsChanged.pairs)
    }

    @Test
    fun `a class is not a specialization of itself and nothing is stored`() {
        val cycle = assertFailsWith<SpecializationCycle> { world.addSpecialization(smith, smith) }
        assertEquals(listOf("Herrero", "Herrero"), cycle.path.map { it.name })
        assertEquals(emptyList(), specializations())
    }

    @Test
    fun `a direct cycle names the classes in order and leaves the other links unchanged`() {
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(echoForger, engraver)
        val before = specializations()
        val cycle = assertFailsWith<SpecializationCycle> { world.addSpecialization(smith, echoForger) }
        assertEquals(listOf("Herrero", "Forjador de ecos", "Herrero"), cycle.path.map { it.name })
        assertEquals(before, specializations())
    }

    @Test
    fun `an indirect cycle names every class in order`() {
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(smith, metallurgist)
        val cycle = assertFailsWith<SpecializationCycle> { world.addSpecialization(metallurgist, echoForger) }
        assertEquals(
            listOf("Metalúrgico", "Forjador de ecos", "Herrero", "Metalúrgico"),
            cycle.path.map { it.name },
        )
    }

    @Test
    fun `two paths to the same class are allowed`() {
        val artisan = entities.characterClass("Artesano")
        world.addSpecialization(smith, artisan)
        world.addSpecialization(engraver, artisan)
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(echoForger, engraver)
        world.addSpecialization(echoForger, artisan)
        assertEquals(5, specializations().size)
    }

    @Test
    fun `both ends must be classes of the campaign`() {
        val elira = entities.npc("Elira")
        assertFailsWith<EntityNotFound> { world.addSpecialization(echoForger, Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.addSpecialization(Uuid.random(), smith) }
        assertFailsWith<EntityNotFound> { world.addSpecialization(echoForger, elira) }
        assertEquals(emptyList(), specializations())
    }

    @Test
    fun `removing a specialization removes only that link and removing it again fails`() {
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(echoForger, engraver)
        world.relationsChanged.clear()
        world.removeSpecialization(echoForger, smith)
        assertEquals(listOf(classRef(engraver)), specializations().map { it.target })
        assertEquals(listOf(classRef(echoForger) to classRef(smith)), world.relationsChanged.pairs)
        assertFailsWith<SpecializationNotFound> { world.removeSpecialization(echoForger, smith) }
    }

    @Test
    fun `the lineage lists parents and specializations alphabetically with every ancestor and descendant`() {
        val pulisher = entities.characterClass("pulidor")
        val acid = entities.characterClass("Ácido grabador")
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(echoForger, engraver)
        world.addSpecialization(pulisher, smith)
        world.addSpecialization(acid, smith)
        world.addSpecialization(smith, metallurgist)

        val ofSmith = world.classLineage(smith)
        assertEquals(listOf("Metalúrgico"), ofSmith.parents.map { it.name })
        assertEquals(listOf("Ácido grabador", "Forjador de ecos", "pulidor"), ofSmith.specializations.map { it.name })
        assertEquals(listOf(metallurgist), ofSmith.ancestorIds)
        assertEquals(setOf(echoForger, pulisher, acid), ofSmith.descendantIds.toSet())

        val ofEchoForger = world.classLineage(echoForger)
        assertEquals(listOf("Grabador", "Herrero"), ofEchoForger.parents.map { it.name })
        assertEquals(emptyList(), ofEchoForger.specializations)
        assertEquals(setOf(smith, engraver, metallurgist), ofEchoForger.ancestorIds.toSet())
        assertEquals(emptyList(), ofEchoForger.descendantIds)
        assertFailsWith<EntityNotFound> { world.classLineage(Uuid.random()) }
        assertFailsWith<EntityNotFound> { world.classLineage(entities.npc("Elira")) }
    }

    @Test
    fun `deleting a class removes its specializations in both directions, keeps the others and counts them`() {
        val item = entities.information("Los herreros no firman")
        world.addAbout(item, smith)
        world.addSpecialization(echoForger, smith)
        world.addSpecialization(smith, metallurgist)
        world.addSpecialization(echoForger, engraver)
        val counts = world.linkCounts(classRef(smith))
        assertEquals(2, counts.specializations)
        assertEquals(1, counts.about)
        world.removeEntityLinks(classRef(smith))
        assertEquals(listOf(classRef(engraver)), specializations().map { it.target })
        assertEquals(listOf(smith), world.relationsRemoved.ids)
        assertEquals(1, world.linkCounts(classRef(engraver)).specializations)
    }
}
