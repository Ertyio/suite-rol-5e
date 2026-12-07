// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.locations.application.DuplicateLocationName
import io.github.ertyio.suiterol.features.locations.application.LocationChanges
import io.github.ertyio.suiterol.features.locations.application.LocationCycle
import io.github.ertyio.suiterol.features.locations.application.LocationDescriber
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class LocationUseCasesTest {
    private val world = World()

    private fun fieldErrors(block: () -> Unit): List<FieldError> = assertFailsWith<InvalidFields> { block() }.errors

    @Test
    fun `creates a location without parent`() {
        val details = world.create(NewLocation("  Puerto Gris "))
        assertEquals("Puerto Gris", details.location.name)
        assertNull(details.location.parentId)
        assertEquals(listOf("Puerto Gris"), details.path.map { it.name })
        assertEquals(emptyList(), details.children)
    }

    @Test
    fun `renaming, changing the disambiguator or moving a location tells it changed, other edits do not`() {
        val port = world.add("Puerto Gris")
        val other = world.add("Ventormenta")
        val inn = world.add("La Sirena Varada", port)
        world.update(inn, LocationChanges(description = Change.Set("Taberna")))
        assertEquals(emptyList(), world.renamedOrMoved.ids)
        world.update(inn, LocationChanges(name = Change.Set("La Sirena")))
        world.update(inn, LocationChanges(disambiguator = Change.Set("vieja")))
        world.update(inn, LocationChanges(parentId = Change.Set(other)))
        assertEquals(listOf(inn, inn, inn), world.renamedOrMoved.ids)
    }

    @Test
    fun `creates a location inside another with its path`() {
        val port = world.add("Puerto Gris")
        val inn = world.create(NewLocation("La Sirena Varada", parentId = port))
        assertEquals(port, inn.location.parentId)
        assertEquals(listOf("Puerto Gris", "La Sirena Varada"), inn.path.map { it.name })
        assertEquals(listOf("La Sirena Varada"), world.get(port).children.map { it.name })
    }

    @Test
    fun `path covers every level and shows disambiguators`() {
        val realm = world.add("Reino de Marea")
        val port = world.add("Puerto Gris", realm, disambiguator = "norte")
        val inn = world.add("La Sirena Varada", port)
        assertEquals(listOf(realm, port, inn), world.get(inn).path.map { it.id })
        assertEquals("norte", world.get(inn).path[1].disambiguator)
    }

    @Test
    fun `an unknown parent is not found and nothing is saved`() {
        assertFailsWith<LocationNotFound> { world.create(NewLocation("Faro", parentId = Uuid.random())) }
        assertEquals(0, world.repository.rows.size)
    }

    @Test
    fun `an empty name and long fields are rejected`() {
        val empty = fieldErrors { world.create(NewLocation(" ")) }
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), empty)
        assertEquals(
            listOf(
                FieldError("name", FieldErrorCode.TOO_LONG),
                FieldError("disambiguator", FieldErrorCode.TOO_LONG),
                FieldError("description", FieldErrorCode.TOO_LONG),
                FieldError("types", FieldErrorCode.TOO_LONG),
            ),
            fieldErrors {
                world.create(NewLocation("x".repeat(121), "x".repeat(61), "x".repeat(10_001), listOf("x".repeat(41))))
            },
        )
        assertEquals(0, world.repository.rows.size)
    }

    @Test
    fun `types are trimmed and repeated ones dropped`() {
        val details = world.create(NewLocation("Puerto", types = listOf("ciudad", "  Ciudad ", "puerto ", "ciudad")))
        assertEquals(listOf("ciudad", "puerto"), details.location.types)
    }

    @Test
    fun `the same name ignoring case and accents is a duplicate listing the matches`() {
        val first = world.add("Bahía del Faro")
        val error = assertFailsWith<DuplicateLocationName> { world.create(NewLocation("BAHIA  del faro")) }
        assertEquals(listOf(first), error.matches.map { it.id })
        assertEquals(1, world.repository.rows.size)
    }

    @Test
    fun `a new disambiguator allows the same name and a used one does not`() {
        world.add("Puerto Gris")
        val second = world.add("Puerto Gris", disambiguator = "de la costa norte")
        val error =
            assertFailsWith<DuplicateLocationName> {
                world.create(NewLocation("puerto gris", disambiguator = "De la costa norte"))
            }
        assertEquals(listOf(second), error.matches.map { it.id })
        world.create(NewLocation("Puerto Gris", disambiguator = "del sur"))
    }

    @Test
    fun `without disambiguator every location of that name is listed`() {
        world.add("Puerto Gris")
        world.add("Puerto Gris", disambiguator = "norte")
        val error = assertFailsWith<DuplicateLocationName> { world.create(NewLocation("Puerto Gris")) }
        assertEquals(2, error.matches.size)
    }

    @Test
    fun `renaming to the name of another location is rejected, to its own name is not`() {
        val port = world.add("Puerto Gris")
        val bay = world.add("Bahía del Faro")
        assertFailsWith<DuplicateLocationName> { world.update(bay, LocationChanges(name = Change.Set("PUERTO GRIS"))) }
        assertEquals("Bahía del Faro", world.get(bay).location.name)
        assertEquals("PUERTO GRIS", world.update(port, LocationChanges(name = Change.Set("PUERTO GRIS"))).location.name)
    }

    @Test
    fun `changing another field does not trigger the duplicate rule`() {
        world.add("Puerto Gris")
        val second = world.add("Puerto Gris", disambiguator = "norte")
        val updated = world.update(second, LocationChanges(description = Change.Set("Pescadores")))
        assertEquals("Pescadores", updated.location.description)
    }

    @Test
    fun `update keeps absent values and clears nulls`() {
        val id = world.create(NewLocation("Puerto", "norte", "Pescadores", listOf("ciudad"))).location.id
        val kept = world.update(id, LocationChanges(types = Change.Set(listOf("puerto"))))
        assertEquals("norte", kept.location.disambiguator)
        assertEquals(listOf("puerto"), kept.location.types)
        val cleared = world.update(id, LocationChanges(disambiguator = Change.Set(null), description = Change.Set(" ")))
        assertNull(cleared.location.disambiguator)
        assertNull(cleared.location.description)
    }

    @Test
    fun `update of an unknown location is not found`() {
        assertFailsWith<LocationNotFound> { world.update(Uuid.random(), LocationChanges()) }
    }

    @Test
    fun `moves a location with its contained ones and back to the root`() {
        val realm = world.add("Reino de Marea")
        val port = world.add("Puerto Gris")
        val inn = world.add("La Sirena Varada", port)
        val cellar = world.add("Bodega", inn)
        world.update(port, LocationChanges(parentId = Change.Set(realm)))
        assertEquals(listOf(realm, port, inn, cellar), world.get(cellar).path.map { it.id })
        val moved = world.update(inn, LocationChanges(parentId = Change.Set(null)))
        assertNull(moved.location.parentId)
        assertEquals(listOf(inn, cellar), world.get(cellar).path.map { it.id })
        assertEquals(emptyList(), world.get(port).children)
    }

    @Test
    fun `a location cannot move inside itself or inside a contained location`() {
        val port = world.add("Puerto Gris")
        val inn = world.add("La Sirena Varada", port)
        val cellar = world.add("Bodega", inn)
        for (target in listOf(port, cellar, inn)) {
            assertFailsWith<LocationCycle> { world.update(port, LocationChanges(parentId = Change.Set(target))) }
        }
        assertNull(world.get(port).location.parentId)
        assertEquals(listOf(port, inn, cellar), world.get(cellar).path.map { it.id })
    }

    @Test
    fun `moving to an unknown parent is not found`() {
        val port = world.add("Puerto Gris")
        assertFailsWith<LocationNotFound> { world.update(port, LocationChanges(parentId = Change.Set(Uuid.random()))) }
    }

    @Test
    fun `the tree orders every level ignoring case and accents`() {
        for (name in listOf("Zafiro", "bahía del Faro", "Ágora")) world.add(name)
        val port = world.add("Puerto Gris")
        for (name in listOf("tienda", "Muelle", "Árbol Seco")) world.add(name, port)
        val tree = world.tree()
        assertEquals(listOf("Ágora", "bahía del Faro", "Puerto Gris", "Zafiro"), tree.map { it.ref.name })
        assertEquals(listOf("Árbol Seco", "Muelle", "tienda"), tree[2].children.map { it.ref.name })
    }

    @Test
    fun `children are ordered like the tree`() {
        val port = world.add("Puerto Gris")
        for (name in listOf("tienda", "Muelle", "Árbol Seco")) world.add(name, port)
        assertEquals(listOf("Árbol Seco", "Muelle", "tienda"), world.get(port).children.map { it.name })
    }

    @Test
    fun `all lists every location with its parent and last change, alphabetically`() {
        val port = world.add("Puerto Gris")
        val inn = world.add("La Sirena Varada", port)
        val cellar = world.add("Bodega", inn)
        val listed = world.all()
        assertEquals(listOf("Bodega", "La Sirena Varada", "Puerto Gris"), listed.map { it.name })
        assertEquals(listOf(inn, port, null), listed.map { it.parentId })
        assertEquals(setOf(port, inn, cellar), listed.map { it.id }.toSet())
        assertEquals(FixedClock.now(), listed.first().updatedAt)
    }

    @Test
    fun `descendants include every level and not the location itself`() {
        val port = world.add("Puerto Gris")
        val inn = world.add("La Sirena Varada", port)
        val cellar = world.add("Bodega", inn)
        world.add("Faro")
        assertEquals(setOf(inn, cellar), world.descendants(port).map { it.id }.toSet())
        assertFailsWith<LocationNotFound> { world.descendants(Uuid.random()) }
    }

    @Test
    fun `suggests the used types by prefix ignoring case, sorted and without repeats`() {
        world.add("Puerto Gris", types = listOf("ciudad", "puerto"))
        world.add("La Sirena Varada", types = listOf("taberna", "Ciudad"))
        assertEquals(listOf("taberna"), world.suggestions("t"))
        assertEquals(listOf("Ciudad"), world.suggestions("CIU"))
        assertEquals(listOf("Ciudad", "puerto", "taberna"), world.suggestions(""))
        assertEquals(emptyList(), world.suggestions("z"))
    }

    @Test
    fun `suggestions are limited to 20`() {
        world.add("Puerto", types = (1..30).map { "tipo%02d".format(it) })
        assertEquals(20, world.suggestions("tipo").size)
    }

    @Test
    fun `every write indexes the location inside a transaction`() {
        val id = world.create(NewLocation("Puerto Gris", "norte", "Pescadores", listOf("ciudad", "puerto"))).location.id
        world.update(id, LocationChanges(name = Change.Set("Puerto Nuevo")))
        assertEquals(2, world.transactions.runs)
        val fields =
            world.indexer.documents
                .last()
                .fields
                .associate { it.key to it.text }
        assertEquals(
            mapOf(
                "name" to "Puerto Nuevo",
                "disambiguator" to "norte",
                "description" to "Pescadores",
                "tags" to "ciudad, puerto",
            ),
            fields,
        )
        assertEquals(
            EntityType.LOCATION,
            world.indexer.documents
                .last()
                .ref.type,
        )
    }

    @Test
    fun `a rejected write indexes nothing`() {
        world.add("Puerto Gris")
        val indexed = world.indexer.documents.size
        assertFailsWith<DuplicateLocationName> { world.create(NewLocation("Puerto Gris")) }
        assertEquals(indexed, world.indexer.documents.size)
    }

    @Test
    fun `the describer summarises and describes a location`() {
        val id = world.add("Puerto Gris", disambiguator = "norte")
        val describer = LocationDescriber(world.repository, world.knowledge)
        assertEquals(EntityType.LOCATION, describer.type)
        val summary = describer.summary(id)
        assertEquals("Puerto Gris", summary?.name)
        assertEquals("norte", summary?.disambiguator)
        assertEquals(id, describer.searchDocument(id)?.ref?.id)
        assertNull(describer.summary(Uuid.random()))
        assertNull(describer.searchDocument(Uuid.random()))
    }

    @Test
    fun `every search document of a location carries its block and its bold spans`() {
        val id = world.add("Puerto Gris")
        world.knowledge.texts[id] = "El faro lleva **años apagado**"
        world.knowledge.emphases[id] = "años apagado"

        fun lastDocument() =
            world.indexer.documents
                .last()
                .fields
                .associate { it.key to it.text }
        world.update(id, LocationChanges(description = Change.Set("Pescadores")))
        assertEquals("El faro lleva **años apagado**", lastDocument()["commonKnowledge"])
        assertEquals("años apagado", lastDocument()["commonKnowledgeEmphasis"])
        world.rewrite(id, MentionField.DESCRIPTION, "Otros")
        assertEquals("años apagado", lastDocument()["commonKnowledgeEmphasis"])
        val described = LocationDescriber(world.repository, world.knowledge).searchDocument(id)
        assertEquals("años apagado", described?.fields?.single { it.key == "commonKnowledgeEmphasis" }?.text)
    }

    @Test
    fun `the secret part is stored apart, kept on other edits, cleared and indexed as a secret field`() {
        val id = world.create(NewLocation("Puerto Gris", description = "Pescadores")).location.id
        val withSecret = world.update(id, LocationChanges(secret = Change.Set(" Hay una cripta ")))
        assertEquals("Hay una cripta", withSecret.location.secret)
        assertEquals("Pescadores", withSecret.location.description)
        val renamed = world.update(id, LocationChanges(description = Change.Set("Puerto")))
        assertEquals("Hay una cripta", renamed.location.secret)
        val secretField =
            world.indexer.documents
                .last()
                .fields
                .single { it.key == "secret" }
        assertEquals(true, secretField.secret)
        assertEquals("Hay una cripta", secretField.text)
        assertNull(world.update(id, LocationChanges(secret = Change.Set(null))).location.secret)
        assertEquals(
            false,
            world.indexer.documents
                .last()
                .fields
                .any { it.key == "secret" },
        )
    }

    @Test
    fun `a secret part longer than 10000 characters is rejected`() {
        val id = world.add("Puerto Gris")
        val errors = fieldErrors { world.update(id, LocationChanges(secret = Change.Set("x".repeat(10_001)))) }
        assertEquals(listOf(FieldError("secret", FieldErrorCode.TOO_LONG)), errors)
        world.update(id, LocationChanges(secret = Change.Set("x".repeat(10_000))))
    }
}
