// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.RelationSearchText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class RelationSearchDocumentsTest {
    private val world = World()
    private val entities = world.entities
    private val elira = entities.npc("Elira", disambiguator = "del puerto")
    private val varo = entities.npc("Varo")
    private val kael = entities.pc("Kael")
    private val gremio = entities.organization("Gremio")
    private val puerto = entities.location("Puerto")
    private val posada = entities.location("Posada", parent = puerto)
    private val bodega = entities.location("Bodega", parent = posada)

    private fun ref(
        type: EntityType,
        id: Uuid,
    ) = EntityRef(type, id)

    private val eliraRef = ref(EntityType.NPC, elira)
    private val gremioRef = ref(EntityType.ORGANIZATION, gremio)
    private val puertoRef = ref(EntityType.LOCATION, puerto)
    private val posadaRef = ref(EntityType.LOCATION, posada)

    private fun RelationSearchText.describe() = "$sourceName|$sourceReading|${targetReading.orEmpty()}|$targetName"

    @Test
    fun `a free relation is searched by its labels and the names of its ends with the disambiguator`() {
        val relation = world.createFreeRelation(NewFreeRelation(elira, varo, "hermana de", "hermano de")).relation
        val text = world.relationDocuments.between(eliraRef, ref(EntityType.NPC, varo)).single()
        assertEquals(relation.id.toString(), text.key)
        assertEquals(eliraRef, text.source)
        assertEquals("Elira del puerto|hermana de|hermano de|Varo", text.describe())
    }

    @Test
    fun `a free relation without an inverse label has no reading from the target`() {
        world.createFreeRelation(NewFreeRelation(elira, varo, "debe dinero a", null))
        assertEquals(
            listOf("Elira del puerto|debe dinero a||Varo"),
            world.relationDocuments.involving(elira).map { it.describe() },
        )
    }

    @Test
    fun `a specialization is searched by its two readings from either class`() {
        val herrero = entities.characterClass("Herrero")
        val forjador = entities.characterClass("Forjador de ecos")
        world.addSpecialization(forjador, herrero)
        val expected = "Forjador de ecos|es especialización de|tiene como especialización|Herrero"
        assertEquals(listOf(expected), world.relationDocuments.involving(herrero).map { it.describe() })
        assertEquals(
            listOf(expected),
            world.relationDocuments
                .between(
                    EntityRef(EntityType.CHARACTER_CLASS, herrero),
                    EntityRef(EntityType.CHARACTER_CLASS, forjador),
                ).map { it.describe() },
        )
        assertEquals(true, expected in world.relationDocuments.all().map { it.describe() })
    }

    @Test
    fun `a typed link is searched by its two readings and keeps its link id as key`() {
        world.addMember(gremio, elira)
        world.setAttitude(elira, kael, AttitudeValue.HOSTILE, null)
        val texts = world.relationDocuments.involving(elira).sortedBy { it.sourceReading }
        assertEquals(
            listOf(
                "Elira del puerto|actitud hacia|actitud de|Kael",
                "Elira del puerto|miembro de|tiene como miembro|Gremio",
            ),
            texts.map { it.describe() },
        )
        assertEquals(
            setOf(
                world.links.rows[0]
                    .id
                    .toString(),
                world.links.rows[1]
                    .id
                    .toString(),
            ),
            texts.map { it.key }.toSet(),
        )
    }

    @Test
    fun `between joins both directions and excludes other pairs`() {
        world.addMember(gremio, elira)
        world.createFreeRelation(NewFreeRelation(gremio, elira, "tiene como maestra a", null))
        world.createFreeRelation(NewFreeRelation(elira, varo, "hermana de", null))
        val forward = world.relationDocuments.between(eliraRef, gremioRef)
        val backward = world.relationDocuments.between(gremioRef, eliraRef)
        assertEquals(2, forward.size)
        assertEquals(forward.map { it.key }.toSet(), backward.map { it.key }.toSet())
        assertEquals(emptyList(), world.relationDocuments.between(gremioRef, ref(EntityType.NPC, varo)))
    }

    @Test
    fun `involving a location includes its parent and its direct children, as dentro de`() {
        val texts = world.relationDocuments.involving(posada)
        assertEquals(
            setOf("Posada|dentro de|contiene|Puerto", "Bodega|dentro de|contiene|Posada"),
            texts.map { it.describe() }.toSet(),
        )
        assertEquals(setOf("inside:$posada", "inside:$bodega"), texts.map { it.key }.toSet())
        assertEquals(
            listOf("Posada|dentro de|contiene|Puerto"),
            world.relationDocuments.involving(puerto).map {
                it.describe()
            },
        )
    }

    @Test
    fun `between two locations reads the hierarchy in the direction of the parent`() {
        val forward = world.relationDocuments.between(posadaRef, puertoRef)
        assertEquals(listOf("Posada|dentro de|contiene|Puerto"), forward.map { it.describe() })
        assertEquals(forward, world.relationDocuments.between(puertoRef, posadaRef))
        assertEquals(emptyList(), world.relationDocuments.between(puertoRef, ref(EntityType.LOCATION, bodega)))
    }

    @Test
    fun `all lists every relation of the campaign once`() {
        world.addMember(gremio, elira)
        world.addPcFrequents(kael, puerto)
        world.createFreeRelation(NewFreeRelation(elira, varo, "hermana de", "hermano de"))
        val all = world.relationDocuments.all()
        assertEquals(5, all.size)
        assertEquals(5, all.map { it.key }.toSet().size)
        assertEquals(
            setOf("Kael|conoce|es conocida por|Puerto", "Elira del puerto|hermana de|hermano de|Varo"),
            all.map { it.describe() }.filter { "conoce" in it || "hermana" in it }.toSet(),
        )
    }

    @Test
    fun `a relation with an end that no longer exists is left out and a rename shows in the next read`() {
        world.addMember(gremio, elira)
        entities.rename(eliraRef, "Elira Vance")
        assertEquals(
            listOf("Elira Vance del puerto|miembro de|tiene como miembro|Gremio"),
            world.relationDocuments.between(eliraRef, gremioRef).map { it.describe() },
        )
        entities.forget(gremioRef)
        assertEquals(emptyList(), world.relationDocuments.between(eliraRef, gremioRef))
    }
}
