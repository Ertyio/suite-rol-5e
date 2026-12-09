// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassPorting
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassRepository
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

private class PortingClassStore : CharacterClassRepository {
    val rows = linkedMapOf<Uuid, CharacterClass>()

    override fun insert(characterClass: CharacterClass) {
        rows[characterClass.id] = characterClass
    }

    override fun all(): List<CharacterClass> = rows.values.toList()

    override fun find(id: Uuid): CharacterClass? = rows[id]

    override fun update(characterClass: CharacterClass) = error("unused")

    override fun findByNameKey(key: NameKey): List<CharacterClass> = error("unused")

    override fun delete(id: Uuid) = error("unused")

    override fun count(): Int = rows.size
}

class CharacterClassPortingTest {
    private val store = PortingClassStore()
    private val porting = CharacterClassPorting(store)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val created = Instant.parse("2026-01-02T03:04:05Z")

    private fun part(name: String) =
        PortablePart(
            EntityRef(EntityType.CHARACTER_CLASS, Uuid.generateV7()),
            mapOf("nombre" to PortableValue.Text(name, line = 2)),
        )

    @Test
    fun `owns the clase keys and no section`() {
        assertEquals(listOf("nombre", "creado", "modificado"), porting.keys(EntityType.CHARACTER_CLASS).map { it.name })
        assertTrue(porting.sections(EntityType.CHARACTER_CLASS).isEmpty())
        assertTrue(porting.keys(EntityType.PC).isEmpty())
    }

    @Test
    fun `exports and imports a class keeping its id and times`() {
        val herrera = CharacterClass(Uuid.generateV7(), "Herrera", created, now)
        store.insert(herrera)
        val exported = porting.export()
        val other = PortingClassStore()
        CharacterClassPorting(other).import(exported, now)
        assertEquals(herrera, other.find(herrera.id))
        assertEquals(exported, CharacterClassPorting(other).export())
    }

    @Test
    fun `class names are unique ignoring case and accents`() {
        val problems = porting.check(listOf(part("Clérigo"), part("clerigo"), part("Bardo")), emptySet())
        assertEquals(1, problems.size)
        assertEquals(2, problems.single().line)
    }

    @Test
    fun `a name over the limit is an error`() {
        assertEquals(1, porting.check(listOf(part("x".repeat(121))), emptySet()).size)
    }
}
