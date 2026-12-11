// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableText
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
    fun `owns the clase keys and the description section`() {
        assertEquals(listOf("nombre", "creado", "modificado"), porting.keys(EntityType.CHARACTER_CLASS).map { it.name })
        val sections = porting.sections(EntityType.CHARACTER_CLASS)
        assertEquals(listOf("Descripción"), sections.map { it.heading })
        assertEquals(listOf(MentionField.DESCRIPTION), sections.map { it.field })
        assertTrue(porting.keys(EntityType.PC).isEmpty())
        assertTrue(porting.sections(EntityType.PC).isEmpty())
    }

    @Test
    fun `exports and imports the description of a class`() {
        val smith = CharacterClass(Uuid.generateV7(), "Herrero", created, now, "Templan el metal con canciones")
        val plain = CharacterClass(Uuid.generateV7(), "Pícaro", created, now)
        store.insert(smith)
        store.insert(plain)
        val exported = porting.export()
        assertEquals(
            listOf("Descripción"),
            exported.first { it.ref.id == smith.id }.texts.map { it.heading },
        )
        assertTrue(exported.first { it.ref.id == plain.id }.texts.isEmpty())
        val other = PortingClassStore()
        CharacterClassPorting(other).import(exported, now)
        assertEquals(smith, other.find(smith.id))
        assertEquals(plain, other.find(plain.id))
    }

    @Test
    fun `a description over 10 000 characters is an error and a long block is not this contributor's business`() {
        fun withText(
            heading: String,
            size: Int,
        ) = part("Herrero").copy(texts = listOf(PortableText(heading, "x".repeat(size))))
        assertEquals(1, porting.check(listOf(withText("Descripción", 10_001)), emptySet()).size)
        assertTrue(porting.check(listOf(withText("Descripción", 10_000)), emptySet()).isEmpty())
        assertTrue(porting.check(listOf(withText("Conocimiento común", 20_000)), emptySet()).isEmpty())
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
